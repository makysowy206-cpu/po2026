package pl.chlodnia.simulation;

import javafx.application.Platform;
import pl.chlodnia.model.*;
import pl.chlodnia.service.EventHistoryService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Główny silnik symulacji chłodni magazynowej.
 * Działa w tle na dedykowanym wątku, oblicza stan fizyczny komór,
 * monitoruje awarie urządzeń, czas otwarcia śluz, łańcuch chłodniczy
 * oraz zarządza zdarzeniami, karami finansowymi i historią audytową.
 */
public class SimulationEngine {

    private final WarehouseMap map;
    private final TemperatureModel temperatureModel;
    private final ProductQualityManager qualityManager;
    private final EventHistoryService eventHistoryService;
    private final GameModeStrategy gameMode;
    private final WeatherForecast weatherForecast;
    private final CrewManager crewManager;
    private final DirectiveBook directiveBook;
    private final TrustAndCrisisModel stabilityModel;
    private final ConstructionManager constructionManager;
    private final Random random;
    private final AtomicInteger taskIdSeq = new AtomicInteger(100);
    private final List<SimulationListener> listeners = new CopyOnWriteArrayList<>();
    private final AtomicInteger eventIdSeq = new AtomicInteger(100);

    private ScheduledExecutorService executor;
    private volatile boolean running = false;
    private volatile double speedMultiplier = 1.0;

    // Budżet i kary
    private double budget = 45000.0;
    private double totalLosses = 0.0;

    // FROSTNET: energia, tempo zegara, priorytety i stan rozgrywki
    public static final long DEFAULT_SEED = 2026L;
    public static final double ENERGY_PRICE_PLN_PER_KWH = 0.9;
    public static final double PRIORITY_ZONE_WEIGHT = 3.0;
    static final double WINDOW_INCIDENT_RATE = 1.0 / 4000.0;  // na okno na sekundę
    static final double DRIFT_INCIDENT_RATE = 1.0 / 5000.0;   // na czujnik na sekundę
    static final double LEAK_INCIDENT_RATE = 1.0 / 6000.0;    // na sekundę
    private volatile double clockScale;
    private volatile boolean randomIncidentsEnabled = true;
    private double energyKwh = 0.0;
    private double energyPriceMultiplier = 1.0;
    private volatile ZoneId priorityZone = null;
    private volatile boolean gameFinished = false;
    private volatile boolean victory = false;
    /** Pobór elektryczny agregatu jako ułamek jego mocy chłodniczej. */
    static final double UNIT_ELECTRIC_RATIO = 0.3;
    private volatile double lastDailyRevenue = 0.0;
    private volatile double lastDailyCosts = 0.0;
    private double costsToday = 0.0;
    /** Dzienna pensja jednego technika [PLN]. */
    public static final double TECHNICIAN_DAILY_WAGE = 400.0;
    /** Kara za każdą brakującą komorę względem oczekiwań klientów (na dobę). */
    public static final double MISSING_ZONE_TRUST_PENALTY = 10.0, MISSING_ZONE_CRISIS_PENALTY = 5.0;
    private int tasksCompleted = 0;

    // Czas w grze (Dzień 1, 08:00:00)
    private int currentDay = 1;
    private double currentDaySeconds = 8 * 3600.0;

    public SimulationEngine(WarehouseMap map) {
        this(map, new EventHistoryService());
    }

    public SimulationEngine(WarehouseMap map, EventHistoryService eventHistoryService) {
        this(map, eventHistoryService, new SevenDaysScenarioMode(), DEFAULT_SEED);
    }

    public SimulationEngine(WarehouseMap map, EventHistoryService eventHistoryService,
                            GameModeStrategy gameMode, long seed) {
        this.map = map;
        this.temperatureModel = new TemperatureModel();
        this.qualityManager = new ProductQualityManager();
        this.eventHistoryService = eventHistoryService;
        this.gameMode = gameMode;
        this.weatherForecast = new WeatherForecast(gameMode.generateWeatherSchedule());
        this.crewManager = new CrewManager();
        this.directiveBook = new DirectiveBook();
        this.stabilityModel = new TrustAndCrisisModel();
        this.random = new Random(seed);
        this.clockScale = gameMode.getClockScale();
        this.constructionManager = new ConstructionManager(this);
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "CryoSimulationEngineThread");
            t.setDaemon(true);
            return t;
        });

        executor.scheduleAtFixedRate(this::tick, 200, 200, TimeUnit.MILLISECONDS);
    }

    public synchronized void stop() {
        running = false;
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
    }

    public void setSpeedMultiplier(double speedMultiplier) {
        this.speedMultiplier = Math.max(0.0, Math.min(10.0, speedMultiplier));
    }

    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    public void togglePause() {
        if (speedMultiplier > 0.0) {
            speedMultiplier = 0.0;
        } else {
            speedMultiplier = 1.0;
        }
    }

    public boolean isPaused() {
        return speedMultiplier == 0.0;
    }

    public void tick() {
        if (!running || speedMultiplier == 0.0 || gameFinished) {
            return;
        }

        double deltaSeconds = 0.2 * speedMultiplier;
        advanceSimulation(deltaSeconds);
    }

    /**
     * Jeden krok symulacji.
     *
     * @param deltaSeconds czas symulacji fizycznej [s]; zegar gry przesuwa się o {@code deltaSeconds * clockScale}
     */
    public synchronized void advanceSimulation(double deltaSeconds) {
        if (gameFinished || deltaSeconds <= 0) {
            return;
        }
        // Stan mógł się zmienić między taktami (dyrektywy, akcje gracza) — porażka ma pierwszeństwo przed regeneracją
        checkEndConditions();
        if (gameFinished) {
            return;
        }

        // 1. Zegar gry
        currentDaySeconds += deltaSeconds * clockScale;
        while (currentDaySeconds >= 24 * 3600.0) {
            currentDaySeconds -= 24 * 3600.0;
            currentDay++;
            onNewDay();
        }
        String timeStr = getTimeString();

        // 2. Pogoda, Rdzeń FrostNet i zdarzenia losowe
        double ambientTemp = weatherForecast.advanceTo(currentDay, currentDaySeconds);
        WeatherCondition weather = weatherForecast.getDay(currentDay).getCondition();
        updateFrostCore(deltaSeconds, weather, timeStr);
        Map<ZoneId, Double> coreShares = distributeCoreCooling();
        if (randomIncidentsEnabled) {
            rollRandomIncidents(deltaSeconds, weather);
        }

        // 3. Symulacja procesów stref chłodniczych
        for (StorageZone zone : map.getZones()) {
            for (CoolingUnit unit : zone.getCoolingUnits()) {
                unit.accumulateFrost(zone.getHumidity(), deltaSeconds);
                if (unit.isRunning()) {
                    chargeEnergy(unit.getNominalPowerKw() * UNIT_ELECTRIC_RATIO, deltaSeconds, weather);
                }
            }
            double newTemp = temperatureModel.calculateNextTemperature(zone, deltaSeconds,
                    ambientTemp, coreShares.getOrDefault(zone.getId(), 0.0));
            zone.setCurrentTemp(newTemp);
            zone.recordTemperatureHistory(newTemp);

            // Symulacja drzwi i kontrola czasu otwarcia
            for (Door door : zone.getDoors()) {
                door.updateSimulation(deltaSeconds);
                checkDoorOpenAlert(door, zone, deltaSeconds, timeStr);
            }

            // Symulacja i awarie agregatów
            for (CoolingUnit unit : zone.getCoolingUnits()) {
                unit.updateSimulation(deltaSeconds);
                checkCoolingUnitAlert(unit, zone, deltaSeconds, timeStr);
                checkFrostAlert(unit, zone, timeStr);
            }

            // Okna techniczne
            for (TechnicalWindow window : zone.getWindows()) {
                window.updateSimulation(deltaSeconds);
                checkWindowAlert(window, zone, timeStr);
            }

            // Symulacja czujników telemetrycznych
            boolean anySensorWorking = false;
            for (TemperatureSensor sensor : zone.getSensors()) {
                sensor.updateReading(newTemp, deltaSeconds);
                if (sensor.isOperational()) {
                    anySensorWorking = true;
                }
                checkSensorAlert(sensor, zone, timeStr);
                checkSensorDrift(sensor, zone, timeStr);
            }

            // Ewaluacja produktów i naruszeń jakościowych
            qualityManager.updateZoneProducts(zone, deltaSeconds);
            checkProductsAlert(zone, timeStr);

            // Sprawdzanie progów alarmowych temperatury
            evaluateZoneAlarms(zone, newTemp, anySensorWorking, timeStr);
        }

        checkRefrigerantLeak(timeStr);

        // 4. Ekipa techniczna i Księga Dyrektyw
        for (MaintenanceTask task : crewManager.updateTasks(deltaSeconds, 1.0)) {
            onTaskFinished(task, false);
        }
        directiveBook.update(deltaSeconds);

        // 5. Naliczanie strat finansowych i stabilność (Zaufanie / Kryzys)
        accumulatePenalties(deltaSeconds);
        updateStability(deltaSeconds);
        checkEndConditions();

        // 6. Bezpieczna synchronizacja z JavaFX
        notifyListeners(currentDay, timeStr);
    }

    // ===================== FROSTNET: Rdzeń, pogoda, incydenty =====================

    private void updateFrostCore(double deltaSeconds, WeatherCondition weather, String timeStr) {
        FrostCore core = map.getFrostCore();
        FrostCore.CoreAlert alert = core.update(deltaSeconds);

        chargeEnergy(core.getEnergyConsumptionKw(), deltaSeconds, weather);

        if (alert == FrostCore.CoreAlert.OVERHEAT_WARNING) {
            raiseEvent("CORE-HEAT-" + core.getId(), WarehouseEventType.CORE_OVERHEATING, EventSeverity.WARNING,
                    ZoneId.CORRIDOR, core.getId(), timeStr, "STRES RDZENIA",
                    String.format("Stres Rdzenia FrostNet przekroczył %.0f%%! Wyłącz Overdrive, zanim uszczelki puszczą.", FrostCore.WARNING_STRESS));
        } else if (alert == FrostCore.CoreAlert.SHUTDOWN) {
            resolveEventById("CORE-HEAT-" + core.getId());
            raiseEvent("CORE-DOWN-" + core.getId(), WarehouseEventType.CORE_SHUTDOWN, EventSeverity.EMERGENCY,
                    ZoneId.CORRIDOR, core.getId(), timeStr, "AWARYJNE WYŁĄCZENIE RDZENIA",
                    "Rdzeń FrostNet przegrzał się i wyłączył! Pierścienie tracą wsparcie chłodu.");
            stabilityModel.adjustCrisis(15.0);
            stabilityModel.adjustTrust(-10.0);
        }
        if (core.getCoreStress() < FrostCore.WARNING_STRESS) {
            resolveEventById("CORE-HEAT-" + core.getId());
        }
        if (!core.isShutdown()) {
            resolveEventById("CORE-DOWN-" + core.getId());
        }
    }

    /** Energia liczona w czasie zegara gry (kWh realnej doby) i od razu opłacana z budżetu. */
    private void chargeEnergy(double kw, double deltaSeconds, WeatherCondition weather) {
        double kwh = kw * deltaSeconds * clockScale / 3600.0;
        energyKwh += kwh;
        double price = ENERGY_PRICE_PLN_PER_KWH * energyPriceMultiplier * (weather.isGridStress() ? 2.0 : 1.0);
        budget = Math.max(0.0, budget - kwh * price);
        costsToday += kwh * price;
    }

    // ===================== FROSTNET: ekonomia i budowa =====================

    /** Dzienna wartość kontraktu za partię w dobrym stanie [PLN]. */
    static double productDailyValue(Product p) {
        switch (p.getCategory()) {
            case PHARMA_VACCINE:
            case PHARMA_INSULIN: return 1200.0;
            case FOOD_FROZEN: return 700.0;
            case FOOD_FRESH: return 500.0;
            default: return 300.0;
        }
    }

    /** Przychód z kontraktów: zdrowe partie × mnożnik Zaufania (0.5 … 1.5). */
    public double computeDailyRevenue() {
        double sum = 0.0;
        for (StorageZone zone : map.getZones()) {
            for (Product p : zone.getProducts()) {
                switch (p.getStatus()) {
                    case GOOD: case SAFE: sum += productDailyValue(p); break;
                    case WARNING: case REQUIRES_INSPECTION: sum += productDailyValue(p) / 2.0; break;
                    default: break;
                }
            }
        }
        return sum * (0.5 + stabilityModel.getTrustLevel() / 100.0);
    }

    private void onNewDay() {
        double revenue = computeDailyRevenue();
        double wages = crewManager.getTotalTechnicians() * TECHNICIAN_DAILY_WAGE;
        budget = Math.max(0.0, budget - wages);
        costsToday += wages;
        int missing = getMissingStorageZones();
        if (missing > 0) {
            stabilityModel.adjustTrust(-MISSING_ZONE_TRUST_PENALTY * missing);
            stabilityModel.adjustCrisis(MISSING_ZONE_CRISIS_PENALTY * missing);
        }
        // kara mogła zakończyć grę — sprawdzamy od razu, zanim regeneracja w tym samym kroku podniesie Zaufanie
        if (stabilityModel.isGameOver()) finishGame(false, stabilityModel.getGameOverReason());
        lastDailyRevenue = revenue;
        lastDailyCosts = costsToday;
        costsToday = 0.0;
        budget += revenue;
        WeatherDay w = weatherForecast.getDay(currentDay);
        WarehouseEvent evt = new WarehouseEvent("DAY-" + nextEventId(), WarehouseEventType.DAILY_REPORT, EventSeverity.INFO,
                currentDay, "00:00:00", null, null, "DZIEŃ " + currentDay,
                String.format("Przychód: +%.0f PLN, koszty (energia, pensje, kary): −%.0f PLN. %s Prognoza: %s %s (do %.0f°C).",
                        revenue, lastDailyCosts,
                        missing > 0 ? String.format("Klienci oczekują %d komór — brakuje %d, Zaufanie spada!", getRequiredStorageZones(), missing)
                                : String.format("Klienci oczekują %d komór — wymaganie spełnione.", getRequiredStorageZones()),
                        w.getCondition().getIcon(), w.getCondition().getLabel(), w.getPeakAmbientTemp()));
        evt.resolve();
        eventHistoryService.addEvent(evt);
        emitEvent(evt);
        int day = currentDay;
        dispatch(() -> {
            for (SimulationListener l : listeners) l.onNewDay(day, revenue);
        });
    }

    /** Powód, dla którego nie można budować (null = można). */
    public synchronized String checkCanBuild(RingSector sector, BuildingType type) {
        return constructionManager.checkCanBuild(sector, type);
    }

    /** Buduje budynek w sektorze; zwraca null i nic nie zmienia, jeśli budowa jest niemożliwa. */
    public synchronized Building constructBuilding(RingSector sector, BuildingType type) {
        if (gameFinished || constructionManager.checkCanBuild(sector, type) != null) {
            return null;
        }
        Building b = constructionManager.build(sector, type);
        WarehouseEvent evt = new WarehouseEvent("BLD-" + nextEventId(), WarehouseEventType.BUILDING_CONSTRUCTED,
                EventSeverity.INFO, currentDay, getTimeString(), b.getZoneId(), b.getId(),
                "BUDOWA UKOŃCZONA", type.getLabel() + " — " + b.getSector());
        evt.resolve();
        eventHistoryService.addEvent(evt);
        emitEvent(evt);
        dispatch(() -> {
            for (SimulationListener l : listeners) l.onBuildingConstructed(b);
        });
        return b;
    }

    /**
     * Rozdziela moc chłodzenia Rdzenia między strefy proporcjonalnie do ich "głodu chłodu"
     * (nadwyżki temperatury nad nastawą). Strefa priorytetowa ma wagę ×{@value #PRIORITY_ZONE_WEIGHT}.
     */
    Map<ZoneId, Double> distributeCoreCooling() {
        Map<ZoneId, Double> shares = new HashMap<>();
        double total = map.getFrostCore().getCoolingOutputKw();
        if (total <= 0) {
            return shares;
        }
        double sum = 0.0;
        for (StorageZone zone : map.getZones()) {
            double need = zone.getCurrentTemp() - zone.getTargetTemp();
            if (need > 0) {
                double weight = need * (zone.getId() == priorityZone ? PRIORITY_ZONE_WEIGHT : 1.0);
                shares.put(zone.getId(), weight);
                sum += weight;
            }
        }
        for (Map.Entry<ZoneId, Double> e : shares.entrySet()) {
            e.setValue(total * e.getValue() / sum);
        }
        return shares;
    }

    private static double weatherSeverity(WeatherCondition weather) {
        switch (weather) {
            case NIGHT_CHILL: return 0.7;
            case HEAT_WAVE: return 1.6;
            case EXTREME_HEAT_WAVE: return 2.2;
            case GRID_BROWNOUT: return 1.3;
            default: return 1.0;
        }
    }

    private void rollRandomIncidents(double deltaSeconds, WeatherCondition weather) {
        double severity = weatherSeverity(weather);
        for (StorageZone zone : map.getZones()) {
            for (TechnicalWindow window : zone.getWindows()) {
                if (window.isSealed() && random.nextDouble() < WINDOW_INCIDENT_RATE * severity * deltaSeconds) {
                    window.forceOpen();
                }
            }
            for (TemperatureSensor sensor : zone.getSensors()) {
                if (!sensor.isDrifted(SensorCalibrationTask.DRIFT_TOLERANCE)
                        && random.nextDouble() < DRIFT_INCIDENT_RATE * deltaSeconds) {
                    double magnitude = 1.5 + random.nextDouble() * 1.5;
                    sensor.applyDrift(random.nextBoolean() ? magnitude : -magnitude);
                }
            }
        }
        FrostCore core = map.getFrostCore();
        if (core.getRefrigerantPercent() >= PipePressureTask.LEAK_THRESHOLD
                && random.nextDouble() < LEAK_INCIDENT_RATE * severity * deltaSeconds) {
            core.leakRefrigerant(25.0 + random.nextDouble() * 20.0);
        }
    }

    private void checkFrostAlert(CoolingUnit unit, StorageZone zone, String timeStr) {
        String evtId = "FROST-" + unit.getId();
        if (unit.isFrosted()) {
            WarehouseEvent evt = raiseEvent(evtId, WarehouseEventType.COOLING_UNIT_FROSTED, EventSeverity.WARNING,
                    zone.getId(), unit.getId(), timeStr, "OSZRONIONY PAROWNIK",
                    String.format("Parownik agregatu '%s' (%s) zarósł lodem (%.0f%%). Wydajność spada.",
                            unit.getName(), zone.getName(), unit.getFrostLevel()));
            if (evt != null) {
                createTask(new DefrostEvaporatorTask(nextTaskId(), unit), evtId);
            }
        } else {
            resolveEventById(evtId);
        }
    }

    private void checkWindowAlert(TechnicalWindow window, StorageZone zone, String timeStr) {
        String evtId = "WIN-" + window.getId();
        if (window.isAlertThresholdExceeded()) {
            WarehouseEvent evt = raiseEvent(evtId, WarehouseEventType.WINDOW_UNSEALED, EventSeverity.WARNING,
                    zone.getId(), window.getId(), timeStr, "ROZSZCZELNIONE OKNO",
                    String.format("Okno techniczne '%s' w strefie %s wpuszcza gorące powietrze!", window.getName(), zone.getName()));
            if (evt != null) {
                createTask(new WindowSealTask(nextTaskId(), window), evtId);
            }
        } else if (window.isSealed()) {
            resolveEventById(evtId);
        }
    }

    private void checkSensorDrift(TemperatureSensor sensor, StorageZone zone, String timeStr) {
        String evtId = "DRIFT-" + sensor.getId();
        if (sensor.isOperational() && sensor.isDrifted(SensorCalibrationTask.DRIFT_TOLERANCE)) {
            WarehouseEvent evt = raiseEvent(evtId, WarehouseEventType.SENSOR_CALIBRATION_DRIFT, EventSeverity.WARNING,
                    zone.getId(), sensor.getId(), timeStr, "DRYF KALIBRACJI",
                    String.format("Czujnik '%s' odbiega od wzorca o %+.1f°C. Odczyty są niewiarygodne.",
                            sensor.getName(), sensor.getCalibrationError()));
            if (evt != null) {
                createTask(new SensorCalibrationTask(nextTaskId(), sensor, zone), evtId);
            }
        } else if (!sensor.isDrifted(SensorCalibrationTask.DRIFT_TOLERANCE)) {
            resolveEventById(evtId);
        }
    }

    private void checkRefrigerantLeak(String timeStr) {
        FrostCore core = map.getFrostCore();
        String evtId = "LEAK-" + core.getId();
        if (core.getRefrigerantPercent() < PipePressureTask.LEAK_THRESHOLD) {
            WarehouseEvent evt = raiseEvent(evtId, WarehouseEventType.PIPE_LEAK_REFRIGERANT, EventSeverity.CRITICAL,
                    ZoneId.CORRIDOR, core.getId(), timeStr, "WYCIEK CZYNNIKA",
                    String.format("Ciśnienie w rurociągu Rdzenia spada — czynnik chłodniczy: %.0f%%.", core.getRefrigerantPercent()));
            if (evt != null) {
                createTask(new PipePressureTask(nextTaskId(), core), evtId);
            }
        } else {
            resolveEventById(evtId);
        }
    }

    /**
     * Tworzy zdarzenie o podanym id, jeśli nie ma już aktywnego o tym samym id.
     *
     * @return nowe zdarzenie albo null, gdy podobne jest już aktywne
     */
    private WarehouseEvent raiseEvent(String evtId, WarehouseEventType type, EventSeverity severity, ZoneId zoneId,
                                      String targetId, String timeStr, String title, String message) {
        WarehouseEvent existing = eventHistoryService.getEventById(evtId);
        if (existing != null && existing.isActive()) {
            return null;
        }
        WarehouseEvent evt = new WarehouseEvent(evtId, type, severity, currentDay, timeStr, zoneId, targetId, title, message);
        eventHistoryService.addEvent(evt);
        emitEvent(evt);
        return evt;
    }

    private void resolveEventById(String evtId) {
        if (evtId == null) return;
        WarehouseEvent existing = eventHistoryService.getEventById(evtId);
        if (existing != null && existing.isActive()) {
            existing.resolve();
        }
    }

    // ===================== FROSTNET: taski, dyrektywy, stabilność =====================

    private String nextTaskId() {
        return "TASK_" + taskIdSeq.incrementAndGet();
    }

    private void createTask(MaintenanceTask task, String relatedEventId) {
        if (crewManager.hasOpenTask(task.getType(), task.getTargetObjectId())) {
            return;
        }
        task.setRelatedEventId(relatedEventId);
        crewManager.addTask(task);
        dispatch(() -> {
            for (SimulationListener l : listeners) l.onTaskCreated(task);
        });
    }

    /** Ręczne wykonanie taska przez gracza (po mini-grze). */
    public synchronized boolean resolveTaskManually(MaintenanceTask task) {
        if (!crewManager.resolveManually(task)) {
            return false;
        }
        onTaskFinished(task, true);
        return true;
    }

    /** Wysłanie technika do taska. */
    public synchronized boolean assignCrewToTask(MaintenanceTask task) {
        return crewManager.assignCrewToTask(task);
    }

    /** Podpisanie dyrektywy z Księgi. */
    public synchronized boolean signDirective(String directiveId) {
        return directiveBook.signDirective(directiveId, this);
    }

    private void onTaskFinished(MaintenanceTask task, boolean manual) {
        tasksCompleted++;
        resolveEventById(task.getRelatedEventId());
        double reward = task.getType().getManualTrustReward();
        stabilityModel.adjustTrust(manual ? reward : reward / 2.0);
        dispatch(() -> {
            for (SimulationListener l : listeners) l.onTaskCompleted(task, manual);
        });
    }

    void onDirectiveSigned(Directive directive) {
        WarehouseEvent evt = new WarehouseEvent("DIR-" + nextEventId(), WarehouseEventType.DIRECTIVE_SIGNED,
                EventSeverity.INFO, currentDay, getTimeString(), null, null,
                "PODPISANO DYREKTYWĘ", "Wprowadzono dyrektywę: " + directive.getTitle());
        evt.resolve();
        eventHistoryService.addEvent(evt);
        emitEvent(evt);
    }

    private void updateStability(double deltaSeconds) {
        int warnings = 0, criticals = 0, emergencies = 0;
        for (WarehouseEvent evt : eventHistoryService.getActiveEvents()) {
            switch (evt.getSeverity()) {
                case WARNING: warnings++; break;
                case CRITICAL: criticals++; break;
                case EMERGENCY: emergencies++; break;
                default: break;
            }
        }
        int badZones = 0, warnZones = 0;
        for (StorageZone zone : map.getZones()) {
            if (zone.getStatus() == ZoneStatus.CRITICAL || zone.getStatus() == ZoneStatus.OFFLINE) badZones++;
            else if (zone.getStatus() == ZoneStatus.WARNING) warnZones++;
        }

        double crisisRate = 0.001 * warnings + 0.004 * criticals + 0.008 * emergencies;
        double trustRate = -(0.003 * badZones + 0.001 * warnZones);
        if (criticals + emergencies + badZones + warnZones == 0) {
            crisisRate -= 0.002; // spokojny magazyn wygasza kryzys
            trustRate += 0.001;
        }
        stabilityModel.adjustCrisis(crisisRate * deltaSeconds);
        stabilityModel.adjustTrust(trustRate * deltaSeconds);
    }

    private void checkEndConditions() {
        if (stabilityModel.isGameOver()) {
            finishGame(false, stabilityModel.getGameOverReason());
        } else if (gameMode.isVictoryReached(currentDay, stabilityModel.getTrustLevel(), stabilityModel.getCrisisLevel())) {
            finishGame(true, "Chłodnia przetrwała! " + gameMode.getModeName() + " zakończony sukcesem.");
        }
    }

    private void finishGame(boolean won, String message) {
        if (gameFinished) return;
        gameFinished = true;
        victory = won;
        dispatch(() -> {
            for (SimulationListener l : listeners) l.onGameOver(won, message);
        });
    }

    /** Utylizuje zepsute / niezdatne partie ze wszystkich stref, regałów i palet. */
    public synchronized int disposeSpoiledProducts() {
        int removed = 0;
        for (StorageZone zone : map.getZones()) {
            for (Product p : new java.util.ArrayList<>(zone.getProducts())) {
                if (isDisposable(p)) {
                    zone.getProducts().remove(p);
                    resolveEventById("FOOD-SPOIL-" + p.getId());
                    resolveEventById("PHARMA-BREACH-" + p.getId());
                    removed++;
                }
            }
        }
        for (MapObject obj : map.getMapObjects()) {
            if (obj instanceof Shelf) {
                ((Shelf) obj).getProducts().removeIf(SimulationEngine::isDisposable);
            } else if (obj instanceof Pallet) {
                Pallet pallet = (Pallet) obj;
                if (pallet.getAssignedProduct() != null && isDisposable(pallet.getAssignedProduct())) {
                    pallet.setAssignedProduct(null);
                }
            }
        }
        return removed;
    }

    private static boolean isDisposable(Product p) {
        return p.getStatus() == ProductStatus.SPOILED || p.getStatus() == ProductStatus.DISPOSE;
    }

    private String getTimeString() {
        int hours = (int) (currentDaySeconds / 3600.0);
        int minutes = (int) ((currentDaySeconds % 3600.0) / 60.0);
        int seconds = (int) (currentDaySeconds % 60.0);
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    private void checkDoorOpenAlert(Door door, StorageZone zone, double deltaSeconds, String timeStr) {
        if (door.isOpen() && door.getOpenDurationSeconds() >= 30.0) {
            String evtId = "DOOR-" + door.getId();
            WarehouseEvent existing = eventHistoryService.getEventById(evtId);
            if (existing == null || !existing.isActive()) {
                WarehouseEvent evt = new WarehouseEvent(
                        evtId,
                        WarehouseEventType.DOOR_OPEN_TOO_LONG,
                        EventSeverity.WARNING,
                        currentDay, timeStr, zone.getId(), door.getId(),
                        "ŚLUZA POZOSTAJE OTWARTA",
                        String.format("Drzwi '%s' w strefie %s są otwarte od ponad 30 sekund! Ucieczka chłodu.", door.getName(), zone.getName())
                );
                eventHistoryService.addEvent(evt);
                emitEvent(evt);
                createTask(new AirlockSealTask(nextTaskId(), door), evtId);
            }
        } else if (!door.isOpen()) {
            String evtId = "DOOR-" + door.getId();
            WarehouseEvent existing = eventHistoryService.getEventById(evtId);
            if (existing != null && existing.isActive()) {
                existing.resolve();
                WarehouseEvent resolveEvt = new WarehouseEvent(
                        "RES-" + nextEventId(),
                        WarehouseEventType.DOOR_SECURED,
                        EventSeverity.INFO,
                        currentDay, timeStr, zone.getId(), door.getId(),
                        "ŚLUZA USZCZELNIONA",
                        String.format("Drzwi '%s' zostały zamknięte. Izolacja przywrócona.", door.getName())
                );
                eventHistoryService.addEvent(resolveEvt);
                emitEvent(resolveEvt);
            }
        }
    }

    private void checkCoolingUnitAlert(CoolingUnit unit, StorageZone zone, double deltaSeconds, String timeStr) {
        if (unit.getDeviceStatus() == DeviceStatus.DAMAGED || !unit.isRunning()) {
            String evtId = "COOL-" + unit.getId();
            WarehouseEvent existing = eventHistoryService.getEventById(evtId);
            if (existing == null || !existing.isActive()) {
                WarehouseEvent evt = new WarehouseEvent(
                        evtId,
                        WarehouseEventType.COOLING_UNIT_FAILURE,
                        EventSeverity.EMERGENCY,
                        currentDay, timeStr, zone.getId(), unit.getId(),
                        "AWARIA AGREGATU CHŁODNICZEGO",
                        String.format("Krio-agregat '%s' w strefie %s uległ awarii lub został wyłączony! Brak chłodzenia komory.", unit.getName(), zone.getName())
                );
                eventHistoryService.addEvent(evt);
                emitEvent(evt);
            }
        } else if (unit.isRunning() && unit.getDeviceStatus() == DeviceStatus.OPERATIONAL) {
            String evtId = "COOL-" + unit.getId();
            WarehouseEvent existing = eventHistoryService.getEventById(evtId);
            if (existing != null && existing.isActive()) {
                existing.resolve();
                WarehouseEvent resEvt = new WarehouseEvent(
                        "RES-" + nextEventId(),
                        WarehouseEventType.COOLING_UNIT_REPAIRED,
                        EventSeverity.INFO,
                        currentDay, timeStr, zone.getId(), unit.getId(),
                        "AGREGAT SPRAWNY",
                        String.format("Agregat '%s' wznowił prawidłową pracę.", unit.getName())
                );
                eventHistoryService.addEvent(resEvt);
                emitEvent(resEvt);
            }
        }
    }

    private void checkSensorAlert(TemperatureSensor sensor, StorageZone zone, String timeStr) {
        if (!sensor.isOperational()) {
            String evtId = "SENS-" + sensor.getId();
            WarehouseEvent existing = eventHistoryService.getEventById(evtId);
            if (existing == null || !existing.isActive()) {
                WarehouseEvent evt = new WarehouseEvent(
                        evtId,
                        sensor.getBatteryLevel() <= 0 ? WarehouseEventType.SENSOR_LOW_BATTERY : WarehouseEventType.SENSOR_OFFLINE,
                        EventSeverity.WARNING,
                        currentDay, timeStr, zone.getId(), sensor.getId(),
                        "AWARIA TELEMETRII CZUJNIKA",
                        String.format("Czujnik '%s' w strefie %s nie przesyła danych (bateria: %.0f%%).", sensor.getName(), zone.getName(), sensor.getBatteryLevel())
                );
                eventHistoryService.addEvent(evt);
                emitEvent(evt);
            }
        } else {
            String evtId = "SENS-" + sensor.getId();
            WarehouseEvent existing = eventHistoryService.getEventById(evtId);
            if (existing != null && existing.isActive()) {
                existing.resolve();
            }
        }
    }

    private void checkProductsAlert(StorageZone zone, String timeStr) {
        for (Product p : zone.getProducts()) {
            if (p.isPharmaceutical() && p.getStatus() == ProductStatus.REQUIRES_INSPECTION) {
                String evtId = "PHARMA-BREACH-" + p.getId();
                WarehouseEvent existing = eventHistoryService.getEventById(evtId);
                if (existing == null || !existing.isActive()) {
                    WarehouseEvent evt = new WarehouseEvent(
                            evtId,
                            WarehouseEventType.PHARMA_CHAIN_BREACH,
                            EventSeverity.CRITICAL,
                            currentDay, timeStr, zone.getId(), p.getId(),
                            "NARUSZENIE ŁAŃCUCHA LEKÓW (GDP)",
                            String.format("Partia leków '%s' [%s] została narażona na niewłaściwą temperaturę! Wymagany audyt.", p.getName(), p.getBatchNumber())
                    );
                    eventHistoryService.addEvent(evt);
                    emitEvent(evt);
                    stabilityModel.adjustTrust(-5.0);
                    createTask(new PharmaAuditTask(nextTaskId(), p, zone.getId()), evtId);
                }
            } else if (!p.isPharmaceutical() && (p.getStatus() == ProductStatus.SPOILED || p.getStatus() == ProductStatus.CRITICAL)) {
                String evtId = "FOOD-SPOIL-" + p.getId();
                WarehouseEvent existing = eventHistoryService.getEventById(evtId);
                if (existing == null || !existing.isActive()) {
                    WarehouseEvent evt = new WarehouseEvent(
                            evtId,
                            WarehouseEventType.PRODUCT_SPOILED,
                            p.getStatus() == ProductStatus.SPOILED ? EventSeverity.CRITICAL : EventSeverity.WARNING,
                            currentDay, timeStr, zone.getId(), p.getId(),
                            "ZAGROŻENIE ŚWIEŻOŚCI ŻYWNOŚCI",
                            String.format("Partia '%s' traci przydatność do spożycia (jakość: %.0f%%).", p.getName(), p.getQuality())
                    );
                    eventHistoryService.addEvent(evt);
                    emitEvent(evt);
                    stabilityModel.adjustTrust(-2.0);
                }
            }
        }
    }

    private void evaluateZoneAlarms(StorageZone zone, double currentTemp, boolean sensorOperational, String timeStr) {
        if (!sensorOperational) {
            zone.setStatus(ZoneStatus.OFFLINE);
            if (!zone.isActiveAlarmRaised()) {
                zone.setActiveAlarmRaised(true);
                emitAlarm(zone, "AWARIA TELEMETRII",
                        "Utracono sygnał ze wszystkich czujników temperatury w strefie " + zone.getName() + "!", true);
            }
            return;
        }

        boolean outOfRange = currentTemp < zone.getMinAllowedTemp() || currentTemp > zone.getMaxAllowedTemp();
        boolean isCritical = currentTemp < zone.getMinAllowedTemp() - 2.5 || currentTemp > zone.getMaxAllowedTemp() + 2.5;

        if (outOfRange) {
            zone.setStatus(isCritical ? ZoneStatus.CRITICAL : ZoneStatus.WARNING);

            if (!zone.isActiveAlarmRaised()) {
                zone.setActiveAlarmRaised(true);
                String alarmType = isCritical ? "ALARM KRYTYCZNY TEMPERATURY" : "OSTRZEŻENIE TERMICZNE";
                String msg = String.format("Temperatura w strefie %s wynosi %.1f°C (norma: %.1f°C do %.1f°C)!",
                        zone.getName(), currentTemp, zone.getMinAllowedTemp(), zone.getMaxAllowedTemp());

                WarehouseEvent evt = new WarehouseEvent(
                        "TEMP-" + zone.getId(),
                        WarehouseEventType.TEMPERATURE_OUT_OF_BOUNDS,
                        isCritical ? EventSeverity.CRITICAL : EventSeverity.WARNING,
                        currentDay, timeStr, zone.getId(), null,
                        alarmType, msg
                );
                eventHistoryService.addEvent(evt);
                emitEvent(evt);
                emitAlarm(zone, alarmType, msg, isCritical);
            }
        } else {
            if (zone.isActiveAlarmRaised()) {
                zone.setActiveAlarmRaised(false);
                zone.setStatus(ZoneStatus.NORMAL);
                String resolveMsg = String.format("Temperatura w strefie %s ustabilizowana (%.1f°C).", zone.getName(), currentTemp);

                WarehouseEvent resEvt = new WarehouseEvent(
                        "TEMP-RES-" + nextEventId(),
                        WarehouseEventType.TEMPERATURE_NORMALIZED,
                        EventSeverity.INFO,
                        currentDay, timeStr, zone.getId(), null,
                        "TEMPERATURA W NORMIE", resolveMsg
                );
                eventHistoryService.addEvent(resEvt);
                emitEvent(resEvt);

                eventHistoryService.resolveMatchingEvent(WarehouseEventType.TEMPERATURE_OUT_OF_BOUNDS, zone.getId());
                emitResolve(zone, resolveMsg);
            } else {
                zone.setStatus(ZoneStatus.NORMAL);
            }
        }
    }

    private void accumulatePenalties(double deltaSeconds) {
        for (WarehouseEvent evt : eventHistoryService.getActiveEvents()) {
            double penaltyRate = 0.0;
            if (evt.getSeverity() == EventSeverity.EMERGENCY) {
                penaltyRate = 12.0; // 12 PLN/s za nieusuniętą awarię agregatu
            } else if (evt.getSeverity() == EventSeverity.CRITICAL) {
                penaltyRate = 6.0;  // 6 PLN/s za przekroczenie temp. lub naruszenie leków
            } else if (evt.getSeverity() == EventSeverity.WARNING) {
                penaltyRate = 1.5;  // 1.5 PLN/s za otwarte drzwi / ostrzeżenie
            }

            evt.updateActiveTime(deltaSeconds, penaltyRate);
            double loss = penaltyRate * deltaSeconds;
            this.totalLosses += loss;
            this.costsToday += loss;
            this.budget = Math.max(0.0, this.budget - loss);
        }
    }

    private void notifyListeners(int day, String timeStr) {
        Runnable notification = () -> {
            for (SimulationListener l : listeners) {
                l.onClockTick(day, timeStr);
                l.onStateUpdated();
            }
        };

        try {
            if (Platform.isFxApplicationThread()) {
                notification.run();
            } else {
                Platform.runLater(notification);
            }
        } catch (IllegalStateException e) {
            notification.run();
        }
    }

    private void dispatch(Runnable r) {
        try {
            if (Platform.isFxApplicationThread()) r.run();
            else Platform.runLater(r);
        } catch (IllegalStateException e) {
            r.run();
        }
    }

    private void emitEvent(WarehouseEvent evt) {
        Runnable r = () -> {
            for (SimulationListener l : listeners) {
                l.onEventGenerated(evt);
            }
        };
        try {
            if (Platform.isFxApplicationThread()) r.run();
            else Platform.runLater(r);
        } catch (IllegalStateException e) {
            r.run();
        }
    }

    private void emitAlarm(StorageZone zone, String title, String msg, boolean isCritical) {
        Runnable r = () -> {
            for (SimulationListener l : listeners) {
                l.onAlarmRaised(zone, title, msg, isCritical);
            }
        };
        try {
            if (Platform.isFxApplicationThread()) r.run();
            else Platform.runLater(r);
        } catch (IllegalStateException e) {
            r.run();
        }
    }

    private void emitResolve(StorageZone zone, String msg) {
        Runnable r = () -> {
            for (SimulationListener l : listeners) {
                l.onAlarmResolved(zone, msg);
            }
        };
        try {
            if (Platform.isFxApplicationThread()) r.run();
            else Platform.runLater(r);
        } catch (IllegalStateException e) {
            r.run();
        }
    }

    private String nextEventId() {
        return "EVT-" + eventIdSeq.incrementAndGet();
    }

    public void addListener(SimulationListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SimulationListener listener) {
        listeners.remove(listener);
    }

    public int getCurrentDay() { return currentDay; }
    public double getCurrentDaySeconds() { return currentDaySeconds; }
    public double getBudget() { return budget; }
    public double getTotalLosses() { return totalLosses; }
    public WarehouseMap getMap() { return map; }
    public GameModeStrategy getGameMode() { return gameMode; }
    public WeatherForecast getWeatherForecast() { return weatherForecast; }
    public CrewManager getCrewManager() { return crewManager; }
    public DirectiveBook getDirectiveBook() { return directiveBook; }
    public TrustAndCrisisModel getStabilityModel() { return stabilityModel; }
    public double getEnergyKwh() { return energyKwh; }
    public double getEnergyPriceMultiplier() { return energyPriceMultiplier; }
    public void setEnergyPriceMultiplier(double m) { this.energyPriceMultiplier = Math.max(0.0, m); }
    public ZoneId getPriorityZone() { return priorityZone; }
    public void setPriorityZone(ZoneId zoneId) { this.priorityZone = zoneId; }
    public synchronized void adjustBudget(double delta) { this.budget = Math.max(0.0, budget + delta); }
    public double getClockScale() { return clockScale; }
    public void setClockScale(double clockScale) { this.clockScale = Math.max(0.0, clockScale); }
    public boolean isRandomIncidentsEnabled() { return randomIncidentsEnabled; }
    public void setRandomIncidentsEnabled(boolean enabled) { this.randomIncidentsEnabled = enabled; }
    public boolean isGameFinished() { return gameFinished; }
    public boolean isVictory() { return victory; }
    public double getLastDailyRevenue() { return lastDailyRevenue; }
    /** Liczba komór oczekiwana dziś przez klientów (łącznie z rampą). */
    public int getRequiredStorageZones() { return gameMode.getRequiredStorageZones(currentDay); }

    /** Ile komór brakuje do oczekiwań klientów. */
    public int getMissingStorageZones() { return Math.max(0, getRequiredStorageZones() - map.getZones().size()); }

    /** Koszty poprzedniej doby: energia, pensje i kary za aktywne awarie. */
    public double getLastDailyCosts() { return lastDailyCosts; }
    /** Koszty bieżącej doby (narastająco). */
    public synchronized double getCostsToday() { return costsToday; }

    /**
     * Warunki startowe rozgrywki ("goły start"): budżet i liczebność załogi.
     * Wywoływane przed {@link #start()}.
     */
    public synchronized void configureStart(double startingBudget, int technicians) {
        this.budget = Math.max(0.0, startingBudget);
        crewManager.resetTeam(technicians);
    }
    public int getTasksCompleted() { return tasksCompleted; }
    public String getCurrentTimeString() { return getTimeString(); }
    public EventHistoryService getEventHistoryService() { return eventHistoryService; }
}

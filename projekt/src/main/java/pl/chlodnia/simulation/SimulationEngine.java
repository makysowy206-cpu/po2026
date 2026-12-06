package pl.chlodnia.simulation;

import javafx.application.Platform;
import pl.chlodnia.model.*;
import pl.chlodnia.service.EventHistoryService;

import java.util.List;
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
    private final List<SimulationListener> listeners = new CopyOnWriteArrayList<>();
    private final AtomicInteger eventIdSeq = new AtomicInteger(100);

    private ScheduledExecutorService executor;
    private volatile boolean running = false;
    private volatile double speedMultiplier = 1.0;

    // Budżet i kary
    private double budget = 45000.0;
    private double totalLosses = 0.0;

    // Czas w grze (Dzień 1, 08:00:00)
    private int currentDay = 1;
    private double currentDaySeconds = 8 * 3600.0;

    public SimulationEngine(WarehouseMap map) {
        this(map, new EventHistoryService());
    }

    public SimulationEngine(WarehouseMap map, EventHistoryService eventHistoryService) {
        this.map = map;
        this.temperatureModel = new TemperatureModel();
        this.qualityManager = new ProductQualityManager();
        this.eventHistoryService = eventHistoryService;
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
        if (!running || speedMultiplier == 0.0) {
            return;
        }

        double deltaSeconds = 0.2 * speedMultiplier;
        advanceSimulation(deltaSeconds);
    }

    public void advanceSimulation(double deltaSeconds) {
        // 1. Zegar gry
        currentDaySeconds += deltaSeconds;
        if (currentDaySeconds >= 24 * 3600.0) {
            currentDaySeconds -= 24 * 3600.0;
            currentDay++;
        }

        int hours = (int) (currentDaySeconds / 3600.0);
        int minutes = (int) ((currentDaySeconds % 3600.0) / 60.0);
        int seconds = (int) (currentDaySeconds % 60.0);
        String timeStr = String.format("%02d:%02d:%02d", hours, minutes, seconds);

        // 2. Symulacja procesów stref chłodniczych
        for (StorageZone zone : map.getZones()) {
            double newTemp = temperatureModel.calculateNextTemperature(zone, deltaSeconds);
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
            }

            // Symulacja czujników telemetrycznych
            boolean anySensorWorking = false;
            for (TemperatureSensor sensor : zone.getSensors()) {
                sensor.updateReading(newTemp, deltaSeconds);
                if (sensor.isOperational()) {
                    anySensorWorking = true;
                }
                checkSensorAlert(sensor, zone, timeStr);
            }

            // Ewaluacja produktów i naruszeń jakościowych
            qualityManager.updateZoneProducts(zone, deltaSeconds);
            checkProductsAlert(zone, timeStr);

            // Sprawdzanie progów alarmowych temperatury
            evaluateZoneAlarms(zone, newTemp, anySensorWorking, timeStr);
        }

        // 3. Naliczanie strat finansowych z tytułu trwających aktywnych alarmów
        accumulatePenalties(deltaSeconds);

        // 4. Bezpieczna synchronizacja z JavaFX
        notifyListeners(currentDay, timeStr);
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
    public EventHistoryService getEventHistoryService() { return eventHistoryService; }
}

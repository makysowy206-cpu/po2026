package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;
import pl.chlodnia.service.EventHistoryService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Testy integracji Etapu 2 z silnikiem symulacji (bez zdarzeń losowych). */
public class FrostNetEngineIntegrationTest {

    private WarehouseMap map;
    private SimulationEngine engine;
    private final List<MaintenanceTask> createdTasks = new ArrayList<>();

    @BeforeEach
    public void setUp() {
        map = new WarehouseMap();
        engine = new SimulationEngine(map, new EventHistoryService(), new SevenDaysScenarioMode(), 1L);
        engine.setRandomIncidentsEnabled(false);
        engine.addListener(new SimulationListener() {
            @Override public void onClockTick(int day, String timeStr) {}
            @Override public void onStateUpdated() {}
            @Override public void onAlarmRaised(StorageZone zone, String title, String message, boolean isCritical) {}
            @Override public void onAlarmResolved(StorageZone zone, String message) {}
            @Override public void onTaskCreated(MaintenanceTask task) { createdTasks.add(task); }
        });
    }

    private MaintenanceTask onlyTask(TaskType type) {
        MaintenanceTask found = null;
        for (MaintenanceTask t : engine.getCrewManager().getActiveTasks()) {
            if (t.getType() == type) {
                assertNull(found, "Powinien powstać dokładnie jeden task " + type);
                found = t;
            }
        }
        assertNotNull(found, "Brak taska " + type);
        return found;
    }

    @Test
    @DisplayName("Rozszczelnione okno -> zdarzenie + WindowSealTask; ręczne wykonanie zamyka zdarzenie i daje Zaufanie")
    public void testWindowUnsealedFlow() {
        TechnicalWindow window = map.getZoneById(ZoneId.FOOD_COLD).getWindows().get(0);
        window.forceOpen();
        for (int i = 0; i < 40; i++) engine.advanceSimulation(1.0);

        MaintenanceTask task = onlyTask(TaskType.WINDOW_SEAL);
        assertTrue(createdTasks.contains(task));
        WarehouseEvent evt = engine.getEventHistoryService().getEventById(task.getRelatedEventId());
        assertTrue(evt.isActive());
        assertEquals(WarehouseEventType.WINDOW_UNSEALED, evt.getType());

        double trust = engine.getStabilityModel().getTrustLevel();
        assertTrue(engine.resolveTaskManually(task));
        assertTrue(window.isSealed());
        assertFalse(evt.isActive());
        assertEquals(trust + TaskType.WINDOW_SEAL.getManualTrustReward(), engine.getStabilityModel().getTrustLevel(), 1e-9);
    }

    @Test
    @DisplayName("Oszroniony agregat -> DefrostEvaporatorTask wykonany przez technika")
    public void testFrostTaskByCrew() {
        CoolingUnit unit = map.getZoneById(ZoneId.FREEZER).getCoolingUnits().get(0);
        unit.setFrostLevel(95.0);
        engine.advanceSimulation(1.0);

        MaintenanceTask task = onlyTask(TaskType.DEFROST_EVAPORATOR);
        assertTrue(engine.assignCrewToTask(task));
        for (int i = 0; i < 200 && !task.isCompleted(); i++) engine.advanceSimulation(1.0);

        assertTrue(task.isCompleted());
        assertFalse(unit.isFrosted());
        assertFalse(engine.getEventHistoryService().getEventById(task.getRelatedEventId()).isActive());
        assertEquals(CrewManager.DEFAULT_TECHNICIANS, engine.getCrewManager().getAvailableTechnicians());
    }

    @Test
    @DisplayName("Kolejne takty nie duplikują tasków dla tej samej usterki")
    public void testNoDuplicateTasks() {
        map.getZoneById(ZoneId.FREEZER).getCoolingUnits().get(0).setFrostLevel(95.0);
        for (int i = 0; i < 20; i++) engine.advanceSimulation(1.0);
        onlyTask(TaskType.DEFROST_EVAPORATOR);
    }

    @Test
    @DisplayName("Wyciek czynnika -> PipePressureTask")
    public void testRefrigerantLeakTask() {
        map.getFrostCore().leakRefrigerant(60.0);
        engine.advanceSimulation(1.0);
        MaintenanceTask task = onlyTask(TaskType.PIPE_PRESSURE);
        engine.resolveTaskManually(task);
        assertEquals(100.0, map.getFrostCore().getRefrigerantPercent());
    }

    @Test
    @DisplayName("Awaria Rdzenia: zdarzenie CORE_SHUTDOWN, Kryzys +15, Zaufanie -10 (diagram sekwencji)")
    public void testCoreShutdownPenalty() {
        FrostCore core = map.getFrostCore();
        core.setPowerLevel(5);
        core.toggleOverdrive();
        core.setCoreStress(99.9);
        double trust = engine.getStabilityModel().getTrustLevel();
        double crisis = engine.getStabilityModel().getCrisisLevel();

        engine.advanceSimulation(1.0);

        assertTrue(core.isShutdown());
        WarehouseEvent evt = engine.getEventHistoryService().getEventById("CORE-DOWN-" + core.getId());
        assertNotNull(evt);
        assertEquals(EventSeverity.EMERGENCY, evt.getSeverity());
        // Dodatkowo działa ciągła dynamika stabilności z bieżącego taktu — tolerancja 0.1
        assertEquals(trust - 10.0, engine.getStabilityModel().getTrustLevel(), 0.1);
        assertEquals(crisis + 15.0, engine.getStabilityModel().getCrisisLevel(), 0.1);
    }

    @Test
    @DisplayName("Rdzeń chłodzi ocieploną strefę; priorytet kieruje chłód do strefy priorytetowej")
    public void testCoreDistributionAndPriority() {
        StorageZone pharma = map.getZoneById(ZoneId.PHARMA_COLD);
        StorageZone food = map.getZoneById(ZoneId.FOOD_COLD);
        pharma.setCurrentTemp(pharma.getTargetTemp() + 2.0);
        food.setCurrentTemp(food.getTargetTemp() + 2.0);

        var even = engine.distributeCoreCooling();
        assertEquals(even.get(ZoneId.PHARMA_COLD), even.get(ZoneId.FOOD_COLD), 1e-9);

        engine.setPriorityZone(ZoneId.PHARMA_COLD);
        var prio = engine.distributeCoreCooling();
        assertEquals(prio.get(ZoneId.FOOD_COLD) * SimulationEngine.PRIORITY_ZONE_WEIGHT, prio.get(ZoneId.PHARMA_COLD), 1e-9);
        double sum = prio.values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(map.getFrostCore().getCoolingOutputKw(), sum, 1e-9);
    }

    @Test
    @DisplayName("Energia Rdzenia kosztuje budżet")
    public void testEnergyCost() {
        double budget = engine.getBudget();
        engine.advanceSimulation(10.0);
        assertTrue(engine.getEnergyKwh() > 0);
        assertTrue(engine.getBudget() < budget);
    }

    @Test
    @DisplayName("Przetrwanie 7 dni kończy scenariusz zwycięstwem i zatrzymuje symulację")
    public void testVictoryAfterSevenDays() {
        AtomicBoolean won = new AtomicBoolean(false);
        engine.addListener(new SimulationListener() {
            @Override public void onClockTick(int day, String timeStr) {}
            @Override public void onStateUpdated() {}
            @Override public void onAlarmRaised(StorageZone zone, String title, String message, boolean isCritical) {}
            @Override public void onAlarmResolved(StorageZone zone, String message) {}
            @Override public void onGameOver(boolean victory, String message) { won.set(victory); }
        });
        engine.setClockScale(24 * 3600.0); // 1 s symulacji = 1 doba
        for (int i = 0; i < 7; i++) engine.advanceSimulation(1.0);

        assertTrue(engine.isGameFinished());
        assertTrue(engine.isVictory());
        assertTrue(won.get());
        int day = engine.getCurrentDay();
        engine.advanceSimulation(1.0);
        assertEquals(day, engine.getCurrentDay(), "Po końcu gry zegar stoi");
    }

    @Test
    @DisplayName("Utrata Zaufania kończy grę porażką")
    public void testDefeat() {
        AtomicReference<String> msg = new AtomicReference<>();
        engine.addListener(new SimulationListener() {
            @Override public void onClockTick(int day, String timeStr) {}
            @Override public void onStateUpdated() {}
            @Override public void onAlarmRaised(StorageZone zone, String title, String message, boolean isCritical) {}
            @Override public void onAlarmResolved(StorageZone zone, String message) {}
            @Override public void onGameOver(boolean victory, String message) { msg.set(message); }
        });
        engine.getStabilityModel().adjustTrust(-1000.0);
        engine.advanceSimulation(1.0);
        assertTrue(engine.isGameFinished());
        assertFalse(engine.isVictory());
        assertNotNull(msg.get());
    }

    @Test
    @DisplayName("Zdarzenia losowe są deterministyczne dla tego samego ziarna")
    public void testDeterministicIncidents() {
        SimulationEngine a = new SimulationEngine(new WarehouseMap(), new EventHistoryService(), new SevenDaysScenarioMode(), 99L);
        SimulationEngine b = new SimulationEngine(new WarehouseMap(), new EventHistoryService(), new SevenDaysScenarioMode(), 99L);
        for (int i = 0; i < 3000; i++) {
            a.advanceSimulation(1.0);
            b.advanceSimulation(1.0);
        }
        assertEquals(a.getCrewManager().getActiveTasks().size(), b.getCrewManager().getActiveTasks().size());
        assertEquals(a.getStabilityModel().getTrustLevel(), b.getStabilityModel().getTrustLevel(), 1e-9);
    }
}

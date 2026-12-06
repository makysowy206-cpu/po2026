package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MaintenanceTaskTest {

    private CrewManager crew;
    private TechnicalWindow window;
    private WindowSealTask windowTask;

    @BeforeEach
    public void setUp() {
        crew = new CrewManager(2);
        window = new TechnicalWindow("WIN_T", "Okno", 0, 0, ZoneId.FREEZER);
        window.forceOpen();
        windowTask = new WindowSealTask("TASK_1", window);
        crew.addTask(windowTask);
    }

    @Test
    @DisplayName("Ręczne wykonanie taska natychmiast usuwa usterkę")
    public void testManualResolution() {
        assertTrue(crew.resolveManually(windowTask));
        assertTrue(window.isSealed());
        assertTrue(windowTask.isCompleted());
        assertEquals(1.0, windowTask.getProgress());
        assertTrue(crew.getActiveTasks().isEmpty());
        assertFalse(crew.resolveManually(windowTask), "Drugi raz nie można wykonać tego samego taska");
    }

    @Test
    @DisplayName("Technik postępuje z pracą i wraca do puli po ukończeniu")
    public void testCrewProgressAndRelease() {
        assertTrue(crew.assignCrewToTask(windowTask));
        assertEquals(1, crew.getAvailableTechnicians());

        double half = TaskType.WINDOW_SEAL.getCrewDurationSeconds() / 2.0;
        assertTrue(crew.updateTasks(half, 1.0).isEmpty());
        assertEquals(0.5, windowTask.getProgress(), 1e-9);
        assertFalse(window.isSealed());

        List<MaintenanceTask> done = crew.updateTasks(half, 1.0);
        assertEquals(List.of(windowTask), done);
        assertTrue(window.isSealed());
        assertEquals(2, crew.getAvailableTechnicians());
    }

    @Test
    @DisplayName("Wydajność ekipy przyspiesza pracę (nadgodziny)")
    public void testEfficiency() {
        crew.setEfficiency(1.5);
        crew.assignCrewToTask(windowTask);
        crew.updateTasks(TaskType.WINDOW_SEAL.getCrewDurationSeconds() / 1.5, 1.0);
        assertTrue(windowTask.isCompleted());
    }

    @Test
    @DisplayName("Nie można wysłać więcej techników niż jest dostępnych")
    public void testNoFreeTechnicians() {
        CrewManager small = new CrewManager(1);
        TechnicalWindow w2 = new TechnicalWindow("WIN_2", "Okno 2", 0, 0, ZoneId.FREEZER);
        w2.forceOpen();
        WindowSealTask t1 = new WindowSealTask("T1", window);
        WindowSealTask t2 = new WindowSealTask("T2", w2);
        small.addTask(t1);
        small.addTask(t2);
        assertTrue(small.assignCrewToTask(t1));
        assertFalse(small.assignCrewToTask(t2));
        assertFalse(small.assignCrewToTask(t1), "Task już ma technika");
    }

    @Test
    @DisplayName("Task jest anulowany, gdy problem zniknął sam, a technik wraca")
    public void testObsoleteTaskCancelled() {
        crew.assignCrewToTask(windowTask);
        window.seal();
        crew.updateTasks(1.0, 1.0);
        assertTrue(windowTask.isCancelled());
        assertTrue(crew.getActiveTasks().isEmpty());
        assertEquals(2, crew.getAvailableTechnicians());
    }

    @Test
    @DisplayName("Każdy typ taska naprawia swój obiekt (polimorfizm applyFix)")
    public void testAllTaskTypesFixTargets() {
        CoolingUnit unit = new CoolingUnit("C", "Agregat", 0, 0, ZoneId.FREEZER, -22.0, 20.0);
        unit.setFrostLevel(90.0);
        MaintenanceTask defrost = new DefrostEvaporatorTask("T_D", unit);

        FrostCore core = new FrostCore("CORE", "Rdzeń", 0, 0);
        core.leakRefrigerant(70.0);
        MaintenanceTask pipe = new PipePressureTask("T_P", core);

        StorageZone zone = new StorageZone(ZoneId.FREEZER, "M", -22.0, -22.0, -25.0, -18.0, 0, 0, 2, 2, 5, 60.0);
        TemperatureSensor sensor = new TemperatureSensor("S", "Czujnik", 0, 0, ZoneId.FREEZER, -22.0);
        sensor.applyDrift(2.5);
        MaintenanceTask calib = new SensorCalibrationTask("T_S", sensor, zone);

        Door door = new Door("D", "Śluza", 0, 0, true, ZoneId.FREEZER, "Korytarz");
        door.setOpen(true);
        MaintenanceTask airlock = new AirlockSealTask("T_A", door);

        for (MaintenanceTask t : List.of(defrost, pipe, calib, airlock)) {
            assertTrue(t.isProblemPresent(), t.getType() + " powinien wykrywać usterkę");
            t.resolveManually();
            assertFalse(t.isProblemPresent(), t.getType() + " powinien usunąć usterkę");
        }
        assertEquals(0.0, unit.getFrostLevel());
        assertEquals(100.0, core.getRefrigerantPercent());
        assertEquals(0.0, sensor.getCalibrationError());
        assertFalse(door.isOpen());
    }

    @Test
    @DisplayName("Audyt GDP certyfikuje partię leków o dobrej jakości")
    public void testPharmaAudit() {
        Product vax = new Product("P", "Szczepionka", ProductCategory.PHARMA_VACCINE, "LOT", 10, "fiol",
                "2026-11-01", "2027-11-01", 2.0, 8.0);
        PharmaAuditTask audit = new PharmaAuditTask("T_PH", vax, ZoneId.PHARMA_COLD);
        audit.resolveManually();
        assertTrue(audit.isCertified());
        assertEquals(ProductStatus.SAFE, vax.getStatus());
    }
}

package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class SimulationEngineTest {

    private WarehouseMap map;
    private SimulationEngine engine;

    @BeforeEach
    public void setUp() {
        map = new WarehouseMap();
        engine = new SimulationEngine(map);
    }

    @Test
    @DisplayName("Zegar symulacji poprawnie odlicza czas i dni")
    public void testSimulationClockAdvances() {
        double initialSeconds = engine.getCurrentDaySeconds();
        int initialDay = engine.getCurrentDay();

        // Zegar gry biegnie clockScale razy szybciej niż fizyka: 1 h zegara = 3600 / clockScale s symulacji
        engine.advanceSimulation(3600.0 / engine.getClockScale());

        assertEquals(initialSeconds + 3600.0, engine.getCurrentDaySeconds(), 0.1);
        assertEquals(initialDay, engine.getCurrentDay());

        // 16 h do północy -> kolejny dzień
        engine.advanceSimulation(16 * 3600.0 / engine.getClockScale());
        assertEquals(initialDay + 1, engine.getCurrentDay());
    }

    @Test
    @DisplayName("Przekroczenie progu emituje dokładnie JEDEN alarm i nie spamuje w kolejnych krokach")
    public void testAlarmThresholdMonitoringAndNoDuplicateSpam() {
        AtomicInteger alarmsCount = new AtomicInteger(0);
        AtomicInteger resolvesCount = new AtomicInteger(0);

        engine.addListener(new SimulationListener() {
            @Override
            public void onClockTick(int day, String timeStr) {}

            @Override
            public void onStateUpdated() {}

            @Override
            public void onAlarmRaised(StorageZone zone, String title, String message, boolean isCritical) {
                alarmsCount.incrementAndGet();
            }

            @Override
            public void onAlarmResolved(StorageZone zone, String message) {
                resolvesCount.incrementAndGet();
            }

            @Override
            public void onEventGenerated(WarehouseEvent event) {}
        });

        StorageZone freezer = map.getZoneById(ZoneId.FREEZER);
        assertNotNull(freezer);

        for (CoolingUnit u : freezer.getCoolingUnits()) u.setRunning(false);
        for (Door d : freezer.getDoors()) d.setOpen(true);

        for (int i = 0; i < 20; i++) {
            engine.advanceSimulation(10.0);
        }

        assertTrue(freezer.getCurrentTemp() > freezer.getMaxAllowedTemp());
        assertTrue(freezer.isActiveAlarmRaised());
        assertEquals(1, alarmsCount.get(), "System powinien wygenerować dokładnie jeden aktywny alarm, bez powielania w każdym cyklu");

        for (Door d : freezer.getDoors()) d.setOpen(false);
        for (CoolingUnit u : freezer.getCoolingUnits()) {
            u.setRunning(true);
            u.setHealth(100.0);
        }
        freezer.setCurrentTemp(-22.0);

        engine.advanceSimulation(1.0);

        assertFalse(freezer.isActiveAlarmRaised(), "Po powrocie do normy flaga alarmu powinna zostać wyczyszczona");
        assertEquals(1, resolvesCount.get(), "Powinien zostać wygenerowany dokładnie jeden komunikat o rozwiązaniu problemu");
    }

    @Test
    @DisplayName("Utrata zasilania czujnika oznacza strefę jako OFFLINE i zgłasza błąd telemetrii")
    public void testSensorFailureTelemetryAlarm() {
        AtomicInteger telemetryAlarms = new AtomicInteger(0);

        engine.addListener(new SimulationListener() {
            @Override
            public void onClockTick(int day, String timeStr) {}
            @Override
            public void onStateUpdated() {}
            @Override
            public void onAlarmRaised(StorageZone zone, String title, String message, boolean isCritical) {
                if (title.contains("TELEMETRII")) {
                    telemetryAlarms.incrementAndGet();
                }
            }
            @Override
            public void onAlarmResolved(StorageZone zone, String message) {}
            @Override
            public void onEventGenerated(WarehouseEvent event) {}
        });

        StorageZone pharma = map.getZoneById(ZoneId.PHARMA_COLD);
        for (TemperatureSensor s : pharma.getSensors()) {
            s.setBatteryLevel(0.0);
        }

        engine.advanceSimulation(1.0);

        assertEquals(ZoneStatus.OFFLINE, pharma.getStatus());
        assertEquals(1, telemetryAlarms.get(), "Awaria czujnika powinna wygenerować alarm braku telemetrii");
    }
}

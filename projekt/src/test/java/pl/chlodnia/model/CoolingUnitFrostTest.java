package pl.chlodnia.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CoolingUnitFrostTest {

    private CoolingUnit unit;

    @BeforeEach
    public void setUp() {
        unit = new CoolingUnit("COOL_T", "Agregat Test", 0, 0, ZoneId.FREEZER, -22.0, 20.0);
    }

    @Test
    @DisplayName("Szron narasta szybciej przy wyższej wilgotności")
    public void testFrostDependsOnHumidity() {
        CoolingUnit dry = new CoolingUnit("COOL_D", "Suchy", 0, 0, ZoneId.FREEZER, -22.0, 20.0);
        unit.accumulateFrost(90.0, 100.0);
        dry.accumulateFrost(30.0, 100.0);
        assertTrue(unit.getFrostLevel() > dry.getFrostLevel());
        assertEquals(CoolingUnit.FROST_RATE_AT_FULL_HUMIDITY * 0.9 * 100.0, unit.getFrostLevel(), 1e-9);
    }

    @Test
    @DisplayName("Oszroniony parownik traci wydajność i wymaga przeglądu")
    public void testFrostReducesPowerAndChangesStatus() {
        unit.setFrostLevel(100.0);
        unit.accumulateFrost(50.0, 1.0); // przelicza status
        assertTrue(unit.isFrosted());
        assertEquals(DeviceStatus.MAINTENANCE_REQUIRED, unit.getDeviceStatus());
        assertEquals(20.0 * 0.4, unit.getEffectiveCoolingPower(), 1e-9);
    }

    @Test
    @DisplayName("Odszranianie przywraca pełną wydajność")
    public void testDefrostRestoresEfficiency() {
        unit.setFrostLevel(80.0);
        unit.accumulateFrost(50.0, 1.0);
        unit.defrost();
        assertEquals(0.0, unit.getFrostLevel());
        assertEquals(DeviceStatus.OPERATIONAL, unit.getDeviceStatus());
        assertEquals(20.0, unit.getEffectiveCoolingPower(), 1e-9);
    }

    @Test
    @DisplayName("Wyłączony agregat nie szronieje")
    public void testNoFrostWhenOff() {
        unit.toggleRunning();
        unit.accumulateFrost(99.0, 1000.0);
        assertEquals(0.0, unit.getFrostLevel());
    }

    @Test
    @DisplayName("Naprawa nie usuwa szronu")
    public void testRepairKeepsFrost() {
        unit.setFrostLevel(90.0);
        unit.repair();
        assertEquals(90.0, unit.getFrostLevel());
        assertEquals(DeviceStatus.MAINTENANCE_REQUIRED, unit.getDeviceStatus());
    }
}

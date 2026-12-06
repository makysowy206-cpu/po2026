package pl.chlodnia.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class FrostCoreTest {

    private FrostCore core;

    @BeforeEach
    public void setUp() {
        core = new FrostCore("CORE_T", "Rdzeń Test", 0, 0);
    }

    @Test
    @DisplayName("Overdrive zwiększa moc chłodzenia o 50%")
    public void testOverdriveBoostsCooling() {
        core.setPowerLevel(4);
        double normal = core.getCoolingOutputKw();
        core.toggleOverdrive();
        assertTrue(core.isOverdriveActive());
        assertEquals(normal * 1.5, core.getCoolingOutputKw(), 1e-9);
    }

    @Test
    @DisplayName("Overdrive nie włącza się przy mocy 0")
    public void testOverdriveRequiresPower() {
        core.setPowerLevel(0);
        core.toggleOverdrive();
        assertFalse(core.isOverdriveActive());
        assertEquals(0.0, core.getCoolingOutputKw());
    }

    @Test
    @DisplayName("Poziom mocy spoza 0–5 jest odrzucany")
    public void testInvalidPowerLevel() {
        assertThrows(IllegalArgumentException.class, () -> core.setPowerLevel(6));
        assertThrows(IllegalArgumentException.class, () -> core.setPowerLevel(-1));
    }

    @Test
    @DisplayName("Ostrzeżenie o przegrzaniu jest zgłaszane raz po przekroczeniu 75%")
    public void testOverheatWarningRaisedOnce() {
        core.setPowerLevel(5);
        core.toggleOverdrive();
        core.setCoreStress(74.9);
        assertEquals(FrostCore.CoreAlert.OVERHEAT_WARNING, core.update(1.0));
        assertEquals(FrostCore.CoreAlert.NONE, core.update(1.0));
    }

    @Test
    @DisplayName("Stres 100% powoduje awaryjne wyłączenie i blokadę rozruchu")
    public void testShutdownAtFullStress() {
        core.setPowerLevel(5);
        core.toggleOverdrive();
        core.setCoreStress(99.5);

        assertEquals(FrostCore.CoreAlert.SHUTDOWN, core.update(1.0));
        assertTrue(core.isShutdown());
        assertFalse(core.isOverdriveActive());
        assertEquals(0, core.getPowerLevel());
        assertEquals(0.0, core.getCoolingOutputKw());
        assertFalse(core.setPowerLevel(3), "Rozruch zablokowany, dopóki rdzeń się nie schłodzi");
    }

    @Test
    @DisplayName("Po schłodzeniu poniżej 40% rdzeń można uruchomić ponownie")
    public void testRestartAfterCooldown() {
        core.setPowerLevel(5);
        core.toggleOverdrive();
        core.setCoreStress(99.9);
        core.update(1.0);
        assertTrue(core.isShutdown());

        // 0.25 %/s chłodzenia: ze 100% do <40% potrzeba > 240 s
        for (int i = 0; i < 250; i++) {
            core.update(1.0);
        }
        assertFalse(core.isShutdown());
        assertTrue(core.setPowerLevel(3));
    }

    @Test
    @DisplayName("Niska moc bez Overdrive pozwala rdzeniowi odpocząć")
    public void testStressCoolsDownAtNormalPower() {
        core.setPowerLevel(2);
        core.setCoreStress(50.0);
        core.update(10.0);
        assertTrue(core.getCoreStress() < 50.0);
    }

    @Test
    @DisplayName("Mało czynnika chłodniczego obniża wydajność rdzenia")
    public void testLowRefrigerantReducesOutput() {
        core.setPowerLevel(3);
        double full = core.getCoolingOutputKw();
        core.leakRefrigerant(90.0); // zostaje 10%
        assertEquals(full * 0.5, core.getCoolingOutputKw(), 1e-9);
        core.refillRefrigerant(500.0);
        assertEquals(100.0, core.getRefrigerantPercent());
    }

    @Test
    @DisplayName("Licznik energii rośnie zgodnie z poborem mocy")
    public void testEnergyAccounting() {
        core.setPowerLevel(2);
        double kw = core.getEnergyConsumptionKw();
        core.update(3600.0);
        assertEquals(kw, core.getEnergyConsumedKwh(), 1e-9);
    }
}

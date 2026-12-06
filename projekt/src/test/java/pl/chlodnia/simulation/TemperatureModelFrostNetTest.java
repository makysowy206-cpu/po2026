package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;

import static org.junit.jupiter.api.Assertions.*;

/** Testy rozszerzonego modelu cieplnego FROSTNET (pogoda, pierścienie, okna, Rdzeń). */
public class TemperatureModelFrostNetTest {

    private TemperatureModel model;

    private StorageZone freezer() {
        StorageZone z = new StorageZone(ZoneId.FREEZER, "MROŹNIA", -22.0, -22.0, -25.0, -18.0, 1, 1, 10, 8, 10, 60.0);
        z.getWindows().add(new TechnicalWindow("WIN_T", "Okno", 1, 1, ZoneId.FREEZER));
        return z;
    }

    @BeforeEach
    public void setUp() {
        model = new TemperatureModel();
    }

    @Test
    @DisplayName("Stara sygnatura = nowa z AMBIENT_TEMP i bez Rdzenia")
    public void testBackwardCompatibility() {
        StorageZone a = freezer();
        StorageZone b = freezer();
        assertEquals(model.calculateNextTemperature(a, 60.0),
                model.calculateNextTemperature(b, 60.0, TemperatureModel.AMBIENT_TEMP, 0.0), 1e-12);
    }

    @Test
    @DisplayName("Fala upałów nagrzewa strefę szybciej")
    public void testHeatWaveWarmsFaster() {
        double mild = model.calculateNextTemperature(freezer(), 60.0, 20.0, 0.0);
        double heat = model.calculateNextTemperature(freezer(), 60.0, 38.0, 0.0);
        assertTrue(heat > mild);
    }

    @Test
    @DisplayName("Lepsza izolacja pierścienia ogranicza napływ ciepła")
    public void testRingInsulation() {
        StorageZone inner = freezer();
        StorageZone outer = freezer();
        new RingLayer(1, "I", 0.92).addSector(inner);
        new RingLayer(3, "III", 0.55).addSector(outer);
        double tInner = model.calculateNextTemperature(inner, 60.0, 30.0, 0.0);
        double tOuter = model.calculateNextTemperature(outer, 60.0, 30.0, 0.0);
        assertTrue(tOuter > tInner);
    }

    @Test
    @DisplayName("Rozszczelnione okno zwiększa napływ ciepła")
    public void testUnsealedWindow() {
        StorageZone sealed = freezer();
        StorageZone open = freezer();
        open.getWindows().get(0).forceOpen();
        assertTrue(model.calculateNextTemperature(open, 60.0, 30.0, 0.0)
                > model.calculateNextTemperature(sealed, 60.0, 30.0, 0.0));
    }

    @Test
    @DisplayName("Wsparcie Rdzenia chłodzi ocieploną strefę, ale nie poniżej nastawy")
    public void testCoreBonus() {
        StorageZone warm = freezer();
        warm.setCurrentTemp(-15.0);
        double withoutCore = model.calculateNextTemperature(warm, 60.0, 21.0, 0.0);
        double withCore = model.calculateNextTemperature(warm, 60.0, 21.0, 30.0);
        assertTrue(withCore < withoutCore);

        StorageZone cold = freezer();
        cold.setCurrentTemp(-23.0); // poniżej nastawy -22
        StorageZone coldTwin = freezer();
        coldTwin.setCurrentTemp(-23.0);
        assertEquals(model.calculateNextTemperature(cold, 60.0, 21.0, 0.0),
                model.calculateNextTemperature(coldTwin, 60.0, 21.0, 30.0), 1e-12,
                "Termostat: Rdzeń nie dochładza strefy poniżej nastawy");
    }

    @Test
    @DisplayName("Oszroniony agregat słabiej chłodzi strefę")
    public void testFrostedUnitCoolsLess() {
        StorageZone clean = freezer();
        StorageZone frosted = freezer();
        clean.setCurrentTemp(-12.0);
        frosted.setCurrentTemp(-12.0);
        clean.getCoolingUnits().add(new CoolingUnit("C1", "A", 0, 0, ZoneId.FREEZER, -22.0, 18.0));
        CoolingUnit icy = new CoolingUnit("C2", "B", 0, 0, ZoneId.FREEZER, -22.0, 18.0);
        icy.setFrostLevel(100.0);
        frosted.getCoolingUnits().add(icy);
        assertTrue(model.calculateNextTemperature(frosted, 60.0) > model.calculateNextTemperature(clean, 60.0));
    }
}

package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;

import static org.junit.jupiter.api.Assertions.*;

public class TemperatureModelTest {

    private TemperatureModel model;
    private StorageZone zone;
    private CoolingUnit coolingUnit;
    private Door door;

    @BeforeEach
    public void setUp() {
        model = new TemperatureModel();
        // Mroźnia: cel -22°C, start -22°C
        zone = new StorageZone(ZoneId.FREEZER, "MROŹNIA TEST", -22.0, -22.0, -25.0, -18.0, 1, 1, 10, 8, 10, 60.0);

        coolingUnit = new CoolingUnit("COOL_TEST", "Agregat Test", 2, 2, ZoneId.FREEZER, -22.0, 18.0);
        door = new Door("DOOR_TEST", "Śluza Test", 5, 9, true, ZoneId.FREEZER, "Korytarz");

        zone.getCoolingUnits().add(coolingUnit);
        zone.getDoors().add(door);
    }

    @Test
    @DisplayName("Temperatura wzrasta gdy agregat jest wyłączony")
    public void testAmbientWarmingWhenCoolerIsOff() {
        coolingUnit.setRunning(false);
        door.setOpen(false);

        double initialTemp = zone.getCurrentTemp();
        double nextTemp = model.calculateNextTemperature(zone, 60.0); // 60 sekund

        assertTrue(nextTemp > initialTemp, "Temperatura w wyłączonej chłodni powinna wzrosnąć z powodu przenikania ciepła");
    }

    @Test
    @DisplayName("Otwarte drzwi drastycznie przyspieszają napływ ciepła")
    public void testDoorOpeningIncreasesHeatFlux() {
        coolingUnit.setRunning(false);

        // Krok z zamkniętymi drzwiami
        door.setOpen(false);
        double tempClosedDoor = model.calculateNextTemperature(zone, 30.0);
        double deltaClosed = tempClosedDoor - zone.getCurrentTemp();

        // Krok z otwartymi drzwiami
        door.setOpen(true);
        double tempOpenDoor = model.calculateNextTemperature(zone, 30.0);
        double deltaOpen = tempOpenDoor - zone.getCurrentTemp();

        assertTrue(deltaOpen > deltaClosed * 2.0, "Otwarte drzwi powinny powodować wielokrotnie większy przyrost temperatury");
    }

    @Test
    @DisplayName("Sprawny agregat skutecznie obniża podwyższoną temperaturę")
    public void testCoolingUnitLowersTemperature() {
        zone.setCurrentTemp(-12.0); // Ocieplona komora
        coolingUnit.setRunning(true);
        door.setOpen(false);

        double nextTemp = model.calculateNextTemperature(zone, 60.0);

        assertTrue(nextTemp < -12.0, "Działający agregat powinien obniżać temperaturę w stronę nastawy -22°C");
    }

    @Test
    @DisplayName("Model nie dopuszcza skoków poza fizyczne granice")
    public void testThermodynamicLimits() {
        zone.setCurrentTemp(18.0);
        coolingUnit.setRunning(false);
        door.setOpen(true);

        double nextTemp = model.calculateNextTemperature(zone, 3600.0); // 1 godzina
        assertTrue(nextTemp <= TemperatureModel.MAX_PHYSICAL_TEMP, "Temperatura nie może przekroczyć fizycznego maksimum");
    }
}

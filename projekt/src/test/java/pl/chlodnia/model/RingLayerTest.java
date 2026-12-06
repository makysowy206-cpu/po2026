package pl.chlodnia.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class RingLayerTest {

    private StorageZone zone(ZoneId id, double temp) {
        return new StorageZone(id, id.name(), temp, temp, temp - 3, temp + 3, 0, 0, 2, 2, 5, 50.0);
    }

    @Test
    @DisplayName("Dodanie sektora przypisuje mu indeks i izolację pierścienia")
    public void testAddSectorAssignsRing() {
        RingLayer ring = new RingLayer(1, "Pierścień I", 0.92);
        StorageZone z = zone(ZoneId.PHARMA_COLD, 5.0);
        assertEquals(0, z.getRingIndex());
        ring.addSector(z);
        assertEquals(1, z.getRingIndex());
        assertEquals(0.92, z.getInsulationFactor());
        assertTrue(ring.contains(ZoneId.PHARMA_COLD));
    }

    @Test
    @DisplayName("Średnia temperatura pierścienia")
    public void testAverageTemp() {
        RingLayer ring = new RingLayer(2, "Pierścień II", 0.75);
        ring.addSector(zone(ZoneId.FREEZER, -20.0));
        ring.addSector(zone(ZoneId.FOOD_COLD, 4.0));
        assertEquals(-8.0, ring.getAverageTemp(), 1e-9);
    }

    @Test
    @DisplayName("Niepoprawny współczynnik izolacji jest odrzucany")
    public void testInvalidInsulation() {
        assertThrows(IllegalArgumentException.class, () -> new RingLayer(1, "X", 1.0));
        assertThrows(IllegalArgumentException.class, () -> new RingLayer(1, "X", -0.1));
    }

    @Test
    @DisplayName("Mapa magazynu ma Rdzeń, 3 pierścienie i okno w każdej strefie")
    public void testWarehouseMapLayout() {
        WarehouseMap map = new WarehouseMap();
        assertNotNull(map.getFrostCore());
        assertEquals(3, map.getRings().size());
        for (StorageZone z : map.getZones()) {
            assertTrue(z.getRingIndex() >= 1, "Każda strefa należy do pierścienia: " + z.getId());
            assertEquals(1, z.getWindows().size());
        }
        assertEquals(1, map.getRingOf(ZoneId.PHARMA_COLD).getRingIndex());
    }

    @Test
    @DisplayName("Okno techniczne liczy czas rozszczelnienia")
    public void testTechnicalWindow() {
        TechnicalWindow w = new TechnicalWindow("WIN_T", "Okno", 0, 0, ZoneId.FREEZER);
        w.updateSimulation(100.0);
        assertEquals(0.0, w.getUnsealedDurationSeconds());
        w.forceOpen();
        w.updateSimulation(31.0);
        assertTrue(w.isAlertThresholdExceeded());
        w.seal();
        assertTrue(w.isSealed());
        assertEquals(0.0, w.getUnsealedDurationSeconds());
    }
}

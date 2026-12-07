package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;
import pl.chlodnia.service.EventHistoryService;

import static org.junit.jupiter.api.Assertions.*;

public class ConstructionAndEconomyTest {

    private WarehouseMap map;
    private SimulationEngine engine;

    @BeforeEach
    public void setUp() {
        map = new WarehouseMap();
        engine = new SimulationEngine(map, new EventHistoryService(), new SevenDaysScenarioMode(), 1L);
        engine.setRandomIncidentsEnabled(false);
    }

    private RingSector firstEmpty(int ring) {
        for (RingSector s : map.getSectors()) {
            if (s.getRingIndex() == ring && s.isEmpty()) return s;
        }
        fail("Brak wolnego sektora w pierścieniu " + ring);
        return null;
    }

    @Test
    @DisplayName("Siatka: 18 sektorów, 6 stref startowych (w tym rampa), reszta wolna")
    public void testSectorGrid() {
        assertEquals(18, map.getSectors().size());
        long occupied = map.getSectors().stream().filter(s -> !s.isEmpty()).count();
        assertEquals(6, occupied);
        assertNotNull(map.getSectorOfZone(ZoneId.LOADING_DOCK));
        assertEquals(3, map.getZoneById(ZoneId.LOADING_DOCK).getRingIndex());
    }

    @Test
    @DisplayName("Stacja agregatów dokłada agregat najbliższej strefie w pierścieniu i pobiera opłatę")
    public void testCoolerStation() {
        RingSector sector = firstEmpty(1);
        StorageZone served = map.findNearestZone(sector);
        int units = served.getCoolingUnits().size();
        double budget = engine.getBudget();

        Building b = engine.constructBuilding(sector, BuildingType.COOLER_STATION);

        assertNotNull(b);
        assertSame(b, sector.getBuilding());
        assertEquals(units + 1, served.getCoolingUnits().size());
        assertEquals(1, served.getRingIndex());
        assertEquals(budget - BuildingType.COOLER_STATION.getCostPln(), engine.getBudget(), 1e-9);
        assertNull(engine.constructBuilding(sector, BuildingType.WORKSHOP), "Sektor zajęty");
    }

    @Test
    @DisplayName("Warsztat dodaje technika")
    public void testWorkshop() {
        int techs = engine.getCrewManager().getTotalTechnicians();
        assertNotNull(engine.constructBuilding(firstEmpty(2), BuildingType.WORKSHOP));
        assertEquals(techs + 1, engine.getCrewManager().getTotalTechnicians());
    }

    @Test
    @DisplayName("Rozbudowa tworzy nową strefę z wyposażeniem; drugiej takiej nie da się postawić")
    public void testStorageExpansion() {
        RingSector sector = firstEmpty(3);
        Building b = engine.constructBuilding(sector, BuildingType.STORAGE_EXPANSION_FREEZER);
        StorageZone zone = map.getZoneById(ZoneId.EXPANSION_FREEZER);

        assertNotNull(b);
        assertNotNull(zone);
        assertSame(zone, sector.getZone());
        assertEquals(3, zone.getRingIndex());
        assertEquals(1, zone.getWindows().size());
        assertFalse(zone.getProducts().isEmpty());
        assertNotNull(engine.checkCanBuild(firstEmpty(3), BuildingType.STORAGE_EXPANSION_FREEZER));
        engine.advanceSimulation(1.0); // nowa strefa jest symulowana bez błędów
    }

    @Test
    @DisplayName("Brak środków blokuje budowę")
    public void testNotEnoughMoney() {
        engine.adjustBudget(-engine.getBudget());
        assertNotNull(engine.checkCanBuild(firstEmpty(1), BuildingType.WORKSHOP));
        assertNull(engine.constructBuilding(firstEmpty(1), BuildingType.WORKSHOP));
    }

    @Test
    @DisplayName("Nowy dzień przynosi przychód zależny od Zaufania")
    public void testDailyRevenue() {
        double expected = engine.computeDailyRevenue();
        assertTrue(expected > 0);
        engine.getStabilityModel().adjustTrust(-50.0);
        assertTrue(engine.computeDailyRevenue() < expected, "Niższe zaufanie = mniejszy przychód");
        engine.getStabilityModel().adjustTrust(50.0);

        double budget = engine.getBudget();
        engine.setClockScale(16 * 3600.0); // z 08:00 do północy jednym krokiem
        engine.advanceSimulation(1.0);
        assertEquals(2, engine.getCurrentDay());
        assertTrue(engine.getLastDailyRevenue() > 0);
        assertTrue(engine.getBudget() > budget, "Przychód dzienny przewyższa koszt energii z 16 h");
    }
}

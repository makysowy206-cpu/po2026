package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;
import pl.chlodnia.service.EventHistoryService;

import static org.junit.jupiter.api.Assertions.*;

/** "Goły start": tylko Rdzeń i rampa, komory buduje gracz. */
public class BareStartTest {

    private WarehouseMap map;
    private SimulationEngine engine;

    @BeforeEach
    public void setUp() {
        map = WarehouseMap.bareStart();
        engine = new SimulationEngine(map, new EventHistoryService(), new SevenDaysScenarioMode(), 1L);
        engine.setRandomIncidentsEnabled(false);
        engine.configureStart(20000.0, 1);
    }

    @Test
    @DisplayName("Na starcie jest tylko rampa, 17 wolnych sektorów, 1 technik i zadany budżet")
    public void testStartingState() {
        assertEquals(1, map.getZones().size());
        assertNotNull(map.getZoneById(ZoneId.LOADING_DOCK));
        assertEquals(17, map.getSectors().stream().filter(RingSector::isEmpty).count());
        assertEquals(1, engine.getCrewManager().getTotalTechnicians());
        assertEquals(20000.0, engine.getBudget(), 1e-9);
    }

    @Test
    @DisplayName("Każdy typ komory tworzy swoją strefę z agregatem, czujnikiem, śluzą, oknem i towarem")
    public void testBuildEveryStorageType() {
        engine.adjustBudget(200000);
        int sector = 0;
        for (BuildingType type : BuildingType.values()) {
            if (type.getCreatedZoneId() == null) continue;
            RingSector s = map.getSectors().stream().filter(RingSector::isEmpty).skip(sector).findFirst().orElseThrow();
            Building b = engine.constructBuilding(s, type);
            assertNotNull(b, "Budowa " + type);
            StorageZone z = map.getZoneById(type.getCreatedZoneId());
            assertNotNull(z, "Strefa dla " + type);
            assertSame(z, s.getZone());
            assertEquals(s.getRingIndex(), z.getRingIndex());
            assertEquals(1, z.getCoolingUnits().size());
            assertEquals(1, z.getSensors().size());
            assertEquals(1, z.getDoors().size());
            assertEquals(1, z.getWindows().size());
            assertEquals(3, z.getProducts().size());
            assertEquals("Ta rozbudowa już istnieje.", engine.checkCanBuild(
                    map.getSectors().stream().filter(RingSector::isEmpty).findFirst().orElseThrow(), type));
        }
        assertEquals(8, map.getZones().size());
    }

    @Test
    @DisplayName("Nowa komora zwiększa dzienny przychód z kontraktów")
    public void testRevenueGrowsWithStorage() {
        double before = engine.computeDailyRevenue();
        assertTrue(before > 0, "Rampa daje mały przychód od pierwszego dnia");
        engine.constructBuilding(map.getSector(1, 0), BuildingType.STORAGE_FREEZER);
        assertTrue(engine.computeDailyRevenue() > before * 2);
    }

    @Test
    @DisplayName("Koszty doby (energia) są liczone i zerowane o północy")
    public void testDailyCosts() {
        engine.advanceSimulation(10.0);
        double costs = engine.getCostsToday();
        assertTrue(costs > 0, "Energia kosztuje");
        engine.setClockScale(24 * 3600.0);
        engine.advanceSimulation(1.0);
        assertTrue(engine.getLastDailyCosts() >= costs);
        assertTrue(engine.getLastDailyRevenue() > 0);
    }

    @Test
    @DisplayName("Symulacja na gołym starcie działa przez kilka dni bez błędów")
    public void testSimulationRunsOnBareMap() {
        engine.setRandomIncidentsEnabled(true);
        for (int i = 0; i < 5 * 360 * 5; i++) engine.advanceSimulation(0.2);
        assertTrue(engine.getCurrentDay() >= 2);
    }

    @Test
    @DisplayName("Gracz, który nic nie buduje, przegrywa przed końcem scenariusza (rosnące oczekiwania klientów)")
    public void testPassivePlayerLoses() {
        for (int i = 0; i < 8 * 360 * 5 && !engine.isGameFinished(); i++) engine.advanceSimulation(0.2);
        assertTrue(engine.isGameFinished());
        assertFalse(engine.isVictory());
        assertTrue(engine.getCurrentDay() <= 7);
    }
}

package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;
import pl.chlodnia.service.EventHistoryService;

import static org.junit.jupiter.api.Assertions.*;

public class DirectiveBookTest {

    private SimulationEngine engine;

    @BeforeEach
    public void setUp() {
        engine = new SimulationEngine(new WarehouseMap(), new EventHistoryService(), new SevenDaysScenarioMode(), 1L);
    }

    @Test
    @DisplayName("Podpisanie dyrektywy GDP: priorytet Rdzenia, zmiana Zaufania i Kryzysu, wpis w historii")
    public void testSignPharmaPriority() {
        double trust = engine.getStabilityModel().getTrustLevel();
        double crisis = engine.getStabilityModel().getCrisisLevel();

        assertTrue(engine.signDirective(Directives.PharmaPriority.ID));

        assertEquals(ZoneId.PHARMA_COLD, engine.getPriorityZone());
        assertEquals(trust + 6.0, engine.getStabilityModel().getTrustLevel(), 1e-9);
        assertEquals(crisis + 4.0, engine.getStabilityModel().getCrisisLevel(), 1e-9);
        assertTrue(engine.getDirectiveBook().findById(Directives.PharmaPriority.ID).isSigned());
        assertEquals(WarehouseEventType.DIRECTIVE_SIGNED,
                engine.getEventHistoryService().getAllEvents().get(0).getType());
    }

    @Test
    @DisplayName("Cooldown blokuje kolejną dyrektywę, a ta sama nie może być podpisana dwa razy")
    public void testCooldownAndSingleUse() {
        DirectiveBook book = engine.getDirectiveBook();
        assertTrue(engine.signDirective(Directives.OvertimeShifts.ID));
        assertFalse(engine.signDirective(Directives.EmergencyHiring.ID), "Trwa cooldown");

        book.update(DirectiveBook.COOLDOWN_SECONDS);
        assertTrue(book.canSign());
        assertFalse(engine.signDirective(Directives.OvertimeShifts.ID), "Już podpisana");
        assertTrue(engine.signDirective(Directives.EmergencyHiring.ID));
        assertFalse(engine.signDirective("NIE_ISTNIEJE"));
    }

    @Test
    @DisplayName("Efekty dyrektyw: nadgodziny, racjonowanie energii, zatrudnienie technika")
    public void testDirectiveEffects() {
        DirectiveBook book = engine.getDirectiveBook();
        int techs = engine.getCrewManager().getTotalTechnicians();
        double budget = engine.getBudget();

        engine.signDirective(Directives.OvertimeShifts.ID);
        assertEquals(Directives.OvertimeShifts.EFFICIENCY, engine.getCrewManager().getEfficiency());

        book.update(DirectiveBook.COOLDOWN_SECONDS);
        engine.signDirective(Directives.EnergyRationing.ID);
        assertEquals(Directives.EnergyRationing.POWER_CAP, engine.getMap().getFrostCore().getPowerCap());
        assertFalse(engine.getMap().getFrostCore().setPowerLevel(5));
        assertEquals(Directives.EnergyRationing.PRICE_MULTIPLIER, engine.getEnergyPriceMultiplier());

        book.update(DirectiveBook.COOLDOWN_SECONDS);
        engine.signDirective(Directives.EmergencyHiring.ID);
        assertEquals(techs + 1, engine.getCrewManager().getTotalTechnicians());
        assertEquals(budget - Directives.EmergencyHiring.COST_PLN, engine.getBudget(), 1e-9);
    }
}

package pl.chlodnia.simulation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TrustAndCrisisModelTest {

    @Test
    @DisplayName("Wartości są ograniczone do zakresu 0–100")
    public void testClamping() {
        TrustAndCrisisModel m = new TrustAndCrisisModel(90.0, 5.0);
        m.adjustTrust(50.0);
        m.adjustCrisis(-50.0);
        assertEquals(100.0, m.getTrustLevel());
        assertEquals(0.0, m.getCrisisLevel());
    }

    @Test
    @DisplayName("Utrata zaufania kończy grę")
    public void testGameOverOnTrustLoss() {
        TrustAndCrisisModel m = new TrustAndCrisisModel();
        assertFalse(m.isGameOver());
        m.adjustTrust(-200.0);
        assertTrue(m.isGameOver());
        assertNotNull(m.getGameOverReason());
    }

    @Test
    @DisplayName("Kryzys 100% kończy grę")
    public void testGameOverOnCrisis() {
        TrustAndCrisisModel m = new TrustAndCrisisModel(50.0, 90.0);
        assertTrue(m.isCrisisCritical());
        m.adjustCrisis(15.0);
        assertTrue(m.isGameOver());
    }

    @Test
    @DisplayName("Scenariusz awarii rdzenia z diagramu sekwencji (+15 kryzysu, -10 zaufania)")
    public void testCoreShutdownPenalty() {
        TrustAndCrisisModel m = new TrustAndCrisisModel(76.0, 28.0);
        m.adjustCrisis(15.0);
        m.adjustTrust(-10.0);
        assertEquals(66.0, m.getTrustLevel(), 1e-9);
        assertEquals(43.0, m.getCrisisLevel(), 1e-9);
        assertNull(m.getGameOverReason());
    }
}

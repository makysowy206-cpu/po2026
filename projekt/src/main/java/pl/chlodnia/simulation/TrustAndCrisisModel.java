package pl.chlodnia.simulation;

/**
 * Model stabilności społecznej FROSTNET: Zaufanie klientów i poziom Kryzysu.
 * Gra kończy się porażką, gdy Zaufanie spadnie do 0 albo Kryzys osiągnie 100.
 */
public class TrustAndCrisisModel {

    public static final double MIN = 0.0;
    public static final double MAX = 100.0;
    public static final double DEFAULT_TRUST = 75.0;
    public static final double DEFAULT_CRISIS = 10.0;
    public static final double CRITICAL_TRUST = 25.0;
    public static final double CRITICAL_CRISIS = 75.0;

    private double trustLevel;
    private double crisisLevel;

    public TrustAndCrisisModel() {
        this(DEFAULT_TRUST, DEFAULT_CRISIS);
    }

    public TrustAndCrisisModel(double initialTrust, double initialCrisis) {
        this.trustLevel = clamp(initialTrust);
        this.crisisLevel = clamp(initialCrisis);
    }

    public void adjustTrust(double delta) {
        trustLevel = clamp(trustLevel + delta);
    }

    public void adjustCrisis(double delta) {
        crisisLevel = clamp(crisisLevel + delta);
    }

    public boolean isGameOver() {
        return trustLevel <= MIN || crisisLevel >= MAX;
    }

    public boolean isTrustCritical() { return trustLevel <= CRITICAL_TRUST; }
    public boolean isCrisisCritical() { return crisisLevel >= CRITICAL_CRISIS; }

    /** Powód porażki do ekranu końcowego lub null, jeśli gra trwa. */
    public String getGameOverReason() {
        if (trustLevel <= MIN) return "Klienci stracili zaufanie do chłodni — kontrakty zerwane.";
        if (crisisLevel >= MAX) return "Kryzys wymknął się spod kontroli — sanepid zamyka obiekt.";
        return null;
    }

    private static double clamp(double v) {
        return Math.max(MIN, Math.min(MAX, v));
    }

    public double getTrustLevel() { return trustLevel; }
    public double getCrisisLevel() { return crisisLevel; }
}

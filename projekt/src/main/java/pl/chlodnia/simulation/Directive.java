package pl.chlodnia.simulation;

/**
 * Dyrektywa z Księgi Dyrektyw — jednorazowa decyzja gracza o trwałym efekcie,
 * która zmienia Zaufanie i Kryzys. Konkretne efekty definiują podklasy.
 */
public abstract class Directive {

    private final String id;
    private final String title;
    private final String description;
    private final double trustDelta;
    private final double crisisDelta;
    private boolean signed;

    protected Directive(String id, String title, String description, double trustDelta, double crisisDelta) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.trustDelta = trustDelta;
        this.crisisDelta = crisisDelta;
    }

    /** Trwały efekt dyrektywy na silnik symulacji. */
    public abstract void applyEffect(SimulationEngine engine);

    void markSigned() { this.signed = true; }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public double getTrustDelta() { return trustDelta; }
    public double getCrisisDelta() { return crisisDelta; }
    public boolean isSigned() { return signed; }
}

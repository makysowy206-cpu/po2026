package pl.chlodnia.simulation;

import java.util.ArrayList;
import java.util.List;

/**
 * Księga Dyrektyw. Po podpisaniu dyrektywy następuje okres odnowienia,
 * w którym nie można podpisać kolejnej.
 */
public class DirectiveBook {

    public static final double COOLDOWN_SECONDS = 1800.0;

    private final List<Directive> availableDirectives;
    private double cooldownSeconds;

    public DirectiveBook() {
        this(Directives.defaultSet());
    }

    public DirectiveBook(List<Directive> directives) {
        this.availableDirectives = new ArrayList<>(directives);
    }

    /**
     * Podpisuje dyrektywę i stosuje jej efekty.
     *
     * @return false, gdy trwa cooldown, dyrektywa nie istnieje lub była już podpisana
     */
    public synchronized boolean signDirective(String id, SimulationEngine engine) {
        Directive directive = findById(id);
        if (directive == null || directive.isSigned() || cooldownSeconds > 0) {
            return false;
        }
        directive.markSigned();
        directive.applyEffect(engine);
        engine.getStabilityModel().adjustTrust(directive.getTrustDelta());
        engine.getStabilityModel().adjustCrisis(directive.getCrisisDelta());
        cooldownSeconds = COOLDOWN_SECONDS;
        engine.onDirectiveSigned(directive);
        return true;
    }

    public synchronized void update(double deltaSeconds) {
        cooldownSeconds = Math.max(0.0, cooldownSeconds - deltaSeconds);
    }

    public synchronized Directive findById(String id) {
        for (Directive d : availableDirectives) {
            if (d.getId().equals(id)) return d;
        }
        return null;
    }

    public synchronized boolean canSign() { return cooldownSeconds <= 0; }
    public synchronized double getCooldownSeconds() { return cooldownSeconds; }
    public synchronized List<Directive> getAvailableDirectives() { return new ArrayList<>(availableDirectives); }
}

package pl.chlodnia.model;

/**
 * Okno techniczne / właz rewizyjny w ścianie komory.
 * Rozszczelnione okno wpuszcza ciepło z otoczenia (patrz {@code TemperatureModel}),
 * a gracz lub ekipa techniczna musi je ponownie uszczelnić (zadanie WINDOW_SEAL).
 */
public class TechnicalWindow extends MapObject {

    /** Po tylu sekundach rozszczelnienia silnik powinien zgłosić zdarzenie WINDOW_UNSEALED. */
    public static final double ALERT_THRESHOLD_SECONDS = 30.0;

    private boolean sealed;
    private double unsealedDurationSeconds;

    public TechnicalWindow(String id, String name, int x, int y, ZoneId zoneId) {
        super(id, name, x, y, 1, 1, zoneId, "▦");
        this.sealed = true;
        this.unsealedDurationSeconds = 0.0;
    }

    public void seal() {
        sealed = true;
        unsealedDurationSeconds = 0.0;
    }

    /** Rozszczelnienie okna (awaria uszczelki, zdarzenie losowe). */
    public void forceOpen() {
        sealed = false;
    }

    public void updateSimulation(double deltaSeconds) {
        if (!sealed) {
            unsealedDurationSeconds += deltaSeconds;
        }
    }

    public boolean isAlertThresholdExceeded() {
        return !sealed && unsealedDurationSeconds >= ALERT_THRESHOLD_SECONDS;
    }

    public boolean isSealed() { return sealed; }
    public double getUnsealedDurationSeconds() { return unsealedDurationSeconds; }

    @Override
    public String getStatusDescription() {
        return sealed ? "SZCZELNE ✓" : String.format("ROZSZCZELNIONE (%.0f s) ⚠", unsealedDurationSeconds);
    }

    @Override
    public String getDetails() {
        return String.format("Okno techniczne: %s\nStrefa: %s\nStan: %s\nWymiana ciepła: %s",
                getName(), getZoneId().getDisplayName(), getStatusDescription(),
                sealed ? "Brak (uszczelka sprawna)" : "Napływ ciepła z otoczenia");
    }
}

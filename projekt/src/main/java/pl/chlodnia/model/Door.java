package pl.chlodnia.model;

/**
 * Reprezentuje drzwi automatyczne / chłodnicze na mapie.
 * Zlicza czas otwarcia, co wpływa na napływ ciepła do strefy w silniku symulacji.
 */
public class Door extends MapObject {
    private boolean open;
    private final boolean horizontal;
    private final String connectedZoneName;
    private double openDurationSeconds; // Czas pozostawania w stanie otwartym

    public Door(String id, String name, int x, int y, boolean horizontal, ZoneId zoneId, String connectedZoneName) {
        super(id, name, x, y, horizontal ? 2 : 1, horizontal ? 1 : 2, zoneId, "🚪");
        this.horizontal = horizontal;
        this.open = false; // Domyślnie zamknięte
        this.connectedZoneName = connectedZoneName;
        this.openDurationSeconds = 0.0;
    }

    public void updateSimulation(double deltaSeconds) {
        if (open) {
            openDurationSeconds += deltaSeconds;
        } else {
            openDurationSeconds = 0.0;
        }
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
        if (!open) {
            openDurationSeconds = 0.0;
        }
    }

    public void toggleOpen() {
        setOpen(!this.open);
    }

    public boolean isHorizontal() {
        return horizontal;
    }

    public String getConnectedZoneName() {
        return connectedZoneName;
    }

    public double getOpenDurationSeconds() {
        return openDurationSeconds;
    }

    @Override
    public String getStatusDescription() {
        if (open) {
            return String.format("OTWARTE (od %.0f sek.) ⚠", openDurationSeconds);
        }
        return "ZAMKNIĘTE (Szczelna izolacja) ✓";
    }

    @Override
    public String getDetails() {
        return String.format("Drzwi: %s\nStan: %s\nPomiędzy: %s ↔ %s\nCzas otwarcia: %.0f s\nWymiana ciepła: %s",
                getName(),
                open ? "OTWARTE ⚠" : "ZAMKNIĘTE ✓",
                getZoneId().getDisplayName(),
                connectedZoneName,
                openDurationSeconds,
                open ? "Aktywny napływ ciepła z korytarza" : "Brak przenikania (izolacja PU)"
        );
    }
}

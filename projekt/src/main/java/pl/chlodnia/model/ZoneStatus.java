package pl.chlodnia.model;

/**
 * Status operacyjny strefy chłodniczej.
 */
public enum ZoneStatus {
    NORMAL("NORMA OPERACYJNA", "#2ed573"),
    WARNING("OSTRZEŻENIE TERMICZNE", "#ffb830"),
    CRITICAL("ALARM KRYTYCZNY", "#ff3860"),
    OFFLINE("AWARIA / BRAK DANYCH", "#747d8c");

    private final String label;
    private final String colorHex;

    ZoneStatus(String label, String colorHex) {
        this.label = label;
        this.colorHex = colorHex;
    }

    public String getLabel() { return label; }
    public String getColorHex() { return colorHex; }
}

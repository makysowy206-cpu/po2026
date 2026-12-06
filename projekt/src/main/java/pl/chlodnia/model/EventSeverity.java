package pl.chlodnia.model;

/**
 * Poziom ważności zdarzenia w systemie magazynowym.
 */
public enum EventSeverity {
    INFO("INFORMACJA", "#00f0ff", "ℹ"),
    WARNING("OSTRZEŻENIE", "#ffb830", "⚠"),
    CRITICAL("ZAGROŻENIE", "#ff3860", "🚨"),
    EMERGENCY("AWARIA KRYTYCZNA", "#ff0055", "⚡");

    private final String label;
    private final String colorHex;
    private final String icon;

    EventSeverity(String label, String colorHex, String icon) {
        this.label = label;
        this.colorHex = colorHex;
        this.icon = icon;
    }

    public String getLabel() { return label; }
    public String getColorHex() { return colorHex; }
    public String getIcon() { return icon; }
}

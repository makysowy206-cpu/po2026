package pl.chlodnia.model;

/**
 * Status techniczny urządzeń chłodniczych (agregaty, sensory, śluzy).
 */
public enum DeviceStatus {
    OPERATIONAL("Sprawny / W normie", "#2ed573"),
    MAINTENANCE_REQUIRED("Wymaga przeglądu / zużycie", "#ffb830"),
    DAMAGED("Awaria krytyczna", "#ff3860"),
    OFFLINE("Wyłączony / Brak zasilania", "#747d8c");

    private final String description;
    private final String colorHex;

    DeviceStatus(String description, String colorHex) {
        this.description = description;
        this.colorHex = colorHex;
    }

    public String getDescription() { return description; }
    public String getColorHex() { return colorHex; }
}

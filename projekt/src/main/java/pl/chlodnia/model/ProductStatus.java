package pl.chlodnia.model;

/**
 * Status jakości i bezpieczeństwa produktu.
 * Uwzględnia odrębne, rygorystyczne kryteria dla leków (GDP/Farmacja)
 * oraz dla żywności (HACCP).
 */
public enum ProductStatus {
    // Statusy dla żywności
    GOOD("Dobra jakość", "#2ed573", false),
    WARNING("Ostrzeżenie (utrata świeżości)", "#ffb830", false),
    CRITICAL("Stan krytyczny (zagrożony zepsuciem)", "#ff4757", false),
    SPOILED("Zepsuty (wymaga utylizacji)", "#747d8c", false),

    // Statusy specjalne dla farmacji / leków
    SAFE("Bezpieczny (łańcuch chłodniczy zachowany)", "#2ed573", true),
    REQUIRES_INSPECTION("Wymaga kontroli jakości (naruszenie normy)", "#ffb830", true),
    COMPROMISED("Naruszenie termiczne (ryzyko utraty właściwości)", "#ff4757", true),
    DISPOSE("Niezdatny do użycia (utylizacja farmaceutyczna)", "#2f3542", true);

    private final String description;
    private final String colorHex;
    private final boolean pharmaOnly;

    ProductStatus(String description, String colorHex, boolean pharmaOnly) {
        this.description = description;
        this.colorHex = colorHex;
        this.pharmaOnly = pharmaOnly;
    }

    public String getDescription() { return description; }
    public String getColorHex() { return colorHex; }
    public boolean isPharmaOnly() { return pharmaOnly; }
}

package pl.chlodnia.model;

/**
 * Kategorie produktów przechowywanych w chłodni.
 */
public enum ProductCategory {
    FOOD_FRESH("Żywność świeża / nabiał", false),
    FOOD_FROZEN("Mrożonki i mięso głęboko mrożone", false),
    PHARMA_VACCINE("Szczepionki i biopreparaty", true),
    PHARMA_INSULIN("Insulina i hormony", true),
    DRY_GOODS("Artykuły suche / opakowania", false);

    private final String displayName;
    private final boolean pharmaceutical;

    ProductCategory(String displayName, boolean pharmaceutical) {
        this.displayName = displayName;
        this.pharmaceutical = pharmaceutical;
    }

    public String getDisplayName() { return displayName; }
    public boolean isPharmaceutical() { return pharmaceutical; }
}

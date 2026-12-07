package pl.chlodnia.model;

/**
 * Typy budynków, które gracz może postawić w wolnym sektorze pierścienia.
 */
public enum BuildingType {
    COOLER_STATION("Stacja agregatów", 6000.0, "⚙",
            "Dodatkowy agregat 14 kW dla najbliższej strefy w tym samym pierścieniu."),
    WORKSHOP("Warsztat techników", 8000.0, "🛠",
            "+1 technik w załodze. Technicy wyruszają do usterek z najbliższego warsztatu."),
    STORAGE_EXPANSION_COLD("Nowa chłodnia (+4°C)", 15000.0, "🥩",
            "Nowa komora z towarem świeżym: większy dzienny przychód, więcej do pilnowania."),
    STORAGE_EXPANSION_FREEZER("Nowa mroźnia (−20°C)", 18000.0, "🧊",
            "Nowa komora z mrożonkami: większy dzienny przychód, więcej do pilnowania.");

    private final String label;
    private final double costPln;
    private final String icon;
    private final String description;

    BuildingType(String label, double costPln, String icon, String description) {
        this.label = label;
        this.costPln = costPln;
        this.icon = icon;
        this.description = description;
    }

    public String getLabel() { return label; }
    public double getCostPln() { return costPln; }
    public String getIcon() { return icon; }
    public String getDescription() { return description; }

    /** Strefa tworzona przez budynek rozbudowy (null dla pozostałych). */
    public ZoneId getCreatedZoneId() {
        switch (this) {
            case STORAGE_EXPANSION_COLD: return ZoneId.EXPANSION_COLD;
            case STORAGE_EXPANSION_FREEZER: return ZoneId.EXPANSION_FREEZER;
            default: return null;
        }
    }
}

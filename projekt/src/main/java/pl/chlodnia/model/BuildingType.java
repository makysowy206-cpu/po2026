package pl.chlodnia.model;

/**
 * Typy budynków, które gracz może postawić w wolnym sektorze pierścienia.
 */
public enum BuildingType {
    STORAGE_DRY("Magazyn suchy (+20°C)", 4000.0, "📦",
            "Tania komora na towar suchy. Mały przychód, prawie bez ryzyka."),
    STORAGE_FOOD_COLD("Chłodnia spożywcza (+4°C)", 8000.0, "🍏",
            "Nabiał i mięso. Wilgotno, więc parownik szybko szronieje."),
    STORAGE_FREEZER("Mroźnia (−22°C)", 12000.0, "❄",
            "Mrożonki. Dobry przychód, ale potrzebuje mocnego chłodzenia."),
    STORAGE_DEEP_FREEZE("Głębokie mrożenie (−30°C)", 15000.0, "💠",
            "Osocze i szczepy laboratoryjne. Najlepiej w wewnętrznym pierścieniu."),
    STORAGE_PHARMA("Chłodnia leków (+5°C, GDP)", 20000.0, "💊",
            "Najwyższe kontrakty, ale wąska norma 2–8°C i audyty GDP."),
    STORAGE_EXPANSION_COLD("Druga chłodnia (+4°C)", 9000.0, "🍖",
            "Dodatkowa komora z towarem świeżym."),
    STORAGE_EXPANSION_FREEZER("Druga mroźnia (−20°C)", 12000.0, "🍦",
            "Dodatkowa komora z mrożonkami."),
    COOLER_STATION("Stacja agregatów", 6000.0, "⚙",
            "Dodatkowy agregat 14 kW dla najbliższej strefy w tym samym pierścieniu."),
    WORKSHOP("Warsztat techników", 6000.0, "🛠",
            "+1 technik w załodze. Technicy wyruszają do usterek z najbliższego warsztatu.");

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
            case STORAGE_DRY: return ZoneId.DRY_STORAGE;
            case STORAGE_FOOD_COLD: return ZoneId.FOOD_COLD;
            case STORAGE_FREEZER: return ZoneId.FREEZER;
            case STORAGE_DEEP_FREEZE: return ZoneId.DEEP_FREEZE;
            case STORAGE_PHARMA: return ZoneId.PHARMA_COLD;
            case STORAGE_EXPANSION_COLD: return ZoneId.EXPANSION_COLD;
            case STORAGE_EXPANSION_FREEZER: return ZoneId.EXPANSION_FREEZER;
            default: return null;
        }
    }
}

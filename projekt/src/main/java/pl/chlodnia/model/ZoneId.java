package pl.chlodnia.model;

/**
 * Identyfikator strefy magazynowej wraz z jej domyślnymi parametrami i kolorami akcentującymi.
 */
public enum ZoneId {
    FREEZER("Mroźnia Standard", -22.0, -25.0, -18.0, "#0984e3", "#74b9ff", "❄"),
    DEEP_FREEZE("Głębokie Mrożenie", -30.0, -35.0, -26.0, "#00cec9", "#81ecec", "🧊"),
    FOOD_COLD("Chłodnia Spożywcza", 4.0, 1.0, 6.0, "#00b894", "#55efc4", "🥦"),
    PHARMA_COLD("Chłodnia Leków", 5.0, 2.0, 8.0, "#6c5ce7", "#a29bfe", "💊"),
    DRY_STORAGE("Magazyn Suchy", 20.0, 15.0, 25.0, "#e17055", "#fab1a0", "📦"),
    LOADING_DOCK("Rampa Załadunkowa", 10.0, 6.0, 14.0, "#fdcb6e", "#ffeaa7", "🚚"),
    EXPANSION_COLD("Chłodnia Rozbudowa", 4.0, 1.0, 7.0, "#00b894", "#a3f7bf", "🥩"),
    EXPANSION_FREEZER("Mroźnia Rozbudowa", -20.0, -24.0, -16.0, "#0984e3", "#a5d8ff", "🧊"),
    CORRIDOR("Korytarz / Śluza", 15.0, 10.0, 22.0, "#636e72", "#b2bec3", "🚪");

    private final String displayName;
    private final double defaultTargetTemp;
    private final double minSafeTemp;
    private final double maxSafeTemp;
    private final String primaryColorHex;
    private final String accentColorHex;
    private final String icon;

    ZoneId(String displayName, double defaultTargetTemp, double minSafeTemp, double maxSafeTemp,
           String primaryColorHex, String accentColorHex, String icon) {
        this.displayName = displayName;
        this.defaultTargetTemp = defaultTargetTemp;
        this.minSafeTemp = minSafeTemp;
        this.maxSafeTemp = maxSafeTemp;
        this.primaryColorHex = primaryColorHex;
        this.accentColorHex = accentColorHex;
        this.icon = icon;
    }

    public String getDisplayName() { return displayName; }
    public double getDefaultTargetTemp() { return defaultTargetTemp; }
    public double getMinSafeTemp() { return minSafeTemp; }
    public double getMaxSafeTemp() { return maxSafeTemp; }
    public String getPrimaryColorHex() { return primaryColorHex; }
    public String getAccentColorHex() { return accentColorHex; }
    public String getIcon() { return icon; }
}

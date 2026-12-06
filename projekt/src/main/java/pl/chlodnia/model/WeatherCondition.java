package pl.chlodnia.model;

/**
 * Warunki pogodowe dnia symulacji (prognoza FROSTNET).
 * Każdy warunek ma domyślną temperaturę szczytową (ok. 15:00) i nocną (ok. 03:00)
 * oraz informację, czy obciąża sieć energetyczną.
 */
public enum WeatherCondition {
    MILD("Umiarkowanie", 22.0, 14.0, false, "⛅"),
    NIGHT_CHILL("Chłodna noc", 18.0, 6.0, false, "🌙"),
    HEAT_WAVE("Fala upałów", 34.0, 22.0, false, "☀"),
    EXTREME_HEAT_WAVE("Ekstremalny upał", 41.0, 27.0, false, "🔥"),
    GRID_BROWNOUT("Spadki napięcia w sieci", 30.0, 20.0, true, "⚡");

    private final String label;
    private final double defaultPeakTemp;
    private final double defaultNightTemp;
    private final boolean gridStress;
    private final String icon;

    WeatherCondition(String label, double defaultPeakTemp, double defaultNightTemp, boolean gridStress, String icon) {
        this.label = label;
        this.defaultPeakTemp = defaultPeakTemp;
        this.defaultNightTemp = defaultNightTemp;
        this.gridStress = gridStress;
        this.icon = icon;
    }

    public String getLabel() { return label; }
    public double getDefaultPeakTemp() { return defaultPeakTemp; }
    public double getDefaultNightTemp() { return defaultNightTemp; }
    /** Czy warunek obciąża sieć (np. ograniczenie mocy Rdzenia, droższa energia). */
    public boolean isGridStress() { return gridStress; }
    public String getIcon() { return icon; }
}

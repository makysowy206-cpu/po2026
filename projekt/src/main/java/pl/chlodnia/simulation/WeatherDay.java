package pl.chlodnia.simulation;

import pl.chlodnia.model.WeatherCondition;

/**
 * Prognoza pogody dla jednego dnia symulacji (niemutowalna).
 */
public final class WeatherDay {
    private final int day;
    private final WeatherCondition condition;
    private final double peakAmbientTemp;
    private final double nightAmbientTemp;

    public WeatherDay(int day, WeatherCondition condition, double peakAmbientTemp, double nightAmbientTemp) {
        if (day < 1) {
            throw new IllegalArgumentException("Numer dnia zaczyna się od 1");
        }
        if (nightAmbientTemp > peakAmbientTemp) {
            throw new IllegalArgumentException("Temperatura nocna nie może być wyższa od szczytowej");
        }
        this.day = day;
        this.condition = condition;
        this.peakAmbientTemp = peakAmbientTemp;
        this.nightAmbientTemp = nightAmbientTemp;
    }

    /** Dzień z domyślnymi temperaturami dla danego warunku pogodowego. */
    public WeatherDay(int day, WeatherCondition condition) {
        this(day, condition, condition.getDefaultPeakTemp(), condition.getDefaultNightTemp());
    }

    public int getDay() { return day; }
    public WeatherCondition getCondition() { return condition; }
    public double getPeakAmbientTemp() { return peakAmbientTemp; }
    public double getNightAmbientTemp() { return nightAmbientTemp; }

    @Override
    public String toString() {
        return String.format("Dzień %d: %s %s (%.0f°C / %.0f°C)", day, condition.getIcon(),
                condition.getLabel(), peakAmbientTemp, nightAmbientTemp);
    }
}

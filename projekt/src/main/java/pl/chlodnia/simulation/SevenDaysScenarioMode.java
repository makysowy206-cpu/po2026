package pl.chlodnia.simulation;

import pl.chlodnia.model.WeatherCondition;

import java.util.List;

/**
 * Scenariusz "7 Dni": narastająca fala upałów. Zwycięstwo = przetrwanie 7 pełnych dni
 * (początek dnia 8) bez utraty Zaufania i bez Kryzysu 100%.
 */
public class SevenDaysScenarioMode implements GameModeStrategy {

    public static final int TARGET_DAYS = 7;

    @Override
    public List<WeatherDay> generateWeatherSchedule() {
        return List.of(
                new WeatherDay(1, WeatherCondition.MILD),
                new WeatherDay(2, WeatherCondition.HEAT_WAVE, 31.0, 19.0),
                new WeatherDay(3, WeatherCondition.HEAT_WAVE, 36.0, 24.0),
                new WeatherDay(4, WeatherCondition.GRID_BROWNOUT),
                new WeatherDay(5, WeatherCondition.EXTREME_HEAT_WAVE),
                new WeatherDay(6, WeatherCondition.EXTREME_HEAT_WAVE, 43.0, 29.0),
                new WeatherDay(7, WeatherCondition.NIGHT_CHILL)
        );
    }

    @Override
    public boolean isVictoryReached(int day, double trust, double crisis) {
        return day > TARGET_DAYS && trust > TrustAndCrisisModel.MIN && crisis < TrustAndCrisisModel.MAX;
    }

    @Override
    public String getModeName() { return "Scenariusz: 7 Dni Upału"; }

    @Override
    public String getDescription() {
        return "Przetrwaj tydzień narastającej fali upałów i spadków napięcia.";
    }
}

package pl.chlodnia.simulation;

import pl.chlodnia.model.WeatherCondition;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Tryb "Endless": losowa pogoda o rosnącej trudności, bez warunku zwycięstwa —
 * gra trwa do porażki, a wynikiem jest liczba przetrwanych dni.
 */
public class EndlessMode implements GameModeStrategy {

    public static final int GENERATED_DAYS = 365;

    private final long seed;

    public EndlessMode() {
        this(System.nanoTime());
    }

    public EndlessMode(long seed) {
        this.seed = seed;
    }

    @Override
    public List<WeatherDay> generateWeatherSchedule() {
        Random rng = new Random(seed);
        List<WeatherDay> days = new ArrayList<>();
        for (int d = 1; d <= GENERATED_DAYS; d++) {
            double difficulty = Math.min(1.0, d / 30.0); // pełna trudność po 30 dniach
            double roll = rng.nextDouble();
            WeatherCondition c;
            if (roll < 0.10 + 0.20 * difficulty) {
                c = WeatherCondition.EXTREME_HEAT_WAVE;
            } else if (roll < 0.35 + 0.25 * difficulty) {
                c = WeatherCondition.HEAT_WAVE;
            } else if (roll < 0.45 + 0.25 * difficulty) {
                c = WeatherCondition.GRID_BROWNOUT;
            } else if (roll < 0.70 + 0.15 * difficulty) {
                c = WeatherCondition.MILD;
            } else {
                c = WeatherCondition.NIGHT_CHILL;
            }
            double jitter = (rng.nextDouble() - 0.5) * 4.0; // ±2°C
            days.add(new WeatherDay(d, c, c.getDefaultPeakTemp() + jitter, c.getDefaultNightTemp() + jitter));
        }
        return days;
    }

    @Override
    public boolean isVictoryReached(int day, double trust, double crisis) {
        return false;
    }

    @Override
    public String getModeName() { return "Tryb Endless"; }

    @Override
    public int getRequiredStorageZones(int day) {
        return Math.min(8, 1 + day / 2);
    }

    @Override
    public String getDescription() {
        return "Przetrwaj jak najdłużej — pogoda z każdym dniem jest bardziej bezlitosna.";
    }

    public long getSeed() { return seed; }
}

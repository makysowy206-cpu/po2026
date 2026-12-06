package pl.chlodnia.simulation;

import java.util.List;

/**
 * Strategia trybu gry (wzorzec Strategia): harmonogram pogody i warunek zwycięstwa.
 */
public interface GameModeStrategy {

    /** Domyślne tempo zegara gry: 1 s symulacji = 72 s zegara (doba = 20 min przy prędkości 1x). */
    double DEFAULT_CLOCK_SCALE = 72.0;

    List<WeatherDay> generateWeatherSchedule();

    boolean isVictoryReached(int day, double trust, double crisis);

    String getModeName();

    default String getDescription() { return ""; }

    default double getClockScale() { return DEFAULT_CLOCK_SCALE; }
}

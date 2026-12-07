package pl.chlodnia.simulation;

import java.util.List;

/**
 * Strategia trybu gry (wzorzec Strategia): harmonogram pogody i warunek zwycięstwa.
 */
public interface GameModeStrategy {

    /** Domyślne tempo zegara gry: 1 s symulacji = 240 s zegara (doba = 6 min przy prędkości 1x, 36 s przy 10x). */
    double DEFAULT_CLOCK_SCALE = 240.0;

    List<WeatherDay> generateWeatherSchedule();

    boolean isVictoryReached(int day, double trust, double crisis);

    String getModeName();

    default String getDescription() { return ""; }

    default double getClockScale() { return DEFAULT_CLOCK_SCALE; }

    /**
     * Ile komór magazynowych (łącznie z rampą) oczekuje sieć klientów danego dnia.
     * Każdej brakującej komory gracz traci Zaufanie, a Kryzys rośnie.
     */
    default int getRequiredStorageZones(int day) {
        return Math.min(6, 1 + day / 2);
    }
}

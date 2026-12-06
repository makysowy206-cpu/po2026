package pl.chlodnia.simulation;

import pl.chlodnia.model.WeatherCondition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Prognoza pogody na cały scenariusz. Temperatura otoczenia zmienia się w cyklu dobowym
 * (kosinusoida): minimum o {@value #COLDEST_HOUR}:00, maksimum o {@value #HOTTEST_HOUR}:00.
 * Dni spoza harmonogramu przyjmują pogodę ostatniego zaplanowanego dnia.
 */
public class WeatherForecast {

    public static final int HOTTEST_HOUR = 15;
    public static final int COLDEST_HOUR = 3;
    private static final double SECONDS_PER_DAY = 24 * 3600.0;

    private final List<WeatherDay> schedule;
    private double currentAmbientTemp;

    public WeatherForecast(List<WeatherDay> schedule) {
        if (schedule == null || schedule.isEmpty()) {
            throw new IllegalArgumentException("Harmonogram pogody nie może być pusty");
        }
        List<WeatherDay> sorted = new ArrayList<>(schedule);
        sorted.sort((a, b) -> Integer.compare(a.getDay(), b.getDay()));
        this.schedule = Collections.unmodifiableList(sorted);
        this.currentAmbientTemp = getAmbientTempAt(sorted.get(0).getDay(), 8 * 3600.0);
    }

    /** Prognoza ze stałym, łagodnym dniem — przydatna w trybie bez scenariusza i w testach. */
    public static WeatherForecast constant(double ambientTemp) {
        return new WeatherForecast(List.of(new WeatherDay(1, WeatherCondition.MILD, ambientTemp, ambientTemp)));
    }

    /** Prognoza dla danego dnia (dla dni poza harmonogramem — skrajny zaplanowany dzień). */
    public WeatherDay getDay(int day) {
        WeatherDay result = schedule.get(0);
        for (WeatherDay d : schedule) {
            if (d.getDay() <= day) {
                result = d;
            } else {
                break;
            }
        }
        return result;
    }

    /**
     * Temperatura otoczenia w danym momencie doby.
     *
     * @param day        numer dnia (od 1)
     * @param daySeconds sekunda doby (0–86400)
     */
    public double getAmbientTempAt(int day, double daySeconds) {
        WeatherDay w = getDay(day);
        double hottest = HOTTEST_HOUR * 3600.0;
        double phase = 2 * Math.PI * (daySeconds - hottest) / SECONDS_PER_DAY;
        double blend = (1 + Math.cos(phase)) / 2.0; // 1 o 15:00, 0 o 03:00
        return w.getNightAmbientTemp() + (w.getPeakAmbientTemp() - w.getNightAmbientTemp()) * blend;
    }

    /** Aktualizuje bieżącą temperaturę otoczenia (wywoływane co takt przez silnik). */
    public double advanceTo(int day, double daySeconds) {
        currentAmbientTemp = getAmbientTempAt(day, daySeconds);
        return currentAmbientTemp;
    }

    /** Lista prognoz na kolejne dni (np. 5-dniowy pasek prognozy w HUD). */
    public List<WeatherDay> getUpcomingDays(int fromDay, int count) {
        List<WeatherDay> result = new ArrayList<>();
        for (int d = fromDay; d < fromDay + count; d++) {
            WeatherDay w = getDay(d);
            result.add(w.getDay() == d ? w : new WeatherDay(d, w.getCondition(), w.getPeakAmbientTemp(), w.getNightAmbientTemp()));
        }
        return result;
    }

    public double getCurrentAmbientTemp() { return currentAmbientTemp; }
    public List<WeatherDay> getSchedule() { return schedule; }
}

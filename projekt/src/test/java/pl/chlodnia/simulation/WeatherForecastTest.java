package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.WeatherCondition;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class WeatherForecastTest {

    private WeatherForecast forecast;

    @BeforeEach
    public void setUp() {
        forecast = new WeatherForecast(List.of(
                new WeatherDay(1, WeatherCondition.MILD, 22.0, 12.0),
                new WeatherDay(2, WeatherCondition.HEAT_WAVE, 36.0, 24.0),
                new WeatherDay(3, WeatherCondition.EXTREME_HEAT_WAVE)
        ));
    }

    @Test
    @DisplayName("Szczyt temperatury o 15:00, minimum o 03:00")
    public void testDailyCycle() {
        assertEquals(36.0, forecast.getAmbientTempAt(2, 15 * 3600.0), 1e-9);
        assertEquals(24.0, forecast.getAmbientTempAt(2, 3 * 3600.0), 1e-9);
        double morning = forecast.getAmbientTempAt(2, 9 * 3600.0);
        assertTrue(morning > 24.0 && morning < 36.0);
    }

    @Test
    @DisplayName("Dni poza harmonogramem przyjmują pogodę ostatniego dnia")
    public void testDaysBeyondSchedule() {
        assertEquals(WeatherCondition.EXTREME_HEAT_WAVE, forecast.getDay(10).getCondition());
        assertEquals(WeatherCondition.EXTREME_HEAT_WAVE.getDefaultPeakTemp(),
                forecast.getAmbientTempAt(10, 15 * 3600.0), 1e-9);
    }

    @Test
    @DisplayName("Prognoza 5-dniowa ma kolejne numery dni")
    public void testUpcomingDays() {
        List<WeatherDay> days = forecast.getUpcomingDays(2, 5);
        assertEquals(5, days.size());
        for (int i = 0; i < 5; i++) {
            assertEquals(2 + i, days.get(i).getDay());
        }
        assertEquals(WeatherCondition.HEAT_WAVE, days.get(0).getCondition());
    }

    @Test
    @DisplayName("advanceTo aktualizuje bieżącą temperaturę otoczenia")
    public void testAdvanceTo() {
        double t = forecast.advanceTo(1, 15 * 3600.0);
        assertEquals(22.0, t, 1e-9);
        assertEquals(22.0, forecast.getCurrentAmbientTemp(), 1e-9);
    }

    @Test
    @DisplayName("Niepoprawne dane prognozy są odrzucane")
    public void testValidation() {
        assertThrows(IllegalArgumentException.class, () -> new WeatherForecast(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new WeatherDay(1, WeatherCondition.MILD, 10.0, 20.0));
        assertThrows(IllegalArgumentException.class, () -> new WeatherDay(0, WeatherCondition.MILD));
    }
}

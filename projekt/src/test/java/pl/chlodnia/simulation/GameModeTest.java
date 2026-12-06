package pl.chlodnia.simulation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.WeatherCondition;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class GameModeTest {

    @Test
    @DisplayName("Scenariusz 7 Dni: 7 dni pogody, zwycięstwo dopiero po 7. dniu")
    public void testSevenDaysMode() {
        GameModeStrategy mode = new SevenDaysScenarioMode();
        List<WeatherDay> days = mode.generateWeatherSchedule();
        assertEquals(7, days.size());
        assertTrue(days.stream().anyMatch(d -> d.getCondition() == WeatherCondition.EXTREME_HEAT_WAVE));

        assertFalse(mode.isVictoryReached(7, 50.0, 50.0));
        assertTrue(mode.isVictoryReached(8, 50.0, 50.0));
        assertFalse(mode.isVictoryReached(8, 0.0, 50.0), "Bez zaufania nie ma zwycięstwa");
    }

    @Test
    @DisplayName("Endless: deterministyczny dla tego samego ziarna, bez zwycięstwa")
    public void testEndlessMode() {
        List<WeatherDay> a = new EndlessMode(7L).generateWeatherSchedule();
        List<WeatherDay> b = new EndlessMode(7L).generateWeatherSchedule();
        assertEquals(EndlessMode.GENERATED_DAYS, a.size());
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i).getCondition(), b.get(i).getCondition());
            assertEquals(a.get(i).getPeakAmbientTemp(), b.get(i).getPeakAmbientTemp());
        }
        assertFalse(new EndlessMode(7L).isVictoryReached(1000, 100.0, 0.0));
    }

    @Test
    @DisplayName("Endless: upały są częstsze w późnych dniach niż na początku")
    public void testEndlessDifficultyRamp() {
        List<WeatherDay> days = new EndlessMode(123L).generateWeatherSchedule();
        long earlyHeat = days.subList(0, 30).stream().filter(d -> d.getCondition() == WeatherCondition.EXTREME_HEAT_WAVE).count();
        long lateHeat = days.subList(200, 230).stream().filter(d -> d.getCondition() == WeatherCondition.EXTREME_HEAT_WAVE).count();
        assertTrue(lateHeat >= earlyHeat);
    }
}

package pl.chlodnia.simulation;

import pl.chlodnia.model.CoolingUnit;
import pl.chlodnia.model.StorageZone;

/**
 * Fizyczny model wymiany ciepła w chłodni magazynowej.
 * Uwzględnia przenikanie ciepła przez przegrody budowlane,
 * konwekcję przez otwarte śluzy oraz pracę termostatów i agregatów chłodniczych.
 */
public class TemperatureModel {

    public static final double AMBIENT_TEMP = 21.0; // Temperatura otoczenia / hali zewnętrznej (°C)
    public static final double MIN_PHYSICAL_TEMP = -50.0;
    public static final double MAX_PHYSICAL_TEMP = 45.0;

    private static final double WALL_HEAT_COEFF = 0.0035; // Współczynnik przenikania ścian izolowanych PIR
    private static final double DOOR_HEAT_COEFF = 0.045;  // Intensywna wymiana ciepła przez otwarte wrota
    private static final double THERMAL_INERTIA = 450.0;   // Inercja cieplna komory (pojemność cieplna kubatury i towaru)

    private static final double WINDOW_HEAT_COEFF = 0.02;  // Nieszczelne okno techniczne
    private static final double COOLING_TEMP_FACTOR = 0.038; // Przeliczenie kW chłodzenia na spadek temperatury
    private static final double THROTTLE_BAND = 1.5;         // Pasmo modulacji inwertera (°C)

    /**
     * Wersja zgodna wstecz: stała temperatura otoczenia {@link #AMBIENT_TEMP}, bez wsparcia Rdzenia.
     */
    public double calculateNextTemperature(StorageZone zone, double deltaSeconds) {
        return calculateNextTemperature(zone, deltaSeconds, AMBIENT_TEMP, 0.0);
    }

    /**
     * Oblicza nową temperaturę strefy chłodniczej po upływie zadanego czasu symulacji (FROSTNET).
     *
     * @param zone         strefa poddawana obliczeniom
     * @param deltaSeconds krok czasowy symulacji w sekundach
     * @param ambientTemp  bieżąca temperatura otoczenia z prognozy pogody (°C)
     * @param coreBonusKw  moc chłodzenia przydzielona tej strefie przez Rdzeń FrostNet (kW)
     * @return nowa obliczona temperatura (°C)
     */
    public double calculateNextTemperature(StorageZone zone, double deltaSeconds, double ambientTemp, double coreBonusKw) {
        double currentTemp = zone.getCurrentTemp();
        double gradient = ambientTemp - currentTemp;

        // 1. Przenikanie przez ściany — skalowane izolacją pierścienia
        double wallHeatFlux = WALL_HEAT_COEFF * getWallLeakMultiplier(zone) * gradient;

        // 2. Napływ ciepłego powietrza przez otwarte drzwi / śluzy
        double doorHeatFlux = DOOR_HEAT_COEFF * zone.getOpenDoorsCount() * gradient;

        // 3. Nieszczelne okna techniczne
        double windowHeatFlux = WINDOW_HEAT_COEFF * zone.getUnsealedWindowsCount() * gradient;

        // 4. Chłodzenie: agregaty strefy (z własnymi termostatami) + wsparcie Rdzenia
        double coolingPowerKw = 0.0;
        for (CoolingUnit unit : zone.getCoolingUnits()) {
            if (unit.isRunning()) {
                coolingPowerKw += unit.getEffectiveCoolingPower() * throttle(currentTemp, unit.getTargetTemp());
            }
        }
        coolingPowerKw += Math.max(0.0, coreBonusKw) * throttle(currentTemp, zone.getTargetTemp());
        double coolingExtraction = coolingPowerKw * COOLING_TEMP_FACTOR;

        // Bilans cieplny: dQ/dt = (ściany + drzwi + okna) - chłodzenie
        double netThermalRate = (wallHeatFlux + doorHeatFlux + windowHeatFlux - coolingExtraction) / (THERMAL_INERTIA / 100.0);
        double newTemp = currentTemp + (netThermalRate * deltaSeconds);

        // Bezpieczne ograniczenie fizyczne (brak nielogicznych skoków)
        newTemp = Math.max(MIN_PHYSICAL_TEMP, Math.min(MAX_PHYSICAL_TEMP, newTemp));

        // Aktualizacja wilgotności (otwarte drzwi podnoszą wilgotność z otoczenia, mróz osusza)
        updateHumidity(zone, deltaSeconds);

        return newTemp;
    }

    /**
     * Mnożnik przenikania przez ściany względem izolacji referencyjnej
     * ({@link StorageZone#DEFAULT_INSULATION_FACTOR} → 1.0). Pierścień I (0.92) ≈ 0.32, pierścień III (0.55) ≈ 1.8.
     */
    public static double getWallLeakMultiplier(StorageZone zone) {
        return (1.0 - zone.getInsulationFactor()) / (1.0 - StorageZone.DEFAULT_INSULATION_FACTOR);
    }

    /** Termostat: chłodzi tylko powyżej nastawy, z płynną modulacją mocy w paśmie {@value #THROTTLE_BAND} °C. */
    private static double throttle(double currentTemp, double targetTemp) {
        if (currentTemp <= targetTemp) {
            return 0.0;
        }
        return Math.min(1.0, (currentTemp - targetTemp) / THROTTLE_BAND);
    }

    private void updateHumidity(StorageZone zone, double deltaSeconds) {
        double currentHum = zone.getHumidity();
        if (zone.getOpenDoorsCount() > 0) {
            currentHum += 0.08 * deltaSeconds * zone.getOpenDoorsCount();
        } else {
            double targetHum = (zone.getTargetTemp() < 0) ? 60.0 : 80.0;
            currentHum += (targetHum - currentHum) * 0.005 * deltaSeconds;
        }
        zone.setHumidity(currentHum);
    }
}

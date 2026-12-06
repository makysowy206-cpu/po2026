package pl.chlodnia.simulation;

import pl.chlodnia.model.StorageZone;
import pl.chlodnia.model.TaskType;
import pl.chlodnia.model.TemperatureSensor;

/** Kalibracja czujnika, którego odczyt odpłynął od rzeczywistej temperatury. */
public class SensorCalibrationTask extends MaintenanceTask {
    /** Dryf (°C), od którego czujnik wymaga kalibracji. */
    public static final double DRIFT_TOLERANCE = 1.5;

    private final TemperatureSensor sensor;
    private final StorageZone zone;

    public SensorCalibrationTask(String id, TemperatureSensor sensor, StorageZone zone) {
        super(id, TaskType.SENSOR_CALIBRATION, zone.getId(), sensor.getId());
        this.sensor = sensor;
        this.zone = zone;
    }

    @Override
    protected void applyFix() { sensor.recalibrate(zone.getCurrentTemp()); }

    @Override
    public boolean isProblemPresent() { return sensor.isDrifted(DRIFT_TOLERANCE); }

    @Override
    public String getDescription() {
        return String.format("Ustaw wzorzec i skalibruj '%s' (błąd %+.1f°C).", sensor.getName(), sensor.getCalibrationError());
    }
}

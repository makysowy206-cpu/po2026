package pl.chlodnia.model;

/**
 * Przemysłowy czujnik temperatury IoT.
 * Mierzy temperaturę rzeczywistą strefy i transmituje odczyt do systemu nadrzędnego.
 */
public class TemperatureSensor extends MapObject {
    private double currentReading;
    private double batteryLevel; // 0 - 100%
    private DeviceStatus deviceStatus;
    private double calibrationError;

    public TemperatureSensor(String id, String name, int x, int y, ZoneId zoneId, double initialReading) {
        super(id, name, x, y, 1, 1, zoneId, "📡");
        this.currentReading = initialReading;
        this.batteryLevel = 100.0;
        this.deviceStatus = DeviceStatus.OPERATIONAL;
        this.calibrationError = 0.0;
    }

    /**
     * Aktualizuje pomiar temperatury na podstawie rzeczywistej temperatury strefy.
     */
    public void updateReading(double actualZoneTemp, double deltaSeconds) {
        // Naturalne powolne zużycie baterii
        batteryLevel = Math.max(0.0, batteryLevel - 0.001 * deltaSeconds);

        if (batteryLevel <= 0.0) {
            deviceStatus = DeviceStatus.OFFLINE;
            currentReading = Double.NaN;
            return;
        }

        if (deviceStatus == DeviceStatus.DAMAGED || deviceStatus == DeviceStatus.OFFLINE) {
            currentReading = Double.NaN;
            return;
        }

        this.currentReading = actualZoneTemp + calibrationError;
    }

    public void recalibrate(double actualTemp) {
        this.calibrationError = 0.0;
        this.batteryLevel = 100.0;
        this.deviceStatus = DeviceStatus.OPERATIONAL;
        this.currentReading = actualTemp;
    }

    public boolean isOperational() {
        return (deviceStatus == DeviceStatus.OPERATIONAL || deviceStatus == DeviceStatus.MAINTENANCE_REQUIRED)
                && batteryLevel > 0.0
                && !Double.isNaN(currentReading);
    }

    public void setOperational(boolean operational) {
        if (operational) {
            this.deviceStatus = DeviceStatus.OPERATIONAL;
            this.batteryLevel = 100.0;
        } else {
            this.deviceStatus = DeviceStatus.DAMAGED;
            this.currentReading = Double.NaN;
        }
    }

    /** Dryf kalibracji (zdarzenie losowe) — odczyt zaczyna odbiegać od rzeczywistości. */
    public void applyDrift(double offset) {
        this.calibrationError += offset;
    }

    public boolean isDrifted(double tolerance) {
        return Math.abs(calibrationError) >= tolerance;
    }

    public double getCalibrationError() { return calibrationError; }
    public double getCurrentReading() { return currentReading; }
    public double getBatteryLevel() { return batteryLevel; }
    public void setBatteryLevel(double batteryLevel) {
        this.batteryLevel = batteryLevel;
        if (batteryLevel <= 0.0) {
            this.deviceStatus = DeviceStatus.OFFLINE;
            this.currentReading = Double.NaN;
        }
    }
    public DeviceStatus getDeviceStatus() { return deviceStatus; }
    public void setDeviceStatus(DeviceStatus deviceStatus) {
        this.deviceStatus = deviceStatus;
        if (deviceStatus == DeviceStatus.DAMAGED || deviceStatus == DeviceStatus.OFFLINE) {
            this.currentReading = Double.NaN;
        }
    }

    @Override
    public String getStatusDescription() {
        if (Double.isNaN(currentReading) || deviceStatus == DeviceStatus.OFFLINE) {
            return "BRAK SYGNAŁU (OFFLINE)";
        }
        return deviceStatus.getDescription();
    }

    @Override
    public String getDetails() {
        String readingStr = Double.isNaN(currentReading) ? "BŁĄD DANYCH / OFFLINE" : String.format("%.1f°C", currentReading);
        return String.format("Czujnik IoT: %s\nOdczyt telemetryczny: %s\nStatus łącza: %s\nBateria zasilania: %.0f%%\nStrefa: %s",
                getName(),
                readingStr,
                getStatusDescription(),
                batteryLevel,
                getZoneId().getDisplayName()
        );
    }
}

package pl.chlodnia.model;

/**
 * Agregat chłodniczy (Cooling Unit) zainstalowany w strefie chłodniczej.
 * Odpowiada za aktywne obniżanie temperatury zgodnie z nastawą termostatu.
 */
public class CoolingUnit extends MapObject {
    /** Przyrost szronu [%/s] przy wilgotności 100% (skaluje się liniowo z wilgotnością). */
    public static final double FROST_RATE_AT_FULL_HUMIDITY = 0.08;
    /** Od tego poziomu szronu agregat wymaga odszraniania (MAINTENANCE_REQUIRED). */
    public static final double FROSTED_THRESHOLD = 70.0;
    /** Maksymalna utrata wydajności przy 100% oszronienia parownika. */
    public static final double MAX_FROST_EFFICIENCY_LOSS = 0.6;

    private double frostLevel; // 0.0 - 100.0%
    private boolean running;
    private double health; // 0.0 - 100.0%
    private double targetTemp;
    private final double nominalPowerKw;
    private double fanAngle;
    private DeviceStatus deviceStatus;

    public CoolingUnit(String id, String name, int x, int y, ZoneId zoneId, double targetTemp, double nominalPowerKw) {
        super(id, name, x, y, 2, 2, zoneId, "❄");
        this.running = true;
        this.health = 100.0;
        this.targetTemp = targetTemp;
        this.nominalPowerKw = nominalPowerKw;
        this.fanAngle = 0.0;
        this.deviceStatus = DeviceStatus.OPERATIONAL;
    }

    /**
     * Zwraca efektywną moc chłodniczą uwzględniającą stan włączenia, sprawność urządzenia i awarie.
     */
    public double getEffectiveCoolingPower() {
        if (!running || deviceStatus == DeviceStatus.OFFLINE || deviceStatus == DeviceStatus.DAMAGED) {
            return 0.0;
        }
        return nominalPowerKw * (health / 100.0) * getFrostEfficiency();
    }

    /** Współczynnik 1.0 (czysty parownik) … 0.4 (całkowicie oszroniony). */
    public double getFrostEfficiency() {
        return 1.0 - MAX_FROST_EFFICIENCY_LOSS * (frostLevel / 100.0);
    }

    public void updateSimulation(double deltaSeconds) {
        if (running && deviceStatus != DeviceStatus.DAMAGED) {
            // Stopniowe naturalne zużycie urządzenia podczas pracy (bardzo powolne)
            health = Math.max(0.0, health - 0.002 * deltaSeconds);
            deviceStatus = computeStatus();
        }
    }

    /**
     * Narastanie szronu na parowniku pracującego agregatu.
     * Im wyższa wilgotność komory, tym szybciej parownik zarasta lodem.
     *
     * @param humidity     względna wilgotność komory w %
     * @param deltaSeconds krok czasowy
     */
    public void accumulateFrost(double humidity, double deltaSeconds) {
        if (!running || deviceStatus == DeviceStatus.DAMAGED || deviceStatus == DeviceStatus.OFFLINE || deltaSeconds <= 0) {
            return;
        }
        double h = Math.max(0.0, Math.min(100.0, humidity));
        frostLevel = Math.min(100.0, frostLevel + FROST_RATE_AT_FULL_HUMIDITY * (h / 100.0) * deltaSeconds);
        deviceStatus = computeStatus();
    }

    /** Odszranianie parownika (zadanie DEFROST_EVAPORATOR). */
    public void defrost() {
        frostLevel = 0.0;
        if (running) {
            deviceStatus = computeStatus();
        }
    }

    public boolean isFrosted() {
        return frostLevel >= FROSTED_THRESHOLD;
    }

    /** Status wynikający łącznie ze zdrowia urządzenia i oszronienia parownika. */
    private DeviceStatus computeStatus() {
        if (health < 30.0) {
            return DeviceStatus.DAMAGED;
        }
        if (health < 70.0 || isFrosted()) {
            return DeviceStatus.MAINTENANCE_REQUIRED;
        }
        return DeviceStatus.OPERATIONAL;
    }

    public void updateFanAnimation(double deltaAngle) {
        if (running && deviceStatus != DeviceStatus.DAMAGED && deviceStatus != DeviceStatus.OFFLINE) {
            fanAngle = (fanAngle + deltaAngle) % 360.0;
        }
    }

    public void toggleRunning() {
        this.running = !this.running;
        if (!this.running) {
            this.deviceStatus = DeviceStatus.OFFLINE;
        } else {
            this.deviceStatus = computeStatus();
        }
    }

    public void repair() {
        this.health = 100.0;
        this.running = true;
        this.deviceStatus = computeStatus(); // naprawa nie usuwa szronu — to osobne zadanie
    }

    public boolean isRunning() { return running; }
    public void setRunning(boolean running) { this.running = running; }
    public double getHealth() { return health; }
    public double getFrostLevel() { return frostLevel; }
    public void setFrostLevel(double frostLevel) { this.frostLevel = Math.max(0.0, Math.min(100.0, frostLevel)); }
    public void setHealth(double health) { this.health = Math.max(0.0, Math.min(100.0, health)); }
    public double getTargetTemp() { return targetTemp; }
    public void setTargetTemp(double targetTemp) { this.targetTemp = targetTemp; }
    public double getNominalPowerKw() { return nominalPowerKw; }
    public double getFanAngle() { return fanAngle; }
    public DeviceStatus getDeviceStatus() { return deviceStatus; }
    public void setDeviceStatus(DeviceStatus deviceStatus) { this.deviceStatus = deviceStatus; }

    @Override
    public String getStatusDescription() {
        if (!running) return "WYŁĄCZONY";
        return deviceStatus.getDescription();
    }

    @Override
    public String getDetails() {
        return String.format("Agregat: %s\nStatus: %s\nStan zasilania: %s\nSprawność: %.1f%%\nMoc nominalna: %.1f kW (Efektywna: %.1f kW)\nNastawa termostatu: %.1f°C",
                getName(),
                getStatusDescription(),
                running ? "WŁĄCZONY" : "WYŁĄCZONY",
                health,
                frostLevel,
                nominalPowerKw,
                getEffectiveCoolingPower(),
                targetTemp
        );
    }
}

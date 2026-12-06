package pl.chlodnia.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reprezentuje kompletną strefę chłodniczą (pomieszczenie) w magazynie.
 * Zarządza stanem termodynamicznym, wilgotnością, listą przypisanych urządzeń i produktów.
 */
public class StorageZone {
    private final ZoneId id;
    private final String name;
    private volatile double currentTemp;
    private volatile double targetTemp;
    private final double minAllowedTemp;
    private final double maxAllowedTemp;
    private volatile double humidity; // Względna wilgotność powietrza w %

    // Granice strefy na siatce kafelków
    private final int tileX;
    private final int tileY;
    private final int tileWidth;
    private final int tileHeight;

    private int capacity;
    private boolean selected;
    private volatile ZoneStatus status;
    private volatile boolean activeAlarmRaised;

    /** Domyślna izolacja = wartość referencyjna modelu cieplnego (zachowanie sprzed FROSTNET). */
    public static final double DEFAULT_INSULATION_FACTOR = 0.75;
    private int ringIndex = 0; // 0 = nieprzypisana do pierścienia
    private double insulationFactor = DEFAULT_INSULATION_FACTOR;

    private final List<CoolingUnit> coolingUnits = new ArrayList<>();
    private final List<TemperatureSensor> sensors = new ArrayList<>();
    private final List<Door> doors = new ArrayList<>();
    private final List<TechnicalWindow> windows = new ArrayList<>();
    private final List<Product> products = new ArrayList<>();
    private final List<Double> tempHistory = Collections.synchronizedList(new ArrayList<>());

    public StorageZone(ZoneId id, String name, double initialTemp, double targetTemp,
                       double minAllowedTemp, double maxAllowedTemp,
                       int tileX, int tileY, int tileWidth, int tileHeight,
                       int capacity, double initialHumidity) {
        this.id = id;
        this.name = name;
        this.currentTemp = initialTemp;
        this.targetTemp = targetTemp;
        this.minAllowedTemp = minAllowedTemp;
        this.maxAllowedTemp = maxAllowedTemp;
        this.humidity = initialHumidity;
        this.tileX = tileX;
        this.tileY = tileY;
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.capacity = capacity;
        this.selected = false;
        this.status = ZoneStatus.NORMAL;
        this.activeAlarmRaised = false;

        this.tempHistory.add(initialTemp);
    }

    public boolean containsTile(int x, int y) {
        return x >= tileX && x < tileX + tileWidth && y >= tileY && y < tileY + tileHeight;
    }

    public void recordTemperatureHistory(double temp) {
        synchronized (tempHistory) {
            tempHistory.add(temp);
            if (tempHistory.size() > 60) {
                tempHistory.remove(0);
            }
        }
    }

    public int getOpenDoorsCount() {
        int count = 0;
        for (Door d : doors) {
            if (d.isOpen()) count++;
        }
        return count;
    }

    public int getUnsealedWindowsCount() {
        int count = 0;
        for (TechnicalWindow w : windows) {
            if (!w.isSealed()) count++;
        }
        return count;
    }

    /** Wywoływane przez {@link RingLayer#addSector(StorageZone)}. */
    void assignRing(int ringIndex, double insulationFactor) {
        this.ringIndex = ringIndex;
        this.insulationFactor = insulationFactor;
    }

    public double getTotalEffectiveCoolingPower() {
        double power = 0.0;
        for (CoolingUnit unit : coolingUnits) {
            power += unit.getEffectiveCoolingPower();
        }
        return power;
    }

    public double getOccupancyRatio() {
        return capacity > 0 ? (double) products.size() / capacity : 0.0;
    }

    public String getSafetyStatus() {
        return status.getLabel();
    }

    public ZoneId getId() { return id; }
    public String getName() { return name; }
    public double getCurrentTemp() { return currentTemp; }
    public void setCurrentTemp(double currentTemp) { this.currentTemp = currentTemp; }
    public double getTargetTemp() { return targetTemp; }
    public void setTargetTemp(double targetTemp) { this.targetTemp = targetTemp; }
    public double getMinAllowedTemp() { return minAllowedTemp; }
    public double getMaxAllowedTemp() { return maxAllowedTemp; }
    public double getHumidity() { return humidity; }
    public void setHumidity(double humidity) { this.humidity = Math.max(10.0, Math.min(99.0, humidity)); }
    public int getTileX() { return tileX; }
    public int getTileY() { return tileY; }
    public int getTileWidth() { return tileWidth; }
    public int getTileHeight() { return tileHeight; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public int getOccupied() { return products.size(); }
    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }
    public ZoneStatus getStatus() { return status; }
    public void setStatus(ZoneStatus status) { this.status = status; }
    public boolean isActiveAlarmRaised() { return activeAlarmRaised; }
    public void setActiveAlarmRaised(boolean activeAlarmRaised) { this.activeAlarmRaised = activeAlarmRaised; }

    public List<CoolingUnit> getCoolingUnits() { return coolingUnits; }
    public List<TemperatureSensor> getSensors() { return sensors; }
    public List<Door> getDoors() { return doors; }
    public List<TechnicalWindow> getWindows() { return windows; }
    public List<Product> getProducts() { return products; }
    public int getRingIndex() { return ringIndex; }
    public double getInsulationFactor() { return insulationFactor; }
    public List<Double> getTempHistory() {
        synchronized (tempHistory) {
            return new ArrayList<>(tempHistory);
        }
    }
}

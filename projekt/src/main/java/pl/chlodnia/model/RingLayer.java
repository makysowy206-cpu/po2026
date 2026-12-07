package pl.chlodnia.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pierścień izolacyjny chłodni FrostNet. Strefy (sektory) leżące bliżej Rdzenia
 * mają lepszą izolację — mniej ciepła przenika do nich przez ściany.
 */
public class RingLayer {

    private final int ringIndex;
    private final String name;
    private final double insulationFactor; // 0.0 (brak izolacji) – 1.0 (idealna)
    private final List<StorageZone> sectors = new java.util.concurrent.CopyOnWriteArrayList<>();

    public RingLayer(int ringIndex, String name, double insulationFactor) {
        if (insulationFactor < 0.0 || insulationFactor >= 1.0) {
            throw new IllegalArgumentException("Współczynnik izolacji musi być w zakresie [0, 1)");
        }
        this.ringIndex = ringIndex;
        this.name = name;
        this.insulationFactor = insulationFactor;
    }

    /** Dodaje sektor i przypisuje mu parametry izolacji tego pierścienia. */
    public void addSector(StorageZone zone) {
        zone.assignRing(ringIndex, insulationFactor);
        sectors.add(zone);
    }

    public double getAverageTemp() {
        if (sectors.isEmpty()) {
            return Double.NaN;
        }
        double sum = 0.0;
        for (StorageZone zone : sectors) {
            sum += zone.getCurrentTemp();
        }
        return sum / sectors.size();
    }

    public boolean contains(ZoneId id) {
        for (StorageZone zone : sectors) {
            if (zone.getId() == id) return true;
        }
        return false;
    }

    public int getRingIndex() { return ringIndex; }
    public String getName() { return name; }
    public double getInsulationFactor() { return insulationFactor; }
    public List<StorageZone> getSectors() { return Collections.unmodifiableList(sectors); }
}

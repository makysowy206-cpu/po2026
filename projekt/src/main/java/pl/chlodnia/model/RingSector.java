package pl.chlodnia.model;

/**
 * Sektor pierścienia — pole siatki budowy. Może być pusty, zajęty przez strefę
 * magazynową albo przez budynek gracza.
 */
public class RingSector {

    private final int ringIndex;
    private final int sectorIndex;
    private final int sectorCount;
    private final double startAngleDeg;
    private StorageZone zone;
    private Building building;

    public RingSector(int ringIndex, int sectorIndex, int sectorCount, double startAngleDeg) {
        this.ringIndex = ringIndex;
        this.sectorIndex = sectorIndex;
        this.sectorCount = sectorCount;
        this.startAngleDeg = startAngleDeg;
    }

    public boolean isEmpty() {
        return zone == null && building == null;
    }

    void assignZone(StorageZone zone) {
        requireEmpty();
        this.zone = zone;
    }

    /** Dołącza strefę utworzoną przez budynek rozbudowy (sektor pozostaje zajęty przez budynek). */
    void attachExpansionZone(StorageZone zone) {
        if (building == null || this.zone != null) {
            throw new IllegalStateException("Strefę rozbudowy można dołączyć tylko do sektora z budynkiem");
        }
        this.zone = zone;
    }

    void placeBuilding(Building building) {
        requireEmpty();
        this.building = building;
    }

    private void requireEmpty() {
        if (!isEmpty()) {
            throw new IllegalStateException("Sektor " + getId() + " jest już zajęty");
        }
    }

    public String getId() { return "R" + ringIndex + "-S" + sectorIndex; }
    public int getRingIndex() { return ringIndex; }
    public int getSectorIndex() { return sectorIndex; }
    public int getSectorCount() { return sectorCount; }
    public double getSpanDeg() { return 360.0 / sectorCount; }
    public double getStartAngleDeg() { return startAngleDeg; }
    public double getMidAngleDeg() { return startAngleDeg + getSpanDeg() / 2.0; }
    public StorageZone getZone() { return zone; }
    public Building getBuilding() { return building; }

    /** Odległość kątowa środków sektorów (0–180°). */
    public double angularDistanceTo(RingSector other) {
        double d = Math.abs(getMidAngleDeg() - other.getMidAngleDeg()) % 360.0;
        return d > 180.0 ? 360.0 - d : d;
    }

    @Override
    public String toString() {
        return String.format("Pierścień %d, sektor %d", ringIndex, sectorIndex + 1);
    }
}

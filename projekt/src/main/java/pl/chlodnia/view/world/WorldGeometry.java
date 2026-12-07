package pl.chlodnia.view.world;

import javafx.geometry.Point3D;
import pl.chlodnia.model.RingSector;

/**
 * Wymiary świata 3D. Oś Y w JavaFX rośnie w dół, więc "w górę" = ujemne Y.
 * Kąty w stopniach, mierzone w płaszczyźnie XZ.
 */
public final class WorldGeometry {

    private WorldGeometry() {}

    public static final double CORE_RADIUS = 58;
    public static final double[] RING_INNER = {95, 210, 340};
    public static final double[] RING_OUTER = {185, 315, 455};
    public static final double GROUND_RADIUS = 640;
    public static final double WALL_RADIUS = 480;
    public static final double SECTOR_GAP_DEG = 2.0;

    public static double ringInner(int ringIndex) { return RING_INNER[ringIndex - 1]; }
    public static double ringOuter(int ringIndex) { return RING_OUTER[ringIndex - 1]; }
    public static double ringMid(int ringIndex) { return (ringInner(ringIndex) + ringOuter(ringIndex)) / 2.0; }
    public static double ringDepth(int ringIndex) { return ringOuter(ringIndex) - ringInner(ringIndex); }

    /** Punkt na ziemi (y = 0) dla promienia i kąta. */
    public static Point3D polar(double radius, double angleDeg) {
        double a = Math.toRadians(angleDeg);
        return new Point3D(radius * Math.cos(a), 0, radius * Math.sin(a));
    }

    public static Point3D sectorCenter(RingSector sector) {
        return polar(ringMid(sector.getRingIndex()), sector.getMidAngleDeg());
    }

    /** Długość cięciwy w środku sektora — przybliżona szerokość miejsca na budynek. */
    public static double sectorChord(RingSector sector) {
        double r = ringMid(sector.getRingIndex());
        return 2 * r * Math.sin(Math.toRadians(sector.getSpanDeg() - SECTOR_GAP_DEG * 2) / 2.0);
    }
}

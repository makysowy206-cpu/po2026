package pl.chlodnia.view.world;

import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.MeshView;
import javafx.scene.transform.Rotate;
import pl.chlodnia.model.RingSector;

/**
 * Bazowy widok sektora pierścienia: płyta podłogi w układzie świata oraz
 * "kotwica" — grupa przesunięta do środka sektora i obrócona tak, że lokalna oś X
 * wskazuje na zewnątrz pierścienia, a Z — wzdłuż obwodu.
 */
public abstract class SectorView extends Group {

    public static final double PLATE_HEIGHT = 3;

    protected final RingSector sector;
    protected final Group anchor = new Group();
    protected final PhongMaterial plateMaterial;
    private final Color plateBase;
    private boolean selected, hovered;

    protected SectorView(RingSector sector, Color plateColor, Object pickTarget) {
        this.sector = sector;
        this.plateBase = plateColor;
        this.plateMaterial = Materials.dynamic(plateColor);
        double a0 = sector.getStartAngleDeg() + WorldGeometry.SECTOR_GAP_DEG;
        double a1 = sector.getStartAngleDeg() + sector.getSpanDeg() - WorldGeometry.SECTOR_GAP_DEG;
        MeshView plate = MeshFactory.annulusSector(
                WorldGeometry.ringInner(sector.getRingIndex()), WorldGeometry.ringOuter(sector.getRingIndex()),
                a0, a1, PLATE_HEIGHT, 12);
        plate.setMaterial(plateMaterial);

        Point3D c = WorldGeometry.sectorCenter(sector);
        anchor.setTranslateX(c.getX());
        anchor.setTranslateZ(c.getZ());
        anchor.getTransforms().add(new Rotate(-sector.getMidAngleDeg(), Rotate.Y_AXIS));
        anchor.setTranslateY(-PLATE_HEIGHT);

        getChildren().addAll(plate, anchor);
        setUserData(pickTarget);
    }

    /** Aktualizacja animacji/stanu co klatkę. */
    public abstract void update(FrameInfo frame);

    public void setSelected(boolean selected) {
        this.selected = selected;
        refreshPlate();
    }

    public void setHovered(boolean hovered) {
        this.hovered = hovered;
        refreshPlate();
    }

    private void refreshPlate() {
        Color c = plateBase;
        if (selected) c = Materials.lerp(plateBase, Color.web("#ffd27a"), 0.65);
        else if (hovered) c = Materials.lerp(plateBase, Color.WHITE, 0.3);
        plateMaterial.setDiffuseColor(c);
    }

    public RingSector getSector() { return sector; }

    /** Wysokość, nad którą unoszą się znaczniki tasków. */
    public double getMarkerHeight() { return 95; }
}

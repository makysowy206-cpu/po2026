package pl.chlodnia.view.world;

import javafx.scene.paint.Color;
import javafx.scene.shape.Cylinder;
import pl.chlodnia.model.RingSector;

/** Wolny sektor pod budowę — zaśnieżona płyta z palikami geodezyjnymi. */
public class EmptySectorView extends SectorView {

    public EmptySectorView(RingSector sector) {
        super(sector, Color.web("#c3d0d9"), sector);
        double d = WorldGeometry.ringDepth(sector.getRingIndex()) * 0.3;
        double w = Math.min(60, WorldGeometry.sectorChord(sector) * 0.3);
        double[][] corners = {{-d, -w}, {-d, w}, {d, -w}, {d, w}};
        for (double[] c : corners) {
            Cylinder stake = new Cylinder(1.3, 14);
            stake.setTranslateX(c[0]);
            stake.setTranslateZ(c[1]);
            stake.setTranslateY(-7);
            stake.setMaterial(Materials.solid("#e17055"));
            anchor.getChildren().add(stake);
        }
    }

    @Override
    public void update(FrameInfo frame) {
        // statyczny
    }

    @Override
    public double getMarkerHeight() { return 40; }
}

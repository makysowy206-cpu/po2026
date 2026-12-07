package pl.chlodnia.view.world;

import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.transform.Rotate;
import pl.chlodnia.model.Building;
import pl.chlodnia.model.CoolerStation;
import pl.chlodnia.model.RingSector;

/** Widok budynków gracza: stacja agregatów (zbiornik + wentylator) i warsztat (komin z parą). */
public class BuildingView extends SectorView {

    private final Building building;
    private final Rotate fanSpin = new Rotate(0, Rotate.Y_AXIS);
    private final double chimneyTop;
    private double steamTimer;

    public BuildingView(RingSector sector, Building building) {
        super(sector, Color.web("#606a73"), building);
        this.building = building;
        if (building instanceof CoolerStation) {
            Cylinder tank = new Cylinder(20, 36);
            tank.setTranslateY(-18);
            tank.setMaterial(Materials.metal("#8aa0b2"));
            Cylinder band1 = new Cylinder(21, 3);
            band1.setTranslateY(-8);
            band1.setMaterial(Materials.metal("#b57c2e"));
            Cylinder band2 = new Cylinder(21, 3);
            band2.setTranslateY(-28);
            band2.setMaterial(Materials.metal("#b57c2e"));
            Group fan = new Group();
            Box b1 = new Box(34, 2, 5);
            Box b2 = new Box(5, 2, 34);
            b1.setMaterial(Materials.metal("#2b3238"));
            b2.setMaterial(Materials.metal("#2b3238"));
            fan.getChildren().addAll(b1, b2);
            fan.getTransforms().add(fanSpin);
            fan.setTranslateY(-38);
            Box pipe = new Box(WorldGeometry.ringDepth(sector.getRingIndex()) * 0.45, 5, 5);
            pipe.setTranslateX(-WorldGeometry.ringDepth(sector.getRingIndex()) * 0.2);
            pipe.setTranslateY(-4);
            pipe.setMaterial(Materials.metal("#b57c2e"));
            anchor.getChildren().addAll(pipe, tank, band1, band2, fan);
            chimneyTop = -40;
        } else {
            Box hall = new Box(46, 26, 58);
            hall.setTranslateY(-13);
            hall.setMaterial(Materials.solid("#6b4f3a"));
            Box roof = new Box(50, 6, 62);
            roof.setTranslateY(-29);
            roof.setMaterial(Materials.metal("#3a3f44"));
            Box door = new Box(2, 16, 16);
            door.setTranslateX(-24);
            door.setTranslateY(-8);
            door.setMaterial(Materials.glow(Color.web("#ffcc66")));
            Cylinder chimney = new Cylinder(5, 34);
            chimney.setTranslateY(-45);
            chimney.setTranslateX(12);
            chimney.setTranslateZ(16);
            chimney.setMaterial(Materials.solid("#4a3a30"));
            anchor.getChildren().addAll(hall, roof, door, chimney);
            chimneyTop = -62;
        }
    }

    @Override
    public void update(FrameInfo f) {
        fanSpin.setAngle(fanSpin.getAngle() + 300 * f.dt);
        steamTimer += f.dt;
        if (steamTimer > 0.3) {
            steamTimer = 0;
            Point3D c = WorldGeometry.sectorCenter(sector);
            f.particles.emit(c.getX(), chimneyTop, c.getZ(), Color.web("#dfe6ea", 0.55), 4.5, 16, 3.0);
        }
    }

    public Building getBuilding() { return building; }

    @Override
    public double getMarkerHeight() { return 80; }
}

package pl.chlodnia.view.world;

import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.transform.Rotate;
import pl.chlodnia.model.FrostCore;
import pl.chlodnia.model.RingSector;
import pl.chlodnia.model.WarehouseMap;

/**
 * Rdzeń FrostNet w centrum: świecący lodowy trzon, mosiężne obręcze, turbina
 * i rurociągi do zajętych sektorów. Kolor trzonu odzwierciedla stres rdzenia.
 */
public class CoreView extends Group {

    private static final double BODY_HEIGHT = 80;
    private final FrostCore core;
    private final PhongMaterial bodyMat = Materials.glow(Color.web("#7fe9ff"));
    private final PhongMaterial pipeMat = Materials.dynamic(Color.web("#c88a36"));
    private final Rotate turbine = new Rotate(0, Rotate.Y_AXIS);
    private final Group pipes = new Group();
    private double steamTimer;

    public CoreView(FrostCore core) {
        this.core = core;
        setUserData(core);
        double r = WorldGeometry.CORE_RADIUS;

        Cylinder base = new Cylinder(r + 16, 10);
        base.setTranslateY(-5);
        base.setMaterial(Materials.metal("#2a3138"));

        Cylinder body = new Cylinder(r * 0.62, BODY_HEIGHT);
        body.setTranslateY(-10 - BODY_HEIGHT / 2);
        body.setMaterial(bodyMat);

        Group bands = new Group();
        for (int i = 0; i < 4; i++) {
            Cylinder band = new Cylinder(r * 0.7, 5);
            band.setTranslateY(-18 - i * 20);
            band.setMaterial(Materials.metal("#b57c2e"));
            bands.getChildren().add(band);
        }
        // Pionowe żebra
        for (int i = 0; i < 8; i++) {
            Box rib = new Box(5, BODY_HEIGHT, 5);
            Point3D p = WorldGeometry.polar(r * 0.68, i * 45);
            rib.setTranslateX(p.getX());
            rib.setTranslateZ(p.getZ());
            rib.setTranslateY(-10 - BODY_HEIGHT / 2);
            rib.setMaterial(Materials.metal("#3a434c"));
            bands.getChildren().add(rib);
        }

        Cylinder cap = new Cylinder(r * 0.85, 9);
        cap.setTranslateY(-10 - BODY_HEIGHT - 4);
        cap.setMaterial(Materials.metal("#3a434c"));

        Group blades = new Group();
        for (int i = 0; i < 3; i++) {
            Box blade = new Box(r * 1.5, 2.5, 9);
            blade.getTransforms().add(new Rotate(i * 60, Rotate.Y_AXIS));
            blade.setMaterial(Materials.metal("#8f9aa3"));
            blades.getChildren().add(blade);
        }
        blades.getTransforms().add(turbine);
        blades.setTranslateY(-10 - BODY_HEIGHT - 12);

        getChildren().addAll(base, body, bands, cap, blades, pipes);
    }

    /** Rurociągi z Rdzenia do każdego zajętego sektora. */
    public void rebuildPipes(WarehouseMap map) {
        pipes.getChildren().clear();
        for (RingSector s : map.getSectors()) {
            if (s.isEmpty()) continue;
            double from = WorldGeometry.CORE_RADIUS + 10;
            double to = WorldGeometry.ringInner(s.getRingIndex()) + 4;
            double len = to - from;
            Point3D mid = WorldGeometry.polar((from + to) / 2, s.getMidAngleDeg());
            Box pipe = new Box(len, 5, 5);
            pipe.setTranslateX(mid.getX());
            pipe.setTranslateZ(mid.getZ());
            pipe.setTranslateY(-6 - s.getRingIndex());
            pipe.getTransforms().add(new Rotate(-s.getMidAngleDeg(), Rotate.Y_AXIS));
            pipe.setMaterial(pipeMat);
            pipe.setMouseTransparent(true);
            pipes.getChildren().add(pipe);
        }
    }

    public void update(FrameInfo f) {
        double stress = core.getCoreStress() / 100.0;
        Color c;
        if (core.isShutdown()) {
            c = Color.web("#2b3036");
        } else if (stress < 0.75) {
            c = Materials.lerp(Color.web("#7fe9ff"), Color.web("#ffd27a"), stress / 0.75);
        } else {
            c = Materials.lerp(Color.web("#ffb347"), Color.web("#ff2a2a"), (stress - 0.75) / 0.25);
        }
        if (core.isOverdriveActive()) {
            c = c.deriveColor(0, 1, 0.75 + 0.25 * Math.sin(f.time * 9), 1);
        }
        Materials.setGlow(bodyMat, c);

        double speed = core.isShutdown() ? 0 : core.getPowerLevel() * 70 * (core.isOverdriveActive() ? 1.8 : 1);
        turbine.setAngle(turbine.getAngle() + speed * f.dt);

        double output = core.getCoolingOutputKw() / 60.0;
        pipeMat.setDiffuseColor(Materials.lerp(Color.web("#c88a36"), Color.web("#dff6ff"), Math.min(1, output)));

        steamTimer += f.dt;
        double interval = core.isShutdown() ? 0.6 : 0.12 / Math.max(0.3, core.getPowerLevel() / 2.0);
        if (steamTimer > interval) {
            steamTimer = 0;
            Color steam = stress > 0.75 ? Color.web("#ffb27a", 0.6) : Color.web("#d9f6ff", 0.6);
            f.particles.emit((Math.random() - 0.5) * 30, -10 - BODY_HEIGHT - 16, (Math.random() - 0.5) * 30, steam, 7, 22, 3.5);
        }
    }

    public Color getLightColor() {
        return core.isShutdown() ? Color.web("#101418") : ((PhongMaterial) bodyMat).getDiffuseColor();
    }
}

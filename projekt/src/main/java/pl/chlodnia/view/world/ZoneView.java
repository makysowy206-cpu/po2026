package pl.chlodnia.view.world;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;
import pl.chlodnia.model.*;

import java.util.ArrayList;
import java.util.List;

/** Hala strefy magazynowej z agregatami na dachu, oknami, śluzami i skrzyniami towaru. */
public class ZoneView extends SectorView {

    private static final double HALL_HEIGHT = 38;
    private static final Color HALL_BASE = Color.web("#46525e");

    private final StorageZone zone;
    private final PhongMaterial hallMat = Materials.dynamic(HALL_BASE);
    private final PhongMaterial lampMat = Materials.glow(Color.web("#2ed573"));
    private final double depth, width;
    private final List<Rotate> fanRotations = new ArrayList<>();
    private final List<PhongMaterial> unitMats = new ArrayList<>();
    private final List<Box> windows = new ArrayList<>();
    private final List<PhongMaterial> windowMats = new ArrayList<>();
    private final List<Box> doors = new ArrayList<>();
    private final List<PhongMaterial> doorMats = new ArrayList<>();
    private final List<PhongMaterial> crateMats = new ArrayList<>();
    private int builtUnits = 0;
    private final Group unitGroup = new Group();

    public ZoneView(RingSector sector, StorageZone zone) {
        super(sector, Color.web("#5b6670"), zone);
        this.zone = zone;
        depth = WorldGeometry.ringDepth(sector.getRingIndex()) * 0.58;
        width = Math.min(150, WorldGeometry.sectorChord(sector) * 0.6);

        Box hall = new Box(depth, HALL_HEIGHT, width);
        hall.setTranslateY(-HALL_HEIGHT / 2);
        hall.setMaterial(hallMat);

        Box roof = new Box(depth + 8, 5, width + 8);
        roof.setTranslateY(-HALL_HEIGHT - 2.5);
        roof.setMaterial(Materials.metal(zone.getId().getPrimaryColorHex()));

        Box ridge = new Box(depth * 0.6, 4, 6);
        ridge.setTranslateY(-HALL_HEIGHT - 7);
        ridge.setMaterial(Materials.metal("#b57c2e"));

        Sphere lamp = new Sphere(6);
        lamp.setTranslateY(-HALL_HEIGHT - 20);
        lamp.setTranslateX(-depth / 2 + 8);
        lamp.setMaterial(lampMat);
        Cylinder lampPole = new Cylinder(1.2, 14);
        lampPole.setTranslateY(-HALL_HEIGHT - 10);
        lampPole.setTranslateX(-depth / 2 + 8);
        lampPole.setMaterial(Materials.metal("#2d3640"));

        anchor.getChildren().addAll(hall, roof, ridge, lampPole, lamp, unitGroup);

        // Okna techniczne — ściana zewnętrzna
        int wi = 0;
        for (TechnicalWindow w : zone.getWindows()) {
            PhongMaterial m = Materials.dynamic(Color.web("#7cc6e3"));
            Box b = new Box(2.5, 14, 22);
            b.setTranslateX(depth / 2 + 1.5);
            b.setTranslateY(-HALL_HEIGHT * 0.55);
            b.setTranslateZ(-width / 4 + wi * 30);
            b.setMaterial(m);
            windows.add(b);
            windowMats.add(m);
            anchor.getChildren().add(b);
            wi++;
        }
        // Śluzy — ściana wewnętrzna (od strony Rdzenia)
        int di = 0;
        for (Door d : zone.getDoors()) {
            PhongMaterial m = Materials.dynamic(Color.web("#c88a36"));
            Box b = new Box(3, 24, 20);
            b.setTranslateX(-depth / 2 - 1.5);
            b.setTranslateY(-12);
            b.setTranslateZ(di * 26);
            b.setMaterial(m);
            doors.add(b);
            doorMats.add(m);
            anchor.getChildren().add(b);
            di++;
        }
        // Skrzynie z towarem przy ścianie bocznej
        int n = Math.min(6, zone.getProducts().size() * 2);
        for (int i = 0; i < n; i++) {
            PhongMaterial m = Materials.dynamic(Color.web("#a0784a"));
            Box crate = new Box(9, 9, 9);
            crate.setTranslateX(-depth / 2 + 8 + (i % 3) * 11);
            crate.setTranslateY(-4.5 - (i / 3) * 9);
            crate.setTranslateZ(width / 2 + 10);
            crate.setMaterial(m);
            crateMats.add(m);
            anchor.getChildren().add(crate);
        }
        rebuildUnits();
    }

    /** Agregaty mogą dojść w trakcie gry (stacja agregatów) — przebudowa dachu. */
    private void rebuildUnits() {
        unitGroup.getChildren().clear();
        fanRotations.clear();
        unitMats.clear();
        List<CoolingUnit> units = zone.getCoolingUnits();
        int n = units.size();
        for (int i = 0; i < n; i++) {
            double z = -width / 2 + width * (i + 0.5) / n;
            PhongMaterial m = Materials.dynamic(Color.web("#9fb2c1"));
            Cylinder housing = new Cylinder(10, 9);
            housing.setTranslateY(-HALL_HEIGHT - 9.5);
            housing.setTranslateZ(z);
            housing.setTranslateX(depth / 6);
            housing.setMaterial(m);

            Group fan = new Group();
            Rotate spin = new Rotate(0, Rotate.Y_AXIS);
            fan.getTransforms().add(spin);
            Box b1 = new Box(17, 1.5, 3);
            Box b2 = new Box(3, 1.5, 17);
            b1.setMaterial(Materials.metal("#2b3238"));
            b2.setMaterial(Materials.metal("#2b3238"));
            fan.getChildren().addAll(b1, b2);
            fan.setTranslateY(-HALL_HEIGHT - 14.5);
            fan.setTranslateZ(z);
            fan.setTranslateX(depth / 6);

            unitGroup.getChildren().addAll(housing, fan);
            fanRotations.add(spin);
            unitMats.add(m);
        }
        builtUnits = n;
    }

    @Override
    public void update(FrameInfo f) {
        if (zone.getCoolingUnits().size() != builtUnits) {
            rebuildUnits();
        }
        // Agregaty: obroty wentylatora ~ moc, kolor ~ szron
        List<CoolingUnit> units = zone.getCoolingUnits();
        for (int i = 0; i < Math.min(units.size(), fanRotations.size()); i++) {
            CoolingUnit u = units.get(i);
            Rotate r = fanRotations.get(i);
            r.setAngle(r.getAngle() + u.getEffectiveCoolingPower() * 40 * f.dt);
            Color c = Materials.lerp(Color.web("#8a9aa8"), Color.web("#f4fbff"), u.getFrostLevel() / 100.0);
            if (u.getDeviceStatus() == DeviceStatus.DAMAGED || !u.isRunning()) c = Color.web("#5a3a3a");
            unitMats.get(i).setDiffuseColor(c);
        }

        // Hala: status strefy albo mapa ciepła
        double blink = 0.5 + 0.5 * Math.sin(f.time * 6);
        Color hall;
        if (f.heatmap) {
            hall = heatColor(zone);
        } else {
            switch (zone.getStatus()) {
                case WARNING: hall = Materials.lerp(HALL_BASE, Color.web("#c98a2b"), 0.55); break;
                case CRITICAL: hall = Materials.lerp(HALL_BASE, Color.web("#d63031"), 0.45 + 0.35 * blink); break;
                case OFFLINE: hall = Color.web("#30343a"); break;
                default: hall = HALL_BASE;
            }
        }
        hallMat.setDiffuseColor(hall);

        Color lamp;
        switch (zone.getStatus()) {
            case WARNING: lamp = Color.web("#ffb830"); break;
            case CRITICAL: lamp = blink > 0.5 ? Color.web("#ff3040") : Color.web("#5a0a10"); break;
            case OFFLINE: lamp = Color.web("#555b66"); break;
            default: lamp = Color.web("#2ed573");
        }
        Materials.setGlow(lampMat, lamp);

        List<TechnicalWindow> ws = zone.getWindows();
        for (int i = 0; i < Math.min(ws.size(), windowMats.size()); i++) {
            if (ws.get(i).isSealed()) {
                windowMats.get(i).setSelfIlluminationMap(null);
                windowMats.get(i).setDiffuseColor(Color.web("#7cc6e3"));
            } else {
                Materials.setGlow(windowMats.get(i), blink > 0.5 ? Color.web("#ff6b3d") : Color.web("#7a2a10"));
            }
        }
        List<Door> ds = zone.getDoors();
        for (int i = 0; i < Math.min(ds.size(), doors.size()); i++) {
            boolean open = ds.get(i).isOpen();
            doors.get(i).setTranslateY(open ? -30 : -12);
            doorMats.get(i).setDiffuseColor(open ? Color.web("#ffb04a") : Color.web("#c88a36"));
        }

        // Skrzynie: kolor wg najgorszego stanu towaru
        Color crate = Color.web("#a0784a");
        for (Product p : zone.getProducts()) {
            switch (p.getStatus()) {
                case SPOILED: case DISPOSE: case COMPROMISED: crate = Color.web("#4b5340"); break;
                case CRITICAL: case REQUIRES_INSPECTION: if (!crate.equals(Color.web("#4b5340"))) crate = Color.web("#b0562f"); break;
                default: break;
            }
        }
        for (PhongMaterial m : crateMats) m.setDiffuseColor(crate);

        // Żar nad przegrzaną strefą
        if (zone.getStatus() == ZoneStatus.CRITICAL && Math.random() < f.dt * 4) {
            emitLocal(f, Color.web("#ff7a3d", 0.55), 4, 18);
        }
        // Chłodna para z pracujących agregatów
        if (!units.isEmpty() && Math.random() < f.dt * 1.5) {
            emitLocal(f, Color.web("#e8f6ff", 0.45), 3.5, 14);
        }
    }

    private void emitLocal(FrameInfo f, Color color, double size, double rise) {
        javafx.geometry.Point3D c = WorldGeometry.sectorCenter(sector);
        f.particles.emit(c.getX() + (Math.random() - 0.5) * 20, -HALL_HEIGHT - 18, c.getZ() + (Math.random() - 0.5) * 20,
                color, size, rise, 2.2);
    }

    /** Kolor mapy ciepła: niebieski (zimno/nastawa) → zielony → czerwony (ponad maksimum). */
    static Color heatColor(StorageZone z) {
        double range = Math.max(1.0, z.getMaxAllowedTemp() - z.getTargetTemp());
        double d = (z.getCurrentTemp() - z.getTargetTemp()) / range; // 0 = nastawa, 1 = granica
        if (d <= 0) return Materials.lerp(Color.web("#2f80ed"), Color.web("#27ae60"), 1 + d);
        if (d <= 1) return Materials.lerp(Color.web("#27ae60"), Color.web("#f2c94c"), d);
        return Materials.lerp(Color.web("#f2c94c"), Color.web("#eb3b2f"), d - 1);
    }

    public StorageZone getZone() { return zone; }
}

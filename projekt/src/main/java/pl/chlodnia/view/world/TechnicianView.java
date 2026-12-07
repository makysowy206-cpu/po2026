package pl.chlodnia.view.world;

import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;

/** Figurka technika: idzie od warsztatu/Rdzenia do usterki i pracuje przy niej. */
public class TechnicianView extends Group {

    private final Rotate facing = new Rotate(0, Rotate.Y_AXIS);
    private final Group body = new Group();
    private double x, z;

    public TechnicianView() {
        setMouseTransparent(true);
        Cylinder coat = new Cylinder(4, 13);
        coat.setTranslateY(-8.5);
        coat.setMaterial(Materials.solid("#e17b2c"));
        Sphere head = new Sphere(3.4);
        head.setTranslateY(-17.5);
        head.setMaterial(Materials.solid("#e6c3a1"));
        Sphere helmet = new Sphere(3.8);
        helmet.setScaleY(0.55);
        helmet.setTranslateY(-19.5);
        helmet.setMaterial(Materials.solid("#f7d046"));
        Cylinder pack = new Cylinder(2.5, 8);
        pack.setTranslateX(-4);
        pack.setTranslateY(-10);
        pack.setMaterial(Materials.metal("#5e7080"));
        body.getChildren().addAll(coat, head, helmet, pack);
        body.getTransforms().add(facing);
        getChildren().add(body);
    }

    /** Ustawia pozycję i kierunek; {@code walking} = animacja kroku, inaczej "praca" (przykucanie). */
    public void place(double nx, double nz, boolean walking, double time) {
        double dx = nx - x, dz = nz - z;
        if (Math.abs(dx) + Math.abs(dz) > 0.01) {
            facing.setAngle(-Math.toDegrees(Math.atan2(dz, dx)));
        }
        x = nx;
        z = nz;
        setTranslateX(nx);
        setTranslateZ(nz);
        double phase = time * (walking ? 12 : 5);
        setTranslateY(-SectorView.PLATE_HEIGHT - (walking ? Math.abs(Math.sin(phase)) * 2 : 0));
        body.setScaleY(walking ? 1 : 0.9 + 0.1 * Math.sin(phase));
    }

    public static Point3D lerp(Point3D a, Point3D b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Point3D(a.getX() + (b.getX() - a.getX()) * t, 0, a.getZ() + (b.getZ() - a.getZ()) * t);
    }
}

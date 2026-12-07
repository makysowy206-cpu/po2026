package pl.chlodnia.view.world;

import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.SubScene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;

/**
 * Kamera orbitalna wokół Rdzenia: PPM — obrót, kółko — zoom, ŚPM / WASD — przesuwanie, Q/E — obrót.
 */
public class CameraRig {

    public static final double MIN_DISTANCE = 260, MAX_DISTANCE = 1700;
    public static final double MIN_PITCH = -82, MAX_PITCH = -18;

    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private final Group pivot = new Group();
    private final Translate pivotPos = new Translate(0, 0, 0);
    private final Rotate yaw = new Rotate(30, Rotate.Y_AXIS);
    private final Rotate pitch = new Rotate(-50, Rotate.X_AXIS);
    private final Translate distance = new Translate(0, 0, -1050);

    private double lastX, lastY;

    public CameraRig() {
        camera.setNearClip(1);
        camera.setFarClip(6000);
        camera.setFieldOfView(38);
        camera.getTransforms().add(distance);
        pivot.getTransforms().addAll(pivotPos, yaw, pitch);
        pivot.getChildren().add(camera);
    }

    public void attach(SubScene scene) {
        scene.setCamera(camera);
        scene.setOnMousePressed(e -> { lastX = e.getSceneX(); lastY = e.getSceneY(); });
        scene.setOnMouseDragged(e -> {
            double dx = e.getSceneX() - lastX, dy = e.getSceneY() - lastY;
            lastX = e.getSceneX();
            lastY = e.getSceneY();
            if (e.getButton() == MouseButton.SECONDARY) {
                rotate(dx * 0.3, -dy * 0.25);
            } else if (e.getButton() == MouseButton.MIDDLE) {
                pan(-dx, -dy);
            }
        });
        scene.setOnScroll(e -> zoom(-e.getDeltaY() * 1.4));
    }

    /** Obsługa klawiatury; zwraca true, jeśli klawisz został zużyty. */
    public boolean handleKey(KeyCode code) {
        switch (code) {
            case W: pan(0, -25); return true;
            case S: pan(0, 25); return true;
            case A: pan(-25, 0); return true;
            case D: pan(25, 0); return true;
            case Q: rotate(-6, 0); return true;
            case E: rotate(6, 0); return true;
            default: return false;
        }
    }

    public void rotate(double dYaw, double dPitch) {
        yaw.setAngle(yaw.getAngle() + dYaw);
        pitch.setAngle(clamp(pitch.getAngle() + dPitch, MIN_PITCH, MAX_PITCH));
    }

    public void zoom(double delta) {
        double d = clamp(-distance.getZ() + delta, MIN_DISTANCE, MAX_DISTANCE);
        distance.setZ(-d);
    }

    /** Przesunięcie w płaszczyźnie ziemi względem kierunku patrzenia. */
    public void pan(double dx, double dy) {
        double scale = -distance.getZ() / 900.0;
        double a = Math.toRadians(yaw.getAngle());
        double x = pivotPos.getX() + (dx * Math.cos(a) + dy * Math.sin(a)) * scale;
        double z = pivotPos.getZ() + (-dx * Math.sin(a) + dy * Math.cos(a)) * -scale;
        double r = Math.hypot(x, z);
        if (r > WorldGeometry.WALL_RADIUS) {
            x *= WorldGeometry.WALL_RADIUS / r;
            z *= WorldGeometry.WALL_RADIUS / r;
        }
        pivotPos.setX(x);
        pivotPos.setZ(z);
    }

    public void focusOn(double x, double z) {
        pivotPos.setX(x);
        pivotPos.setZ(z);
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

    public Group getPivot() { return pivot; }
    public PerspectiveCamera getCamera() { return camera; }
    public double getYaw() { return yaw.getAngle(); }
}

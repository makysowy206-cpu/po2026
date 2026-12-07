package pl.chlodnia.view.world;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.transform.Rotate;
import pl.chlodnia.simulation.MaintenanceTask;

/** Unoszący się romb nad obiektem z usterką. Żółty = czeka, zielony = technik w drodze/pracuje. */
public class TaskMarkerView extends Group {

    private final MaintenanceTask task;
    private final PhongMaterial mat = Materials.glow(Color.web("#ffd32a"));
    private final Rotate spin = new Rotate(0, Rotate.Y_AXIS);
    private final Group diamond = new Group();
    private final double baseY;

    public TaskMarkerView(MaintenanceTask task, double x, double z, double height) {
        this.task = task;
        setUserData(task);
        this.baseY = -height;
        Box gem = new Box(12, 12, 12);
        gem.getTransforms().addAll(new Rotate(45, Rotate.X_AXIS), new Rotate(45, Rotate.Z_AXIS));
        gem.setMaterial(mat);
        diamond.getChildren().add(gem);
        diamond.getTransforms().add(spin);
        Cylinder beam = new Cylinder(0.8, height - 10);
        beam.setTranslateY(-(height - 10) / 2);
        beam.setMaterial(Materials.glow(Color.web("#ffd32a", 0.5)));
        beam.setMouseTransparent(true);
        setTranslateX(x);
        setTranslateZ(z);
        getChildren().addAll(beam, diamond);
    }

    public void update(FrameInfo f) {
        spin.setAngle(spin.getAngle() + 90 * f.dt);
        diamond.setTranslateY(baseY + Math.sin(f.time * 2.5) * 4);
        Color c = task.isAssignedToCrew() ? Color.web("#4cd137") : Color.web("#ffd32a");
        Materials.setGlow(mat, c);
    }

    public MaintenanceTask getTask() { return task; }
}

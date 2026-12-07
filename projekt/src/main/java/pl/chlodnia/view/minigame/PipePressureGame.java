package pl.chlodnia.view.minigame;

import javafx.scene.control.Button;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.transform.Rotate;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.view.hud.Ui;

/** Rurociąg: wskazówka manometru się waha — zamknij zawór 3 razy, gdy jest w zielonym polu. */
public class PipePressureGame extends MiniGame {

    private static final double CX = 260, CY = 170, R = 110, GREEN_WIDTH = 30, TOLERANCE = 5;
    private final Rotate needleRot = new Rotate(-80, CX, CY);
    private double t, angle;
    private int hits;
    private double greenStart;
    private Arc green;

    public PipePressureGame(MaintenanceTask task) { super(task); }

    @Override
    public String getInstructions() { return "Kliknij ZAWÓR, gdy wskazówka jest w zielonym polu. Potrzebne 3 trafienia."; }

    @Override
    protected void build() {
        Arc dial = new Arc(CX, CY, R, R, 0, 180);
        dial.setType(ArcType.ROUND);
        dial.setFill(Color.web("#1c232b"));
        dial.setStroke(Color.web("#b57c2e"));
        dial.setStrokeWidth(4);
        greenStart = 40 + Math.random() * (100 - GREEN_WIDTH);
        green = new Arc(CX, CY, R - 8, R - 8, 180 - greenStart - GREEN_WIDTH, GREEN_WIDTH);
        green.setType(ArcType.ROUND);
        green.setFill(Color.web("#4cd137", 0.55));
        Line needle = new Line(CX, CY, CX, CY - R + 14);
        needle.setStroke(Color.web("#ff5e57"));
        needle.setStrokeWidth(4);
        needle.getTransforms().add(needleRot);
        Circle hub = new Circle(CX, CY, 9, Color.web("#e8c27a"));
        // reakcja już na wciśnięcie myszy (zwykły przycisk działa dopiero po puszczeniu — wskazówka zdąży uciec)
        Button valve = Ui.button("🔧 ZAWÓR", () -> {});
        valve.setOnMousePressed(e -> press());
        valve.setPrefSize(140, 44);
        valve.setStyle("-fx-font-size: 15px;");
        valve.setLayoutX(CX - 70);
        valve.setLayoutY(CY + 18);
        status.setText("Trafienia: 0 / 3");
        getChildren().addAll(dial, green, needle, hub, valve);
    }

    private void press() {
        // kąt wskazówki: -90 (lewo) … +90 (prawo); zielone pole w [greenStart, greenStart + GREEN_WIDTH] stopni od lewej
        double fromLeft = angle + 90;
        if (fromLeft >= greenStart - TOLERANCE && fromLeft <= greenStart + GREEN_WIDTH + TOLERANCE) {
            hits++;
            status.setText("Trafione! " + hits + " / 3");
            pl.chlodnia.view.audio.SoundManager.get().play(pl.chlodnia.view.audio.Sfx.CLICK);
            if (hits < 3) moveGreenZone();
            if (hits >= 3) succeed();
        } else {
            hits = Math.max(0, hits - 1);
            status.setText("Pudło! Trafienia: " + hits + " / 3");
            miss();
        }
    }

    /** Po trafieniu zielone pole przeskakuje w inne miejsce tarczy i krótko błyska. */
    private void moveGreenZone() {
        double next;
        do {
            next = 15 + Math.random() * (150 - GREEN_WIDTH);
        } while (Math.abs(next - greenStart) < 40);
        greenStart = next;
        green.setStartAngle(180 - greenStart - GREEN_WIDTH);
        green.setFill(Color.web("#b8ffb0"));
        javafx.animation.PauseTransition flash = new javafx.animation.PauseTransition(javafx.util.Duration.millis(180));
        flash.setOnFinished(e -> green.setFill(Color.web("#4cd137", 0.55)));
        flash.play();
    }

    @Override
    protected void tick(double dt) {
        t += dt * (0.45 + hits * 0.12);
        angle = Math.sin(t * 2.2) * 88;
        needleRot.setAngle(angle);
    }
}

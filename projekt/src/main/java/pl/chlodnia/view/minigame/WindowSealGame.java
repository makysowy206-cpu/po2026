package pl.chlodnia.view.minigame;

import javafx.scene.control.Slider;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import pl.chlodnia.simulation.MaintenanceTask;

/** Okno: przesuń zasuwę do końca, potem dokręć 4 śruby dociskowe. */
public class WindowSealGame extends MiniGame {

    private int boltsLeft = 4;

    public WindowSealGame(MaintenanceTask task) { super(task); }

    @Override
    public String getInstructions() { return "Przesuń zasuwę do oporu, a potem kliknij 4 śruby dociskowe."; }

    @Override
    protected void build() {
        Rectangle frame = new Rectangle(130, 30, 260, 190);
        frame.setFill(Color.web("#1d2a33"));
        frame.setStroke(Color.web("#8f9aa3"));
        frame.setStrokeWidth(6);
        Rectangle glass = new Rectangle(150, 50, 220, 150);
        glass.setFill(Color.web("#ff8a4a", 0.35));

        Slider bolt = new Slider(0, 100, 0);
        bolt.setLayoutX(150);
        bolt.setLayoutY(232);
        bolt.setPrefWidth(220);
        double[][] pos = {{140, 40}, {380, 40}, {140, 210}, {380, 210}};
        Circle[] screws = new Circle[4];
        for (int i = 0; i < 4; i++) {
            Circle c = new Circle(pos[i][0], pos[i][1], 11, Color.web("#4a3a24"));
            c.setStroke(Color.web("#e8c27a"));
            c.setStrokeWidth(2);
            c.setVisible(false);
            c.setStyle("-fx-cursor: hand;");
            c.setOnMouseClicked(e -> {
                if (c.getFill().equals(Color.web("#4cd137"))) return;
                c.setFill(Color.web("#4cd137"));
                boltsLeft--;
                status.setText("Śruby do dokręcenia: " + boltsLeft);
                if (boltsLeft == 0) succeed();
            });
            screws[i] = c;
        }
        bolt.valueProperty().addListener((o, a, v) -> {
            glass.setFill(Color.web("#ff8a4a", 0.35).interpolate(Color.web("#7cc6e3", 0.45), v.doubleValue() / 100));
            if (v.doubleValue() > 97 && !screws[0].isVisible()) {
                for (Circle c : screws) c.setVisible(true);
                bolt.setDisable(true);
                status.setText("Zasuwa domknięta. Dokręć śruby!");
            }
        });
        status.setText("Przeciągnij zasuwę w prawo.");
        getChildren().addAll(frame, glass, bolt);
        getChildren().addAll(screws);
    }
}

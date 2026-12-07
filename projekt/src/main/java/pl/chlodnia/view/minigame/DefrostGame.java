package pl.chlodnia.view.minigame;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.view.hud.Ui;

/** Odszranianie: przytrzymaj zawór gorących par, puść w zielonym polu; potem opróżnij skropliny. */
public class DefrostGame extends MiniGame {

    private static final double BAR_X = 60, BAR_W = 400, GREEN_FROM = 0.62, GREEN_TO = 0.8;
    private double pressure;
    private boolean holding, valveDone;
    private Rectangle fill;
    private Rectangle ice;
    private Button drain;

    public DefrostGame(MaintenanceTask task) { super(task); }

    @Override
    public String getInstructions() { return "Przytrzymaj zawór, aż ciśnienie wejdzie w zielone pole, i puść. Potem opróżnij skropliny."; }

    @Override
    protected void build() {
        ice = new Rectangle(60, 20, 400, 70);
        ice.setFill(Color.web("#e8f6ff"));
        ice.setArcWidth(12);
        ice.setArcHeight(12);
        Label iceLbl = Ui.label("PAROWNIK — LÓD", "fn-muted");
        iceLbl.setLayoutX(70);
        iceLbl.setLayoutY(26);

        Rectangle track = new Rectangle(BAR_X, 120, BAR_W, 26);
        track.setFill(Color.web("#0b0d10"));
        Rectangle green = new Rectangle(BAR_X + BAR_W * GREEN_FROM, 120, BAR_W * (GREEN_TO - GREEN_FROM), 26);
        green.setFill(Color.web("#4cd137", 0.4));
        fill = new Rectangle(BAR_X, 124, 0, 18);
        fill.setFill(Color.web("#ff9f43"));

        Button valve = Ui.button("🔥 ZAWÓR GORĄCYCH PAR (przytrzymaj)", () -> {});
        valve.setLayoutX(110);
        valve.setLayoutY(165);
        valve.setOnMousePressed(e -> holding = !valveDone);
        valve.setOnMouseReleased(e -> release());

        drain = Ui.button("💧 Opróżnij skropliny", this::succeed);
        drain.setLayoutX(180);
        drain.setLayoutY(210);
        drain.setDisable(true);

        status.setText("Ciśnienie: 0%");
        getChildren().addAll(ice, iceLbl, track, green, fill, valve, drain);
    }

    private void release() {
        if (!holding || valveDone) return;
        holding = false;
        if (pressure >= GREEN_FROM && pressure <= GREEN_TO) {
            valveDone = true;
            ice.setFill(Color.web("#7cc6e3", 0.4));
            drain.setDisable(false);
            status.setText("Lód stopniał! Opróżnij skropliny.");
        } else {
            status.setText(pressure > GREEN_TO ? "Za wysokie ciśnienie — zawór zrzucił parę. Spróbuj ponownie."
                    : "Za niskie ciśnienie. Spróbuj ponownie.");
            pressure = 0;
        }
    }

    @Override
    protected void tick(double dt) {
        if (holding) {
            pressure = Math.min(1.0, pressure + dt * 0.55);
            if (pressure >= 1.0) release();
        } else if (!valveDone) {
            pressure = Math.max(0, pressure - dt * 0.4);
        }
        fill.setWidth(BAR_W * pressure);
        if (holding) status.setText(String.format("Ciśnienie: %.0f%%", pressure * 100));
    }
}

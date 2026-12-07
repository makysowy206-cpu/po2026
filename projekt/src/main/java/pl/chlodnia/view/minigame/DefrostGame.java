package pl.chlodnia.view.minigame;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.view.hud.Ui;

/**
 * Odszranianie: otwórz zawór gorących par, zamknij go, gdy ciśnienie jest w zielonym polu,
 * a potem opróżnij skropliny. Przy 100% zawór bezpieczeństwa zrzuca parę i trzeba zacząć od nowa.
 */
public class DefrostGame extends MiniGame {

    private static final double BAR_X = 60, BAR_W = 400, GREEN_FROM = 0.55, GREEN_TO = 0.8;
    private static final double RISE_PER_SECOND = 0.3, FALL_PER_SECOND = 0.25;

    private double pressure;
    private boolean valveOpen, valveDone;
    private Rectangle fill, ice;
    private Button valve, drain;
    private Label gauge;

    public DefrostGame(MaintenanceTask task) { super(task); }

    @Override
    public String getInstructions() {
        return "Kliknij OTWÓRZ ZAWÓR, a gdy ciśnienie wejdzie w zielone pole — ZAMKNIJ ZAWÓR. Potem opróżnij skropliny.";
    }

    @Override
    protected void build() {
        ice = new Rectangle(60, 20, 400, 70);
        ice.setFill(Color.web("#e8f6ff"));
        ice.setArcWidth(12);
        ice.setArcHeight(12);
        Label iceLbl = Ui.label("PAROWNIK — OBLODZONY", "fn-muted");
        iceLbl.setStyle("-fx-text-fill: #2d3a45;");
        iceLbl.setLayoutX(70);
        iceLbl.setLayoutY(26);

        Rectangle track = new Rectangle(BAR_X, 115, BAR_W, 26);
        track.setFill(Color.web("#0b0d10"));
        track.setStroke(Color.web("#3d3326"));
        Rectangle green = new Rectangle(BAR_X + BAR_W * GREEN_FROM, 115, BAR_W * (GREEN_TO - GREEN_FROM), 26);
        green.setFill(Color.web("#4cd137", 0.45));
        fill = new Rectangle(BAR_X, 119, 0, 18);
        fill.setFill(Color.web("#ff9f43"));
        gauge = Ui.label("Ciśnienie: 0%", "fn-value");
        gauge.setLayoutX(BAR_X);
        gauge.setLayoutY(146);

        valve = Ui.button("🔥 OTWÓRZ ZAWÓR", this::toggleValve);
        valve.setPrefWidth(220);
        valve.setLayoutX(150);
        valve.setLayoutY(172);

        drain = Ui.button("💧 Opróżnij skropliny", this::succeed);
        drain.setPrefWidth(220);
        drain.setLayoutX(150);
        drain.setLayoutY(212);
        drain.setDisable(true);

        status.setText("Zawór zamknięty.");
        getChildren().addAll(ice, iceLbl, track, green, fill, gauge, valve, drain);
    }

    private boolean inGreen() { return pressure >= GREEN_FROM && pressure <= GREEN_TO; }

    private void toggleValve() {
        if (valveDone) return;
        if (!valveOpen) {
            valveOpen = true;
            valve.setText("✋ ZAMKNIJ ZAWÓR");
            status.setText("Ciśnienie rośnie… zamknij w zielonym polu.");
            Ui.setState(status, "fn-warn");
            return;
        }
        valveOpen = false;
        valve.setText("🔥 OTWÓRZ ZAWÓR");
        if (inGreen()) {
            valveDone = true;
            valve.setDisable(true);
            ice.setFill(Color.web("#7cc6e3", 0.35));
            drain.setDisable(false);
            status.setText("Lód stopniał! Opróżnij skropliny.");
            Ui.setState(status, "fn-good");
        } else {
            status.setText("Za niskie ciśnienie — lód nie puścił. Otwórz zawór ponownie.");
            miss();
            Ui.setState(status, "fn-bad");
        }
    }

    @Override
    protected void tick(double dt) {
        if (valveOpen) {
            pressure += dt * RISE_PER_SECOND;
            if (pressure >= 1.0) {
                pressure = 0.15;
                valveOpen = false;
                valve.setText("🔥 OTWÓRZ ZAWÓR");
                status.setText("Za wysokie ciśnienie — zawór bezpieczeństwa zrzucił parę. Jeszcze raz!");
                pl.chlodnia.view.audio.SoundManager.get().play(pl.chlodnia.view.audio.Sfx.STEAM);
                Ui.setState(status, "fn-bad");
            }
        } else if (!valveDone) {
            pressure = Math.max(0, pressure - dt * FALL_PER_SECOND);
        }
        fill.setWidth(BAR_W * pressure);
        fill.setFill(inGreen() ? Color.web("#4cd137") : pressure > GREEN_TO ? Color.web("#ff5e57") : Color.web("#ff9f43"));
        gauge.setText(String.format("Ciśnienie: %.0f%%%s", pressure * 100, valveOpen && inGreen() ? "   ◀ TERAZ ZAMKNIJ!" : ""));
    }
}

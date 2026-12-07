package pl.chlodnia.view.minigame;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.view.hud.Ui;

/** Kalibracja: ustaw korektę tak, by odczyt czujnika zgadzał się z termometrem wzorcowym (±0.2°C). */
public class SensorCalibrationGame extends MiniGame {

    private final double reference = Math.round((-25 + Math.random() * 30) * 10) / 10.0;
    private final double drift = (Math.random() < 0.5 ? -1 : 1) * (1.5 + Math.random() * 2.5);
    private Slider correction;
    private Label reading;

    public SensorCalibrationGame(MaintenanceTask task) { super(task); }

    @Override
    public String getInstructions() { return "Przesuń korektę, aż odczyt czujnika zrówna się z wzorcem (±0.2°C), i zatwierdź."; }

    @Override
    protected void build() {
        Label refLbl = Ui.label(String.format("WZORZEC PT100:  %.1f°C", reference), "fn-big");
        refLbl.setLayoutX(40);
        refLbl.setLayoutY(30);
        reading = Ui.label("", "fn-big");
        reading.setLayoutX(40);
        reading.setLayoutY(80);
        correction = new Slider(-5, 5, 0);
        correction.setLayoutX(40);
        correction.setLayoutY(150);
        correction.setPrefWidth(440);
        correction.setBlockIncrement(0.1);
        correction.valueProperty().addListener((o, a, v) -> updateReading());
        Label corrLbl = Ui.label("KOREKTA OFFSETU", "fn-muted");
        corrLbl.setLayoutX(40);
        corrLbl.setLayoutY(128);
        Button ok = Ui.button("✔ Zatwierdź kalibrację", () -> {
            if (Math.abs(currentReading() - reference) <= 0.2) succeed();
            else { miss(); status.setText(String.format("Rozbieżność %.1f°C — za duża.", currentReading() - reference)); }
        });
        ok.setLayoutX(170);
        ok.setLayoutY(195);
        Button minus = Ui.button("−0.1", () -> correction.setValue(correction.getValue() - 0.1));
        Button plus = Ui.button("+0.1", () -> correction.setValue(correction.getValue() + 0.1));
        minus.setLayoutX(40);
        minus.setLayoutY(195);
        plus.setLayoutX(420);
        plus.setLayoutY(195);
        updateReading();
        getChildren().addAll(refLbl, reading, corrLbl, correction, ok, minus, plus);
    }

    private double currentReading() { return reference + drift + correction.getValue(); }

    private void updateReading() {
        double r = currentReading();
        reading.setText(String.format("ODCZYT CZUJNIKA: %.1f°C", r));
        Ui.setState(reading, Math.abs(r - reference) <= 0.2 ? "fn-good" : "fn-warn");
    }
}

package pl.chlodnia.view.minigame;

import javafx.animation.PauseTransition;
import javafx.scene.control.Button;
import javafx.util.Duration;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.view.hud.Ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Śluza: zapamiętaj kolejność podświetlonych rygli i powtórz ją. */
public class AirlockSealGame extends MiniGame {

    private final List<Integer> sequence = new ArrayList<>();
    private final Button[] levers = new Button[4];
    private int pos;
    private boolean accepting;

    public AirlockSealGame(MaintenanceTask task) { super(task); }

    @Override
    public String getInstructions() { return "Zapamiętaj kolejność podświetlonych rygli i kliknij je w tej samej kolejności."; }

    @Override
    protected void build() {
        for (int i = 0; i < 4; i++) {
            int idx = i;
            levers[i] = Ui.button("RYGIEL " + (i + 1), () -> press(idx));
            levers[i].setPrefSize(100, 90);
            levers[i].setLayoutX(30 + i * 118);
            levers[i].setLayoutY(70);
            getChildren().add(levers[i]);
        }
        for (int i = 0; i < 4; i++) sequence.add(i);
        Collections.shuffle(sequence);
        playSequence();
    }

    private void playSequence() {
        accepting = false;
        pos = 0;
        status.setText("Patrz uważnie…");
        for (int i = 0; i < sequence.size(); i++) {
            int lever = sequence.get(i);
            PauseTransition on = new PauseTransition(Duration.millis(500 + i * 650));
            on.setOnFinished(e -> levers[lever].getStyleClass().add("fn-btn-active"));
            PauseTransition off = new PauseTransition(Duration.millis(950 + i * 650));
            off.setOnFinished(e -> levers[lever].getStyleClass().remove("fn-btn-active"));
            on.play();
            off.play();
        }
        PauseTransition ready = new PauseTransition(Duration.millis(950 + sequence.size() * 650));
        ready.setOnFinished(e -> {
            accepting = true;
            status.setText("Twoja kolej!");
        });
        ready.play();
    }

    private void press(int idx) {
        if (!accepting || isFinished()) return;
        if (sequence.get(pos) == idx) {
            pos++;
            levers[idx].getStyleClass().add("fn-btn-ice");
            if (pos == sequence.size()) succeed();
        } else {
            for (Button b : levers) b.getStyleClass().remove("fn-btn-ice");
            status.setText("Zła kolejność — od nowa.");
            miss();
            playSequence();
        }
    }
}

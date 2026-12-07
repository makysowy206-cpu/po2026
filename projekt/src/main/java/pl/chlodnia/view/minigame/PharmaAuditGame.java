package pl.chlodnia.view.minigame;

import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.GridPane;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.view.hud.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Audyt GDP: zaznacz wszystkie wpisy rejestratora spoza zakresu 2–8°C. */
public class PharmaAuditGame extends MiniGame {

    private final List<CheckBox> boxes = new ArrayList<>();
    private final List<Boolean> outOfRange = new ArrayList<>();

    public PharmaAuditGame(MaintenanceTask task) { super(task); }

    @Override
    public String getInstructions() { return "Zaznacz wszystkie odczyty rejestratora spoza normy 2–8°C i zatwierdź raport."; }

    @Override
    protected void build() {
        Random r = new Random();
        GridPane grid = new GridPane();
        grid.setHgap(26);
        grid.setVgap(8);
        grid.setLayoutX(30);
        grid.setLayoutY(20);
        int bad = 0;
        for (int i = 0; i < 10; i++) {
            boolean out = r.nextDouble() < 0.4;
            double temp = out ? (r.nextBoolean() ? 8.3 + r.nextDouble() * 4 : -1 + r.nextDouble() * 2.8)
                    : 2.2 + r.nextDouble() * 5.6;
            if (out) bad++;
            CheckBox cb = new CheckBox(String.format("%02d:%02d   %5.1f°C", 6 + i, r.nextInt(60), temp));
            cb.setStyle("-fx-text-fill: #d6dde3; -fx-font-family: 'Consolas'; -fx-font-size: 13px;");
            boxes.add(cb);
            outOfRange.add(out);
            grid.add(cb, i / 5, i % 5);
        }
        if (bad == 0) { // gwarantujemy co najmniej jeden wpis do wychwycenia
            outOfRange.set(0, true);
            boxes.get(0).setText(boxes.get(0).getText().replaceAll("-?\\d+[.,]\\d°C", "10,4°C"));
        }
        Button submit = Ui.button("📝 Zatwierdź raport", this::check);
        submit.setLayoutX(190);
        submit.setLayoutY(200);
        status.setText("Norma GDP: 2,0 – 8,0°C");
        getChildren().addAll(grid, submit);
    }

    private void check() {
        int wrong = 0;
        for (int i = 0; i < boxes.size(); i++) {
            if (boxes.get(i).isSelected() != outOfRange.get(i)) wrong++;
        }
        if (wrong == 0) succeed();
        else {
            miss();
            status.setText("Raport niezgodny: " + wrong + " błędnych pozycji.");
        }
    }
}

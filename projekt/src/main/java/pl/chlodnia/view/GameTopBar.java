package pl.chlodnia.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import pl.chlodnia.Main;
import pl.chlodnia.simulation.SimulationEngine;

/**
 * Górny pasek informacyjny (Top HUD Bar).
 * Prezentuje czas symulacji, dzień, budżet magazynu, status ogólny,
 * kontrolki prędkości oraz licznik aktywnych alarmów otwierający dziennik zdarzeń.
 */
public class GameTopBar extends HBox {

    private final Label dayLabel;
    private final Label clockLabel;
    private final Label budgetLabel;
    private final Label statusLabel;
    private final Button alarmsBtn;
    private SimulationEngine simulationEngine;
    private Runnable onOpenHistoryDialog;

    private Button pauseBtn;
    private Button speed1Btn;
    private Button speed2Btn;
    private Button speed5Btn;
    private Button speed10Btn;

    public GameTopBar(Main app) {
        setAlignment(Pos.CENTER_LEFT);
        setPadding(new Insets(8, 16, 8, 16));
        setSpacing(12);
        setStyle("-fx-background-color: #0b1017; -fx-border-color: #1b2f44; -fx-border-width: 0 0 2px 0;");

        Label logoLabel = new Label("❄ KRIO-SYS // HUB-01");
        logoLabel.setStyle("-fx-text-fill: #00f0ff; -fx-font-size: 14px; -fx-font-weight: bold; -fx-letter-spacing: 1px;");

        dayLabel = new Label("DZIEŃ: 1");
        dayLabel.setStyle("-fx-text-fill: #e0f2fe; -fx-font-weight: bold; -fx-background-color: #16263b; -fx-padding: 3 8; -fx-border-color: #00f0ff; -fx-border-width: 1;");

        clockLabel = new Label("08:00:00");
        clockLabel.setStyle("-fx-text-fill: #00e5a3; -fx-font-family: 'Consolas', monospace; -fx-font-size: 13px; -fx-font-weight: bold;");

        HBox speedControls = createSpeedControls();

        budgetLabel = new Label("BUDŻET: 45 000 PLN");
        budgetLabel.setStyle("-fx-text-fill: #f1c40f; -fx-font-weight: bold; -fx-font-size: 12px;");

        statusLabel = new Label("SYSTEM STABILNY");
        statusLabel.getStyleClass().add("status-badge-ok");

        // Przycisk licznika aktywnych alarmów
        alarmsBtn = new Button("🔔 ALARMY: 0");
        alarmsBtn.getStyleClass().add("pixel-btn");
        alarmsBtn.setStyle("-fx-background-color: #132233; -fx-text-fill: #7fe8ff; -fx-font-size: 11px; -fx-padding: 4 10; -fx-border-color: #00f0ff; -fx-border-width: 1; -fx-cursor: hand;");
        alarmsBtn.setOnAction(e -> {
            if (onOpenHistoryDialog != null) {
                onOpenHistoryDialog.run();
            }
        });

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button menuBtn = new Button("⮌ MENU");
        menuBtn.getStyleClass().add("pixel-btn");
        menuBtn.setOnAction(e -> app.showMainMenu());

        getChildren().addAll(logoLabel, dayLabel, clockLabel, speedControls, budgetLabel, statusLabel, alarmsBtn, spacer, menuBtn);
    }

    private HBox createSpeedControls() {
        HBox box = new HBox(4);
        box.setAlignment(Pos.CENTER_LEFT);

        pauseBtn = createSpeedBtn("⏸", 0.0);
        speed1Btn = createSpeedBtn("1x", 1.0);
        speed2Btn = createSpeedBtn("2x", 2.0);
        speed5Btn = createSpeedBtn("5x", 5.0);
        speed10Btn = createSpeedBtn("10x", 10.0);

        highlightActiveSpeedBtn(speed1Btn);

        box.getChildren().addAll(pauseBtn, speed1Btn, speed2Btn, speed5Btn, speed10Btn);
        return box;
    }

    private Button createSpeedBtn(String text, double speed) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: #132233; -fx-text-fill: #7fe8ff; -fx-font-family: 'Consolas'; -fx-font-size: 11px; -fx-padding: 4 8; -fx-border-color: #1e334a; -fx-border-width: 1; -fx-cursor: hand;");
        btn.setOnAction(e -> {
            if (simulationEngine != null) {
                simulationEngine.setSpeedMultiplier(speed);
                highlightActiveSpeedBtn(btn);
            }
        });
        return btn;
    }

    private void highlightActiveSpeedBtn(Button active) {
        Button[] btns = {pauseBtn, speed1Btn, speed2Btn, speed5Btn, speed10Btn};
        for (Button b : btns) {
            if (b != null) {
                if (b == active) {
                    b.setStyle("-fx-background-color: #00f0ff; -fx-text-fill: #0b1017; -fx-font-family: 'Consolas'; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 4 8; -fx-border-color: #ffffff; -fx-border-width: 1;");
                } else {
                    b.setStyle("-fx-background-color: #132233; -fx-text-fill: #7fe8ff; -fx-font-family: 'Consolas'; -fx-font-size: 11px; -fx-padding: 4 8; -fx-border-color: #1e334a; -fx-border-width: 1;");
                }
            }
        }
    }

    public void setSimulationEngine(SimulationEngine simulationEngine) {
        this.simulationEngine = simulationEngine;
    }

    public void setOnOpenHistoryDialog(Runnable onOpenHistoryDialog) {
        this.onOpenHistoryDialog = onOpenHistoryDialog;
    }

    public void updateClock(int day, String timeStr) {
        dayLabel.setText("DZIEŃ: " + day);
        clockLabel.setText(timeStr);
        if (simulationEngine != null) {
            budgetLabel.setText(String.format("BUDŻET: %,.0f PLN", simulationEngine.getBudget()));
            updateActiveAlarmsBadge(simulationEngine.getEventHistoryService().getActiveAlarmCount());
        }
    }

    public void updateActiveAlarmsBadge(int count) {
        alarmsBtn.setText(String.format("🔔 ALARMY: %d", count));
        if (count > 0) {
            alarmsBtn.setStyle("-fx-background-color: #ff3860; -fx-text-fill: #ffffff; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 4 10; -fx-border-color: #ffffff; -fx-border-width: 1; -fx-cursor: hand;");
        } else {
            alarmsBtn.setStyle("-fx-background-color: #132233; -fx-text-fill: #7fe8ff; -fx-font-size: 11px; -fx-padding: 4 10; -fx-border-color: #00f0ff; -fx-border-width: 1; -fx-cursor: hand;");
        }
    }

    public void updateWarehouseOverallStatus(boolean anyCritical, boolean anyWarning) {
        statusLabel.getStyleClass().clear();
        if (anyCritical) {
            statusLabel.setText("ALARM KRYTYCZNY!");
            statusLabel.getStyleClass().add("status-badge-critical");
        } else if (anyWarning) {
            statusLabel.setText("OSTRZEŻENIE");
            statusLabel.getStyleClass().add("status-badge-warning");
        } else {
            statusLabel.setText("SYSTEM STABILNY");
            statusLabel.getStyleClass().add("status-badge-ok");
        }
    }
}

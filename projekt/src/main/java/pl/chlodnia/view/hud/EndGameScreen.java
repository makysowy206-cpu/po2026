package pl.chlodnia.view.hud;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pl.chlodnia.simulation.SimulationEngine;

/** Ekran zwycięstwa/porażki z podsumowaniem rozgrywki. */
public class EndGameScreen extends StackPane {

    public EndGameScreen(SimulationEngine engine, boolean victory, String message, Runnable onMenu, Runnable onRestart) {
        setStyle("-fx-background-color: rgba(4,6,10,0.82);");
        VBox box = new VBox(12);
        box.setAlignment(Pos.CENTER);
        box.setMaxWidth(560);
        box.setMaxHeight(USE_PREF_SIZE);
        box.setPadding(new Insets(26));
        box.getStyleClass().add("fn-panel");

        Label title = Ui.label(victory ? "CHŁODNIA PRZETRWAŁA" : "UPADEK CHŁODNI", "fn-big");
        title.setStyle("-fx-font-size: 30px; -fx-text-fill: " + (victory ? "#7fe9ff" : "#ff5e57") + ";");
        Label msg = Ui.label(message, "fn-label");
        msg.setWrapText(true);

        GridPane stats = new GridPane();
        stats.setHgap(24);
        stats.setVgap(6);
        stats.addRow(0, Ui.label("Przetrwane dni", "fn-label"), Ui.label(String.valueOf(engine.getCurrentDay() - (victory ? 1 : 0)), "fn-value"));
        stats.addRow(1, Ui.label("Zaufanie", "fn-label"), Ui.label(String.format("%.0f%%", engine.getStabilityModel().getTrustLevel()), "fn-value"));
        stats.addRow(2, Ui.label("Kryzys", "fn-label"), Ui.label(String.format("%.0f%%", engine.getStabilityModel().getCrisisLevel()), "fn-value"));
        stats.addRow(3, Ui.label("Budżet", "fn-label"), Ui.label(String.format("%,.0f PLN", engine.getBudget()), "fn-value"));
        stats.addRow(4, Ui.label("Wykonane taski", "fn-label"), Ui.label(String.valueOf(engine.getTasksCompleted()), "fn-value"));
        stats.addRow(5, Ui.label("Budynki", "fn-label"), Ui.label(String.valueOf(engine.getMap().getBuildings().size()), "fn-value"));
        stats.addRow(6, Ui.label("Zużyta energia", "fn-label"), Ui.label(String.format("%,.0f kWh", engine.getEnergyKwh()), "fn-value"));

        HBox buttons = new HBox(10, Ui.button("↻ Zagraj ponownie", onRestart), Ui.button("☰ Menu główne", onMenu));
        buttons.setAlignment(Pos.CENTER);
        box.getChildren().addAll(title, msg, Ui.separator(), stats, buttons);
        getChildren().add(box);
    }
}

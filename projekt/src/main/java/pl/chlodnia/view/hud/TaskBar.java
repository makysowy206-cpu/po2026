package pl.chlodnia.view.hud;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pl.chlodnia.model.StorageZone;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.simulation.SimulationEngine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Dolny pasek: przyciski narzędzi i lista otwartych tasków (klik = przejście do obiektu). */
public class TaskBar extends HBox {

    private final SimulationEngine engine;
    private final HudActions actions;
    private final HBox chips = new HBox(6);
    private final Map<MaintenanceTask, ProgressBar> bars = new HashMap<>();
    private final Label hoverLbl = Ui.label("", "fn-label");
    private final Label emptyLbl = Ui.label("Brak usterek — chłodnia pracuje stabilnie.", "fn-good");
    private List<MaintenanceTask> shown = new ArrayList<>();

    public TaskBar(SimulationEngine engine, HudActions actions) {
        super(10);
        this.engine = engine;
        this.actions = actions;
        setPadding(new Insets(8));
        setAlignment(Pos.BOTTOM_LEFT);
        setPickOnBounds(false);

        VBox tools = new VBox(4,
                Ui.button("📜 Księga Dyrektyw [B]", actions::openDirectiveBook),
                Ui.button("📋 Historia zdarzeń", actions::openHistory),
                Ui.button("🌡 Mapa ciepła [H]", actions::toggleHeatmap),
                Ui.button("❓ Samouczek", actions::openTutorial),
                soundButton(actions));
        tools.getStyleClass().add("fn-panel");
        tools.getChildren().forEach(n -> ((javafx.scene.control.Button) n).setMaxWidth(Double.MAX_VALUE));

        ScrollPane scroll = new ScrollPane(chips);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setFitToHeight(true);
        scroll.setPrefHeight(84);
        VBox taskPanel = new VBox(4, new HBox(10, Ui.label("TASKI SERWISOWE", "fn-title"), hoverLbl), scroll);
        taskPanel.getStyleClass().add("fn-panel");
        HBox.setHgrow(taskPanel, javafx.scene.layout.Priority.ALWAYS);
        taskPanel.setMaxHeight(USE_PREF_SIZE);
        getChildren().addAll(tools, taskPanel);
    }

    private static javafx.scene.control.Button soundButton(HudActions actions) {
        javafx.scene.control.Button b = Ui.button("🔊 Dźwięk [M]", () -> {});
        b.setOnAction(e -> b.setText(actions.toggleSound() ? "🔇 Dźwięk [M]" : "🔊 Dźwięk [M]"));
        return b;
    }

    public void setHoverText(String text) {
        hoverLbl.setText(text == null ? "" : text);
    }

    public void refresh() {
        List<MaintenanceTask> tasks = new ArrayList<>();
        for (MaintenanceTask t : engine.getCrewManager().getActiveTasks()) if (t.isOpen()) tasks.add(t);
        if (!tasks.equals(shown)) {
            shown = tasks;
            chips.getChildren().clear();
            bars.clear();
            if (tasks.isEmpty()) chips.getChildren().add(emptyLbl);
            for (MaintenanceTask t : tasks) {
                StorageZone z = engine.getMap().getZoneById(t.getZoneId());
                String where = t.getTargetObjectId().equals(engine.getMap().getFrostCore().getId()) ? "Rdzeń"
                        : z != null ? z.getId().getDisplayName() : "";
                ProgressBar pb = Ui.bar("fn-bar-task", 150);
                bars.put(t, pb);
                VBox chip = new VBox(2, Ui.label(t.getType().getIcon() + " " + t.getType().getLabel(), "fn-value"),
                        Ui.label(where, "fn-muted"), pb);
                chip.getStyleClass().add("fn-card");
                chip.setMinWidth(170);
                chip.setStyle("-fx-cursor: hand;");
                chip.setOnMouseClicked(e -> actions.select(t));
                chips.getChildren().add(chip);
            }
        }
        for (Map.Entry<MaintenanceTask, ProgressBar> e : bars.entrySet()) {
            e.getValue().setProgress(e.getKey().getProgress());
        }
    }
}

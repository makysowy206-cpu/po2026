package pl.chlodnia.view.hud;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pl.chlodnia.model.FrostCore;
import pl.chlodnia.simulation.SimulationEngine;

/** Panel sterowania Rdzeniem: poziom mocy, Overdrive, stres i czynnik chłodniczy. */
public class CorePanel extends VBox {

    private final SimulationEngine engine;
    private final FrostCore core;
    private final Label statusLbl = Ui.label("", "fn-value");
    private final Button[] levelBtns = new Button[FrostCore.MAX_POWER_LEVEL + 1];
    private final Button overdriveBtn;
    private final ProgressBar stressBar = Ui.bar("fn-bar-stress", 180);
    private final ProgressBar refrBar = Ui.bar("fn-bar-refr", 180);
    private final Label stressLbl = Ui.label("", "fn-value");
    private final Label refrLbl = Ui.label("", "fn-value");
    private final Label outputLbl = Ui.label("", "fn-label");
    private final Label priorityLbl = Ui.label("", "fn-muted");
    private final Label feedbackLbl = Ui.label("", "fn-warn");

    public CorePanel(SimulationEngine engine) {
        super(6);
        this.engine = engine;
        this.core = engine.getMap().getFrostCore();
        getStyleClass().add("fn-panel");
        setMaxWidth(230);
        setMaxHeight(USE_PREF_SIZE);

        HBox levels = new HBox(3);
        levels.setAlignment(Pos.CENTER);
        for (int i = 0; i <= FrostCore.MAX_POWER_LEVEL; i++) {
            int lvl = i;
            levelBtns[i] = Ui.button(String.valueOf(i), () -> {
                if (!core.setPowerLevel(lvl)) {
                    feedbackLbl.setText(core.isShutdown() ? "Rdzeń się schładza — rozruch zablokowany."
                            : "Limit mocy: " + core.getPowerCap() + " (dyrektywa).");
                } else {
                    feedbackLbl.setText("");
                }
            });
            levelBtns[i].setMinWidth(30);
            levels.getChildren().add(levelBtns[i]);
        }
        overdriveBtn = Ui.button("🔥 OVERDRIVE", core::toggleOverdrive);
        overdriveBtn.getStyleClass().add("fn-btn-danger");
        overdriveBtn.setMaxWidth(Double.MAX_VALUE);
        feedbackLbl.setWrapText(true);

        getChildren().addAll(
                Ui.label("✳ RDZEŃ FROSTNET", "fn-title"), statusLbl, Ui.separator(),
                Ui.label("POZIOM MOCY", "fn-muted"), levels, overdriveBtn,
                new HBox(6, Ui.label("Stres rdzenia", "fn-label"), Ui.grow(), stressLbl), stressBar,
                new HBox(6, Ui.label("Czynnik chłodniczy", "fn-label"), Ui.grow(), refrLbl), refrBar,
                outputLbl, priorityLbl, feedbackLbl);
    }

    public void refresh() {
        statusLbl.setText(core.getStatusDescription());
        Ui.setState(statusLbl, core.isShutdown() || core.getCoreStress() >= FrostCore.WARNING_STRESS ? "fn-bad"
                : core.isOverdriveActive() ? "fn-warn" : "fn-good");
        for (int i = 0; i < levelBtns.length; i++) {
            levelBtns[i].getStyleClass().remove("fn-btn-active");
            if (core.getPowerLevel() == i) levelBtns[i].getStyleClass().add("fn-btn-active");
            levelBtns[i].setDisable(i > core.getPowerCap());
        }
        overdriveBtn.getStyleClass().remove("fn-btn-active");
        if (core.isOverdriveActive()) overdriveBtn.getStyleClass().add("fn-btn-active");
        overdriveBtn.setText(core.isOverdriveActive() ? "🔥 OVERDRIVE: WŁ." : "🔥 OVERDRIVE");

        stressBar.setProgress(core.getCoreStress() / 100.0);
        stressLbl.setText(String.format("%.0f%%", core.getCoreStress()));
        Ui.setState(stressLbl, core.getCoreStress() >= FrostCore.WARNING_STRESS ? "fn-bad" : "fn-value");
        refrBar.setProgress(core.getRefrigerantPercent() / 100.0);
        refrLbl.setText(String.format("%.0f%%", core.getRefrigerantPercent()));
        outputLbl.setText(String.format("Chłód: %.1f kW  •  Pobór: %.1f kW", core.getCoolingOutputKw(), core.getEnergyConsumptionKw()));
        priorityLbl.setText(engine.getPriorityZone() != null
                ? "Priorytet: " + engine.getPriorityZone().getDisplayName() : "Rozdział chłodu: wg potrzeb stref");
    }
}

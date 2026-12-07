package pl.chlodnia.view.hud;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pl.chlodnia.model.*;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.simulation.SimulationEngine;

import java.util.ArrayList;
import java.util.List;

/**
 * Panel inspektora po prawej: szczegóły zaznaczonej strefy, budynku, Rdzenia
 * albo menu budowy dla wolnego sektora. Akcje tasków: mini-gra albo technik.
 */
public class InspectorPanel extends VBox {

    private final SimulationEngine engine;
    private final HudActions actions;
    private final VBox content = new VBox(6);
    private final List<Runnable> updaters = new ArrayList<>();
    private Object target;
    private String structure = "";

    public InspectorPanel(SimulationEngine engine, HudActions actions) {
        this.engine = engine;
        this.actions = actions;
        getStyleClass().add("fn-panel");
        setPrefWidth(300);
        setMaxWidth(300);
        setMaxHeight(USE_PREF_SIZE);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMaxHeight(520);
        scroll.setPrefViewportHeight(480);
        getChildren().add(scroll);
        show(null);
    }

    public void show(Object target) {
        this.target = target;
        structure = structureKey();
        rebuild();
    }

    public Object getTarget() { return target; }

    /** Odświeżenie wartości; przebudowa, gdy zmieniła się struktura (np. nowe taski). */
    public void refresh() {
        String key = structureKey();
        if (!key.equals(structure)) {
            structure = key;
            rebuild();
        }
        for (Runnable r : updaters) r.run();
    }

    private String structureKey() {
        StringBuilder sb = new StringBuilder(String.valueOf(System.identityHashCode(target)));
        for (MaintenanceTask t : tasksForTarget()) sb.append(t.getId()).append(t.isAssignedToCrew());
        if (target instanceof RingSector) sb.append(((RingSector) target).isEmpty());
        if (target instanceof StorageZone) sb.append(((StorageZone) target).getCoolingUnits().size());
        return sb.toString();
    }

    private List<MaintenanceTask> tasksForTarget() {
        List<MaintenanceTask> list = new ArrayList<>();
        for (MaintenanceTask t : engine.getCrewManager().getActiveTasks()) {
            if (!t.isOpen()) continue;
            boolean core = t.getTargetObjectId().equals(engine.getMap().getFrostCore().getId());
            if (target instanceof StorageZone && !core && t.getZoneId() == ((StorageZone) target).getId()) list.add(t);
            if (target instanceof FrostCore && core) list.add(t);
        }
        return list;
    }

    private void rebuild() {
        content.getChildren().clear();
        updaters.clear();
        if (target instanceof StorageZone) buildZone((StorageZone) target);
        else if (target instanceof FrostCore) buildCore();
        else if (target instanceof RingSector && ((RingSector) target).isEmpty()) buildConstruction((RingSector) target);
        else if (target instanceof Building) buildBuilding((Building) target);
        else buildEmpty();
    }

    private void buildEmpty() {
        Label hint = Ui.label("Kliknij strefę, budynek, Rdzeń albo wolny sektor (z palikami), aby zobaczyć szczegóły i akcje.", "fn-muted");
        hint.setWrapText(true);
        content.getChildren().addAll(Ui.label("INSPEKTOR", "fn-title"), hint);
    }

    private void buildZone(StorageZone z) {
        Label temp = Ui.label("", "fn-big");
        Label status = Ui.label("", "fn-value");
        Label hum = Ui.label("", "fn-label");
        updaters.add(() -> {
            temp.setText(String.format("%.1f°C", z.getCurrentTemp()));
            status.setText(z.getStatus().getLabel());
            Ui.setState(status, z.getStatus() == ZoneStatus.NORMAL ? "fn-good" : z.getStatus() == ZoneStatus.WARNING ? "fn-warn" : "fn-bad");
            hum.setText(String.format("Wilgotność %.0f%%  •  norma %.0f…%.0f°C", z.getHumidity(), z.getMinAllowedTemp(), z.getMaxAllowedTemp()));
        });

        Label target = Ui.label("", "fn-value");
        updaters.add(() -> target.setText(String.format("%.1f°C", z.getTargetTemp())));
        HBox thermostat = new HBox(6, Ui.label("Nastawa", "fn-label"), Ui.grow(),
                Ui.button("−", () -> setTarget(z, -0.5)), target, Ui.button("+", () -> setTarget(z, 0.5)));
        thermostat.setAlignment(Pos.CENTER_LEFT);

        content.getChildren().addAll(Ui.label(z.getId().getIcon() + " " + z.getName(), "fn-title"),
                Ui.label("Pierścień " + z.getRingIndex() + "  •  izolacja " + Math.round(z.getInsulationFactor() * 100) + "%", "fn-muted"),
                new HBox(10, temp, status), hum, thermostat, Ui.separator());

        addTasks();

        content.getChildren().add(Ui.label("URZĄDZENIA", "fn-muted"));
        for (CoolingUnit u : z.getCoolingUnits()) {
            Label l = Ui.label("", "fn-label");
            updaters.add(() -> l.setText(String.format("❄ %s — %.1f kW, szron %.0f%%", u.getName(), u.getEffectiveCoolingPower(), u.getFrostLevel())));
            l.setWrapText(true);
            content.getChildren().add(l);
        }
        for (Door d : z.getDoors()) {
            Button b = Ui.button("", d::toggleOpen);
            updaters.add(() -> b.setText(d.isOpen() ? "🚪 " + d.getName() + ": OTWARTA — zamknij" : "🚪 " + d.getName() + ": zamknięta — otwórz"));
            b.setMaxWidth(Double.MAX_VALUE);
            content.getChildren().add(b);
        }
        for (TechnicalWindow w : z.getWindows()) {
            Label l = Ui.label("", "fn-label");
            updaters.add(() -> {
                l.setText("▦ Okno techniczne: " + (w.isSealed() ? "szczelne" : "ROZSZCZELNIONE"));
                Ui.setState(l, w.isSealed() ? "fn-good" : "fn-bad");
            });
            content.getChildren().add(l);
        }
        content.getChildren().addAll(Ui.separator(), Ui.label("TOWAR", "fn-muted"));
        for (Product p : z.getProducts()) {
            Label l = Ui.label("", "fn-label");
            l.setWrapText(true);
            updaters.add(() -> {
                l.setText(String.format("• %s — %.0f%% (%s)", p.getName(), p.getQuality(), p.getStatus().name()));
                Ui.setState(l, p.getQuality() > 80 ? "fn-value" : p.getQuality() > 50 ? "fn-warn" : "fn-bad");
            });
            content.getChildren().add(l);
        }
    }

    private void setTarget(StorageZone z, double delta) {
        double t = Math.max(z.getMinAllowedTemp(), Math.min(z.getMaxAllowedTemp(), z.getTargetTemp() + delta));
        z.setTargetTemp(t);
        for (CoolingUnit u : z.getCoolingUnits()) u.setTargetTemp(t);
    }

    private void addTasks() {
        List<MaintenanceTask> tasks = tasksForTarget();
        if (tasks.isEmpty()) return;
        content.getChildren().add(Ui.label("⚠ USTERKI DO NAPRAWY", "fn-warn"));
        for (MaintenanceTask t : tasks) {
            Label title = Ui.label(t.getType().getIcon() + " " + t.getType().getLabel(), "fn-value");
            Label desc = Ui.label(t.getDescription(), "fn-muted");
            desc.setWrapText(true);
            ProgressBar progress = Ui.bar("fn-bar-task", 260);
            updaters.add(() -> progress.setProgress(t.getProgress()));
            Button manual = Ui.button("🛠 Napraw ręcznie", () -> actions.openMiniGame(t));
            manual.getStyleClass().add("fn-btn-ice");
            Button crew = Ui.button("👷 Wyślij technika", () -> engine.assignCrewToTask(t));
            updaters.add(() -> {
                crew.setDisable(t.isAssignedToCrew() || engine.getCrewManager().getAvailableTechnicians() == 0);
                crew.setText(t.isAssignedToCrew() ? "👷 Technik pracuje…" : "👷 Wyślij technika");
            });
            VBox card = new VBox(4, title, desc, progress, new HBox(6, manual, crew));
            card.getStyleClass().add("fn-card");
            content.getChildren().add(card);
        }
        content.getChildren().add(Ui.separator());
    }

    private void buildCore() {
        FrostCore core = engine.getMap().getFrostCore();
        Label details = Ui.label("", "fn-label");
        details.setWrapText(true);
        updaters.add(() -> details.setText(core.getDetails()));
        Label hint = Ui.label("Moc i Overdrive ustawiasz w panelu Rdzenia po lewej.", "fn-muted");
        hint.setWrapText(true);
        content.getChildren().addAll(Ui.label("✳ RDZEŃ FROSTNET", "fn-title"), details, hint, Ui.separator());
        addTasks();
    }

    private void buildBuilding(Building b) {
        Label details = Ui.label(b.getDetails(), "fn-label");
        details.setWrapText(true);
        content.getChildren().addAll(Ui.label(b.getType().getIcon() + " " + b.getName(), "fn-title"), details);
    }

    private void buildConstruction(RingSector s) {
        content.getChildren().addAll(Ui.label("🏗 WOLNY SEKTOR", "fn-title"),
                Ui.label(s.toString(), "fn-muted"), Ui.separator());
        for (BuildingType type : BuildingType.values()) {
            Label desc = Ui.label(type.getDescription(), "fn-muted");
            desc.setWrapText(true);
            Label reason = Ui.label("", "fn-bad");
            reason.setWrapText(true);
            Button build = Ui.button(type.getIcon() + " Zbuduj — " + String.format("%,.0f PLN", type.getCostPln()), () -> {
                Building b = engine.constructBuilding(s, type);
                if (b != null) actions.select(s.getZone() != null ? s.getZone() : b);
            });
            build.setMaxWidth(Double.MAX_VALUE);
            updaters.add(() -> {
                String r = engine.checkCanBuild(s, type);
                build.setDisable(r != null);
                reason.setText(r == null ? "" : r);
            });
            VBox card = new VBox(4, Ui.label(type.getLabel(), "fn-value"), desc, build, reason);
            card.getStyleClass().add("fn-card");
            content.getChildren().add(card);
        }
    }

    /** Zaznaczony obiekt jako węzeł (dla testów/podglądu). */
    public Node getContent() { return content; }
}

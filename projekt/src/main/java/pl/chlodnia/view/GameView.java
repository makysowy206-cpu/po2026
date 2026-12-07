package pl.chlodnia.view;

import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import pl.chlodnia.Main;
import pl.chlodnia.model.Building;
import pl.chlodnia.model.FrostCore;
import pl.chlodnia.model.MapObject;
import pl.chlodnia.model.RingSector;
import pl.chlodnia.model.StorageZone;
import pl.chlodnia.model.WarehouseEvent;
import pl.chlodnia.model.WarehouseMap;
import pl.chlodnia.service.EventHistoryService;
import pl.chlodnia.simulation.GameModeStrategy;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.simulation.SimulationEngine;
import pl.chlodnia.simulation.SimulationListener;
import pl.chlodnia.view.audio.Sfx;
import pl.chlodnia.view.audio.SoundManager;
import pl.chlodnia.view.hud.CorePanel;
import pl.chlodnia.view.hud.DirectiveBookDialog;
import pl.chlodnia.view.hud.EndGameScreen;
import pl.chlodnia.view.hud.HudActions;
import pl.chlodnia.view.hud.InspectorPanel;
import pl.chlodnia.view.hud.TaskBar;
import pl.chlodnia.view.hud.TopHud;
import pl.chlodnia.view.hud.TutorialOverlay;
import pl.chlodnia.view.minigame.MiniGameDialog;
import pl.chlodnia.view.minigame.MiniGameFactory;
import pl.chlodnia.view.world.WorldScene;

/**
 * Ekran rozgrywki: scena 3D z pierścieniami chłodni + nakładka HUD.
 * Warstwy (StackPane): świat 3D → HUD (BorderPane) → toasty → okna (mini-gra, Księga, historia, samouczek, koniec gry).
 */
public class GameView extends StackPane implements HudActions {

    private static final double HUD_REFRESH_SECONDS = 0.2;
    /** Goły start: tylko Rdzeń, rampa, jeden technik i budżet na pierwsze komory. */
    private static final double STARTING_BUDGET = 20000.0;
    private static final int STARTING_TECHNICIANS = 1;

    private final Main app;
    private final GameModeStrategy mode;
    private final WarehouseMap map;
    private final EventHistoryService history;
    private final SimulationEngine engine;
    private final WorldScene world;

    private final TopHud topHud;
    private final CorePanel corePanel;
    private final InspectorPanel inspector;
    private final TaskBar taskBar;
    private final NotificationToastPanel toasts;
    private final StackPane overlays = new StackPane();

    private Node activeDialog;
    private MiniGameDialog activeMiniGame;
    private DirectiveBookDialog directiveDialog;
    private EventHistoryDialog historyDialog;
    private boolean pausedByDialog;
    private Object selection;
    private AnimationTimer loop;
    private double hudAccumulator;
    private final SoundManager sound = SoundManager.get();
    private long lastAlarmSoundMs;

    public GameView(Main app, GameModeStrategy mode, boolean showTutorial) {
        this.app = app;
        this.mode = mode;
        this.map = WarehouseMap.bareStart();
        this.history = new EventHistoryService();
        this.engine = new SimulationEngine(map, history, mode, System.nanoTime());
        engine.configureStart(STARTING_BUDGET, STARTING_TECHNICIANS);
        this.world = new WorldScene(engine);

        topHud = new TopHud(engine);
        corePanel = new CorePanel(engine);
        inspector = new InspectorPanel(engine, this);
        taskBar = new TaskBar(engine, this);
        toasts = new NotificationToastPanel(this::navigateTo);

        world.bindSize(widthProperty(), heightProperty());
        world.setOnSelect(this::select);
        world.setOnHover(o -> taskBar.setHoverText(describe(o)));

        BorderPane hud = new BorderPane();
        hud.setPickOnBounds(false);
        hud.setTop(topHud);
        hud.setLeft(corePanel);
        hud.setRight(inspector);
        hud.setBottom(taskBar);
        BorderPane.setMargin(corePanel, new Insets(10));
        BorderPane.setMargin(inspector, new Insets(10));
        BorderPane.setAlignment(corePanel, Pos.TOP_LEFT);
        BorderPane.setAlignment(inspector, Pos.TOP_RIGHT);
        inspector.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        corePanel.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);

        toasts.setPickOnBounds(false);
        toasts.setMaxSize(StackPane.USE_PREF_SIZE, StackPane.USE_PREF_SIZE);
        StackPane.setAlignment(toasts, Pos.TOP_CENTER);
        StackPane.setMargin(toasts, new Insets(175, 0, 0, 0));
        overlays.setPickOnBounds(false);

        getChildren().addAll(world.getSubScene(), hud, toasts, overlays);
        setStyle("-fx-background-color: #06080b;");

        attachListener();
        setFocusTraversable(true);
        addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        // każdy przycisk HUD "klika"
        addEventHandler(javafx.event.ActionEvent.ACTION, e -> sound.play(Sfx.CLICK));

        engine.start();
        startLoop();
        if (showTutorial) openTutorial();
        sceneProperty().addListener((o, a, s) -> { if (s != null) requestFocus(); });
    }

    // ------------------------------------------------------------------ pętla

    private void startLoop() {
        loop = new AnimationTimer() {
            private long last = -1;
            @Override
            public void handle(long now) {
                double dt = last < 0 ? 0 : Math.min(0.1, (now - last) / 1e9);
                last = now;
                world.update(dt);
                hudAccumulator += dt;
                if (hudAccumulator >= HUD_REFRESH_SECONDS) {
                    hudAccumulator = 0;
                    refreshHud();
                }
            }
        };
        loop.start();
    }

    private void refreshHud() {
        topHud.refresh();
        corePanel.refresh();
        inspector.refresh();
        taskBar.refresh();
        if (directiveDialog != null) directiveDialog.refresh();
        FrostCore core = map.getFrostCore();
        sound.setMachineIntensity(core.isShutdown() ? 0 : core.getPowerLevel() / 5.0 * 0.8 + (core.isOverdriveActive() ? 0.2 : 0));
    }

    private void attachListener() {
        engine.addListener(new SimulationListener() {
            // HUD odświeża się sam w pętli animacji — te zdarzenia nie wymagają reakcji
            @Override public void onClockTick(int day, String timeStr) {}
            @Override public void onStateUpdated() {}
            @Override public void onAlarmRaised(StorageZone zone, String title, String message, boolean isCritical) {
                long now = System.currentTimeMillis();
                if (isCritical && now - lastAlarmSoundMs > 6000) {
                    lastAlarmSoundMs = now;
                    sound.play(Sfx.ALARM);
                }
            }

            @Override
            public void onTaskCreated(MaintenanceTask task) { sound.play(Sfx.PING); }

            @Override
            public void onTaskCompleted(MaintenanceTask task, boolean manual) {
                sound.play(manual ? Sfx.CHIME : Sfx.STEAM);
            }

            @Override
            public void onNewDay(int day, double revenue) { sound.play(Sfx.NEW_DAY); }
            @Override public void onAlarmResolved(StorageZone zone, String message) {}

            @Override
            public void onEventGenerated(WarehouseEvent event) {
                toasts.showNotification(event);
                if (historyDialog != null) historyDialog.refreshEventsList();
            }

            @Override
            public void onBuildingConstructed(Building building) {
                sound.play(Sfx.BUILD);
                world.rebuildSectors();
                select(building.getSector().getZone() != null ? building.getSector().getZone() : building);
            }

            @Override
            public void onGameOver(boolean victory, String message) {
                sound.play(victory ? Sfx.VICTORY : Sfx.DEFEAT);
                closeDialog();
                showDialog(new EndGameScreen(engine, victory, message, app::showMainMenu,
                        () -> app.startGame(freshCopy(mode), false)), false);
            }
        });
    }

    // ------------------------------------------------------------------ HudActions

    @Override
    public void select(Object target) {
        if (target instanceof MaintenanceTask) {
            MaintenanceTask t = (MaintenanceTask) target;
            target = t.getTargetObjectId().equals(map.getFrostCore().getId())
                    ? map.getFrostCore() : map.getZoneById(t.getZoneId());
            world.focusOn(target);
        }
        selection = target;
        world.setSelection(target);
        inspector.show(target);
    }

    @Override
    public void openMiniGame(MaintenanceTask task) {
        if (!task.isOpen()) return;
        activeMiniGame = new MiniGameDialog(MiniGameFactory.create(task),
                () -> engine.resolveTaskManually(task), this::closeDialog);
        showDialog(activeMiniGame, true);
    }

    @Override
    public void openDirectiveBook() {
        if (activeDialog == directiveDialog && directiveDialog != null) { closeDialog(); return; }
        directiveDialog = new DirectiveBookDialog(engine, this::closeDialog);
        showDialog(directiveDialog, false);
    }

    @Override
    public void openHistory() {
        if (activeDialog == historyDialog && historyDialog != null) { closeDialog(); return; }
        historyDialog = new EventHistoryDialog(history, e -> { closeDialog(); navigateTo(e); }, this::closeDialog);
        historyDialog.setMaxSize(720, 520);
        showDialog(historyDialog, false);
    }

    @Override
    public void toggleHeatmap() { world.toggleHeatmap(); }

    @Override
    public boolean toggleSound() { return sound.toggleMute(); }

    @Override
    public void openTutorial() {
        showDialog(new TutorialOverlay(this::closeDialog), true);
    }

    // ------------------------------------------------------------------ okna

    private void showDialog(Node dialog, boolean pauseGame) {
        closeDialog();
        activeDialog = dialog;
        if (pauseGame && !engine.isPaused() && !engine.isGameFinished()) {
            engine.togglePause();
            pausedByDialog = true;
        }
        overlays.getChildren().setAll(dialog);
        overlays.setPickOnBounds(true);
    }

    private void closeDialog() {
        if (activeMiniGame != null) { activeMiniGame.cancel(); activeMiniGame = null; }
        directiveDialog = null;
        historyDialog = null;
        activeDialog = null;
        overlays.getChildren().clear();
        overlays.setPickOnBounds(false);
        if (pausedByDialog) {
            pausedByDialog = false;
            if (engine.isPaused()) engine.togglePause();
        }
        requestFocus();
    }

    // ------------------------------------------------------------------ nawigacja

    private void navigateTo(WarehouseEvent event) {
        Object target = null;
        if (event.getTargetObjectId() != null) {
            if (event.getTargetObjectId().equals(map.getFrostCore().getId())) target = map.getFrostCore();
            for (Building b : map.getBuildings()) if (b.getId().equals(event.getTargetObjectId())) target = b;
            if (target == null) {
                for (MapObject o : map.getMapObjects()) {
                    if (o.getId().equals(event.getTargetObjectId()) && o.getZoneId() != null) {
                        target = map.getZoneById(o.getZoneId());
                    }
                }
            }
        }
        if (target == null && event.getZoneId() != null) target = map.getZoneById(event.getZoneId());
        if (target != null) {
            select(target);
            world.focusOn(target);
        }
    }

    private static String describe(Object o) {
        if (o == null) return "";
        if (o instanceof StorageZone) {
            StorageZone z = (StorageZone) o;
            return String.format("%s — %.1f°C (%s)", z.getName(), z.getCurrentTemp(), z.getSafetyStatus());
        }
        if (o instanceof FrostCore) return "Rdzeń FrostNet — kliknij, aby sterować";
        if (o instanceof Building) return ((Building) o).getName();
        if (o instanceof RingSector) return o + (((RingSector) o).isEmpty() ? " — wolny, kliknij aby budować" : "");
        return o.toString();
    }

    // ------------------------------------------------------------------ klawiatura

    private void onKey(KeyEvent e) {
        KeyCode k = e.getCode();
        if (k == KeyCode.ESCAPE) {
            if (activeDialog != null && !(activeDialog instanceof EndGameScreen)) closeDialog();
            else select(null);
            e.consume();
            return;
        }
        if (activeDialog != null) return; // mini-gry i okna przejmują klawiaturę
        switch (k) {
            case SPACE: engine.togglePause(); break;
            case DIGIT1: engine.setSpeedMultiplier(1); break;
            case DIGIT2: engine.setSpeedMultiplier(2); break;
            case DIGIT3: engine.setSpeedMultiplier(5); break;
            case DIGIT4: engine.setSpeedMultiplier(10); break;
            case H: toggleHeatmap(); break;
            case M: toggleSound(); break;
            case B: openDirectiveBook(); break;
            case F: world.focusOn(selection != null ? selection : map.getFrostCore()); break;
            default:
                if (!world.getCameraRig().handleKey(k)) return;
        }
        e.consume();
    }

    /** Nowa instancja tego samego trybu (tryby mają stan, np. losową prognozę). */
    private static GameModeStrategy freshCopy(GameModeStrategy mode) {
        return mode instanceof pl.chlodnia.simulation.EndlessMode
                ? new pl.chlodnia.simulation.EndlessMode(System.nanoTime())
                : new pl.chlodnia.simulation.SevenDaysScenarioMode();
    }

    public void cleanup() {
        if (loop != null) loop.stop();
        if (activeMiniGame != null) activeMiniGame.cancel();
        engine.stop();
    }

    public SimulationEngine getEngine() { return engine; }
}

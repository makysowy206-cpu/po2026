package pl.chlodnia.view;

import javafx.geometry.Pos;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import pl.chlodnia.Main;
import pl.chlodnia.controller.MapInteractionController;
import pl.chlodnia.model.*;
import pl.chlodnia.service.EventHistoryService;
import pl.chlodnia.simulation.SimulationEngine;
import pl.chlodnia.simulation.SimulationListener;

/**
 * Główny widok symulatora chłodni (GameView) w stylu gry 2D Indie.
 * Łączy model mapy, silnik fizyczny symulacji, renderer 2D Canvas,
 * wyskakujące powiadomienia Toast oraz panel historii zdarzeń i audytu.
 */
public class GameView extends BorderPane {

    private final Main app;
    private final WarehouseMap map;
    private final WarehouseCanvas canvas;
    private final ZoneListPanel zoneListPanel;
    private final ObjectInfoPanel objectInfoPanel;
    private final GameTopBar topBar;
    private final GameBottomBar bottomBar;
    private final MapInteractionController controller;
    private final SimulationEngine simulationEngine;
    private final EventHistoryService eventHistoryService;

    // Komponenty Etapu 4
    private final NotificationToastPanel toastPanel;
    private EventHistoryDialog historyDialog;
    private StackPane centerStack;

    public GameView(Main app) {
        this.app = app;
        this.map = new WarehouseMap();
        this.eventHistoryService = new EventHistoryService();

        // 1. Tworzenie komponentów interfejsu
        this.topBar = new GameTopBar(app);
        this.bottomBar = new GameBottomBar();
        this.zoneListPanel = new ZoneListPanel(map);
        this.objectInfoPanel = new ObjectInfoPanel();
        this.canvas = new WarehouseCanvas(map);

        // 2. Tworzenie panelu powiadomień Toast z obsługą nawigacji
        this.toastPanel = new NotificationToastPanel(this::navigateToEventTarget);

        // 3. Tworzenie i integracja kontrolera interakcji
        this.controller = new MapInteractionController(map, canvas, zoneListPanel, objectInfoPanel, bottomBar);

        // 4. Tworzenie silnika symulacji powiązanego z serwisem historii
        this.simulationEngine = new SimulationEngine(map, eventHistoryService);
        this.topBar.setSimulationEngine(simulationEngine);

        // Otwieranie dialogu historii zdarzeń z górnego paska
        this.topBar.setOnOpenHistoryDialog(this::toggleHistoryDialog);

        initializeLayout();
        attachSimulationListeners();

        // Start silnika symulacji
        this.simulationEngine.start();
    }

    private void initializeLayout() {
        setTop(topBar);
        setLeft(zoneListPanel);
        setRight(objectInfoPanel);
        setBottom(bottomBar);

        centerStack = new StackPane();
        centerStack.setStyle("-fx-background-color: #080c12;");

        canvas.widthProperty().bind(centerStack.widthProperty());
        canvas.heightProperty().bind(centerStack.heightProperty());

        // Warstwa mapy 2D oraz pływający panel powiadomień
        StackPane.setAlignment(toastPanel, Pos.TOP_RIGHT);
        centerStack.getChildren().addAll(canvas, toastPanel);

        setCenter(centerStack);
    }

    private void attachSimulationListeners() {
        simulationEngine.addListener(new SimulationListener() {
            @Override
            public void onClockTick(int day, String timeStr) {
                topBar.updateClock(day, timeStr);
            }

            @Override
            public void onStateUpdated() {
                zoneListPanel.updateLiveValues();
                objectInfoPanel.refreshCurrentSelection();
            }

            @Override
            public void onAlarmRaised(StorageZone zone, String title, String message, boolean isCritical) {
                bottomBar.setLogMessage("⚠ [" + title + "]: " + message);
                checkWarehouseOverallStatus();
            }

            @Override
            public void onAlarmResolved(StorageZone zone, String message) {
                bottomBar.setLogMessage("✓ [NORMA PRZYWRÓCONA]: " + message);
                checkWarehouseOverallStatus();
            }

            @Override
            public void onEventGenerated(WarehouseEvent event) {
                toastPanel.showNotification(event);
                if (historyDialog != null && centerStack.getChildren().contains(historyDialog)) {
                    historyDialog.refreshEventsList();
                }
            }
        });
    }

    private void checkWarehouseOverallStatus() {
        boolean anyCritical = false;
        boolean anyWarning = false;

        for (StorageZone z : map.getZones()) {
            if (z.getStatus() == ZoneStatus.CRITICAL || z.getStatus() == ZoneStatus.OFFLINE) {
                anyCritical = true;
            } else if (z.getStatus() == ZoneStatus.WARNING) {
                anyWarning = true;
            }
        }
        topBar.updateWarehouseOverallStatus(anyCritical, anyWarning);
    }

    private void toggleHistoryDialog() {
        if (historyDialog != null && centerStack.getChildren().contains(historyDialog)) {
            centerStack.getChildren().remove(historyDialog);
            return;
        }

        historyDialog = new EventHistoryDialog(
                eventHistoryService,
                this::navigateToEventTarget,
                () -> centerStack.getChildren().remove(historyDialog)
        );

        centerStack.getChildren().add(historyDialog);
        StackPane.setAlignment(historyDialog, Pos.CENTER);
    }

    /**
     * Nawigacja i wycentrowanie widoku na obiekcie powiązanym z danym zdarzeniem.
     */
    public void navigateToEventTarget(WarehouseEvent event) {
        if (event.getTargetObjectId() != null) {
            for (MapObject obj : map.getMapObjects()) {
                if (obj.getId().equals(event.getTargetObjectId())) {
                    controller.handleObjectClicked(obj);
                    return;
                }
            }
        }

        if (event.getZoneId() != null) {
            StorageZone zone = map.getZoneById(event.getZoneId());
            if (zone != null) {
                controller.handleZoneClicked(zone);
            }
        }
    }

    public void cleanup() {
        if (simulationEngine != null) {
            simulationEngine.stop();
        }
        if (canvas != null) {
            canvas.stopRenderLoop();
        }
    }

    public WarehouseMap getMap() { return map; }
    public WarehouseCanvas getCanvas() { return canvas; }
    public MapInteractionController getController() { return controller; }
    public SimulationEngine getSimulationEngine() { return simulationEngine; }
    public EventHistoryService getEventHistoryService() { return eventHistoryService; }
}

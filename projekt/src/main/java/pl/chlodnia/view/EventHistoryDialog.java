package pl.chlodnia.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import pl.chlodnia.model.EventSeverity;
import pl.chlodnia.model.WarehouseEvent;
import pl.chlodnia.model.ZoneId;
import pl.chlodnia.service.EventHistoryService;

import java.util.List;
import java.util.function.Consumer;

/**
 * Okno dialogowe historii zdarzeń i audytu systemowego chłodni.
 * Umożliwia zaawansowane filtrowanie, przeglądanie aktywnych i zakończonych alarmów,
 * potwierdzanie zgłoszeń oraz nawigację do uszkodzonego obiektu na mapie 2D.
 */
public class EventHistoryDialog extends VBox {

    private final EventHistoryService historyService;
    private final Consumer<WarehouseEvent> onNavigateToObject;
    private final Runnable onCloseDialog;

    private ComboBox<String> severityCombo;
    private ComboBox<String> zoneCombo;
    private CheckBox activeOnlyCheck;
    private TextField searchField;
    private ListView<WarehouseEvent> eventListView;

    private VBox detailsBox;
    private WarehouseEvent selectedEvent;

    public EventHistoryDialog(EventHistoryService historyService,
                              Consumer<WarehouseEvent> onNavigateToObject,
                              Runnable onCloseDialog) {
        this.historyService = historyService;
        this.onNavigateToObject = onNavigateToObject;
        this.onCloseDialog = onCloseDialog;

        initializeUI();
    }

    private void initializeUI() {
        setMaxWidth(820);
        setMaxHeight(580);
        setPadding(new Insets(16));
        setSpacing(12);
        getStyleClass().add("retro-pane");

        // 1. Nagłówek okna
        HBox headerBox = new HBox(10);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("📋 DZIENNIK ZDARZEŃ I AUDYT SYSTEMOWY");
        title.setStyle("-fx-text-fill: #00f0ff; -fx-font-size: 15px; -fx-font-weight: bold;");
        HBox.setHgrow(title, Priority.ALWAYS);

        Button closeTopBtn = new Button("✖ ZAMKNIJ");
        closeTopBtn.getStyleClass().add("pixel-btn");
        closeTopBtn.setOnAction(e -> {
            if (onCloseDialog != null) onCloseDialog.run();
        });

        headerBox.getChildren().addAll(title, closeTopBtn);

        // 2. Pasek filtrów
        HBox filterBar = createFilterBar();

        // 3. Główna zawartość (Lista po lewej, Szczegóły po prawej)
        HBox contentBox = new HBox(12);
        VBox.setVgrow(contentBox, Priority.ALWAYS);

        eventListView = new ListView<>();
        eventListView.setPrefWidth(420);
        eventListView.setCellFactory(param -> new EventListCell());
        eventListView.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            selectedEvent = newV;
            showEventDetails(newV);
        });

        detailsBox = new VBox(10);
        detailsBox.setPrefWidth(360);
        detailsBox.setPadding(new Insets(12));
        detailsBox.setStyle("-fx-background-color: #0c141f; -fx-border-color: #1b2f44; -fx-border-width: 1px;");
        showEventDetails(null);

        contentBox.getChildren().addAll(eventListView, detailsBox);

        getChildren().addAll(headerBox, new Separator(), filterBar, contentBox);
        refreshEventsList();
    }

    private HBox createFilterBar() {
        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);

        severityCombo = new ComboBox<>();
        severityCombo.getItems().addAll("Wszystkie ważności", "INFO", "WARNING", "CRITICAL", "EMERGENCY");
        severityCombo.setValue("Wszystkie ważności");
        severityCombo.setOnAction(e -> refreshEventsList());

        zoneCombo = new ComboBox<>();
        zoneCombo.getItems().addAll("Wszystkie strefy", "Mroźnia", "Głębokie Mrożenie", "Chłodnia Leków", "Chłodnia Spożywcza", "Magazyn Suchy");
        zoneCombo.setValue("Wszystkie strefy");
        zoneCombo.setOnAction(e -> refreshEventsList());

        activeOnlyCheck = new CheckBox("Tylko aktywne");
        activeOnlyCheck.setStyle("-fx-text-fill: #e0f2fe;");
        activeOnlyCheck.setOnAction(e -> refreshEventsList());

        searchField = new TextField();
        searchField.setPromptText("Szukaj w treści...");
        searchField.textProperty().addListener((obs, oldV, newV) -> refreshEventsList());
        HBox.setHgrow(searchField, Priority.ALWAYS);

        bar.getChildren().addAll(new Label("Filtry:"), severityCombo, zoneCombo, activeOnlyCheck, searchField);
        return bar;
    }

    public void refreshEventsList() {
        EventSeverity sev = null;
        String sVal = severityCombo.getValue();
        if ("INFO".equals(sVal)) sev = EventSeverity.INFO;
        else if ("WARNING".equals(sVal)) sev = EventSeverity.WARNING;
        else if ("CRITICAL".equals(sVal)) sev = EventSeverity.CRITICAL;
        else if ("EMERGENCY".equals(sVal)) sev = EventSeverity.EMERGENCY;

        ZoneId zId = null;
        String zVal = zoneCombo.getValue();
        if ("Mroźnia".equals(zVal)) zId = ZoneId.FREEZER;
        else if ("Głębokie Mrożenie".equals(zVal)) zId = ZoneId.DEEP_FREEZE;
        else if ("Chłodnia Leków".equals(zVal)) zId = ZoneId.PHARMA_COLD;
        else if ("Chłodnia Spożywcza".equals(zVal)) zId = ZoneId.FOOD_COLD;
        else if ("Magazyn Suchy".equals(zVal)) zId = ZoneId.DRY_STORAGE;

        boolean activeOnly = activeOnlyCheck.isSelected();
        String query = searchField.getText();

        List<WarehouseEvent> filtered = historyService.filterEvents(sev, zId, null, activeOnly, query);
        eventListView.getItems().setAll(filtered);

        if (selectedEvent != null && filtered.contains(selectedEvent)) {
            eventListView.getSelectionModel().select(selectedEvent);
        } else if (!filtered.isEmpty()) {
            eventListView.getSelectionModel().select(0);
        } else {
            showEventDetails(null);
        }
    }

    private void showEventDetails(WarehouseEvent evt) {
        detailsBox.getChildren().clear();

        if (evt == null) {
            Label placeholder = new Label("Wybierz zdarzenie z listy po lewej, aby wyświetlić szczegóły i podjąć akcję.");
            placeholder.setWrapText(true);
            placeholder.setStyle("-fx-text-fill: #7fe8ff; -fx-font-size: 12px;");
            detailsBox.getChildren().add(placeholder);
            return;
        }

        Label idLbl = new Label(evt.getId() + " • Dzień " + evt.getDay() + " [" + evt.getGameTime() + "]");
        idLbl.setStyle("-fx-text-fill: #718093; -fx-font-size: 10px;");

        Label titleLbl = new Label(evt.getTitle());
        titleLbl.setStyle("-fx-text-fill: " + evt.getSeverity().getColorHex() + "; -fx-font-size: 14px; -fx-font-weight: bold;");
        titleLbl.setWrapText(true);

        Label statusBadge = new Label(evt.isActive() ? "STAN: AKTYWNY ⚠" : "STAN: ROZWIĄZANY ✓");
        statusBadge.setStyle(evt.isActive() ? "-fx-text-fill: #ff3860; -fx-font-weight: bold;" : "-fx-text-fill: #2ed573; -fx-font-weight: bold;");

        Label descLbl = new Label(evt.getDescription());
        descLbl.setWrapText(true);
        descLbl.setStyle("-fx-text-fill: #e0f2fe; -fx-font-size: 11px;");

        VBox statsBox = new VBox(4);
        statsBox.setPadding(new Insets(8));
        statsBox.setStyle("-fx-background-color: #121e2c; -fx-border-color: #1b2f44; -fx-border-width: 1px;");

        Label zoneLbl = new Label("Strefa: " + (evt.getZoneId() != null ? evt.getZoneId().getDisplayName() : "Ogólna"));
        Label objLbl = new Label("Obiekt powiązany: " + (evt.getTargetObjectId() != null ? evt.getTargetObjectId() : "Brak"));
        Label durLbl = new Label(String.format("Czas trwania: %.0f s", evt.getActiveDurationSeconds()));
        Label penaltyLbl = new Label(String.format("Straty finansowe: %,.1f PLN", evt.getPenaltyAccumulated()));
        penaltyLbl.setStyle("-fx-text-fill: #ffb830; -fx-font-weight: bold;");

        for (Label l : new Label[]{zoneLbl, objLbl, durLbl}) {
            l.setStyle("-fx-text-fill: #a4b0be; -fx-font-size: 11px;");
        }
        statsBox.getChildren().addAll(zoneLbl, objLbl, durLbl, penaltyLbl);

        HBox btnBox = new HBox(8);
        btnBox.setAlignment(Pos.CENTER);

        Button navBtn = new Button("🔍 POKAŻ NA MAPIE");
        navBtn.getStyleClass().add("pixel-btn");
        navBtn.setOnAction(e -> {
            if (onNavigateToObject != null) {
                onNavigateToObject.accept(evt);
            }
            if (onCloseDialog != null) {
                onCloseDialog.run();
            }
        });

        Button ackBtn = new Button(evt.isAcknowledged() ? "✔ POTWIERDZONO" : "POTWIERDŹ");
        ackBtn.getStyleClass().add("pixel-btn");
        ackBtn.setDisable(evt.isAcknowledged());
        ackBtn.setOnAction(e -> {
            evt.acknowledge();
            showEventDetails(evt);
            eventListView.refresh();
        });

        btnBox.getChildren().addAll(navBtn, ackBtn);

        detailsBox.getChildren().addAll(idLbl, titleLbl, statusBadge, descLbl, statsBox, btnBox);
    }

    /**
     * Własna komórka listy zdarzeń (Pixel-Art / Retro Style).
     */
    private static class EventListCell extends ListCell<WarehouseEvent> {
        @Override
        protected void updateItem(WarehouseEvent item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
            } else {
                HBox box = new HBox(8);
                box.setAlignment(Pos.CENTER_LEFT);

                Label iconLbl = new Label(item.getSeverity().getIcon());
                iconLbl.setStyle("-fx-font-size: 13px; -fx-text-fill: " + item.getSeverity().getColorHex() + ";");

                Label timeLbl = new Label(item.getGameTime());
                timeLbl.setStyle("-fx-text-fill: #718093; -fx-font-size: 10px; -fx-font-family: 'Consolas';");

                Label titleLbl = new Label(item.getTitle());
                titleLbl.setStyle("-fx-text-fill: #e0f2fe; -fx-font-size: 11px;");
                HBox.setHgrow(titleLbl, Priority.ALWAYS);

                Label statusChip = new Label(item.isActive() ? "AKTYWNY" : "OK");
                statusChip.setStyle(item.isActive() ? "-fx-text-fill: #ff3860; -fx-font-size: 9px; -fx-font-weight: bold;" :
                                                      "-fx-text-fill: #2ed573; -fx-font-size: 9px;");

                box.getChildren().addAll(iconLbl, timeLbl, titleLbl, statusChip);
                setGraphic(box);
            }
        }
    }
}

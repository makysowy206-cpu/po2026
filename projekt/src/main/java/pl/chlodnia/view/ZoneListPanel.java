package pl.chlodnia.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import pl.chlodnia.model.StorageZone;
import pl.chlodnia.model.WarehouseMap;
import pl.chlodnia.model.ZoneStatus;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lewy panel HUD prezentujący na żywo stan wszystkich 5 stref chłodniczych.
 * Wartości temperatur, wskaźniki alarmowe i paski zajętości odświeżają się
 * automatycznie w rytm silnika symulacji.
 */
public class ZoneListPanel extends VBox {

    private final WarehouseMap map;
    private final Map<StorageZone, VBox> zoneCards = new HashMap<>();
    private final Map<StorageZone, Label> tempLabels = new HashMap<>();
    private final Map<StorageZone, Label> statusDots = new HashMap<>();
    private final Map<StorageZone, ProgressBar> occupancyBars = new HashMap<>();
    private final Map<StorageZone, Label> occupancyLabels = new HashMap<>();
    private Consumer<StorageZone> onZoneSelected;
    private StorageZone currentlySelectedZone;

    public ZoneListPanel(WarehouseMap map) {
        this.map = map;
        initializeUI();
    }

    private void initializeUI() {
        setPrefWidth(260);
        setMinWidth(240);
        setMaxWidth(300);
        setPadding(new Insets(12));
        setSpacing(10);
        setStyle("-fx-background-color: #0b1017; -fx-border-color: #1b2f44; -fx-border-width: 0 2px 0 0;");

        Label headerLabel = new Label("STREFY CHŁODNICZE [5]");
        headerLabel.setStyle("-fx-text-fill: #00f0ff; -fx-font-size: 13px; -fx-font-weight: bold; -fx-letter-spacing: 1px;");

        getChildren().add(headerLabel);

        for (StorageZone zone : map.getZones()) {
            VBox card = createZoneCard(zone);
            zoneCards.put(zone, card);
            getChildren().add(card);
        }
    }

    private VBox createZoneCard(StorageZone zone) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(getCardStyle(zone, false));
        card.setCursor(javafx.scene.Cursor.HAND);

        // Górny wiersz: Ikona + Nazwa + Dioda statusu
        HBox topRow = new HBox(6);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label iconLabel = new Label(zone.getId().getIcon());
        iconLabel.setStyle("-fx-font-size: 15px;");

        Label nameLabel = new Label(zone.getName());
        nameLabel.setStyle("-fx-text-fill: #e0f2fe; -fx-font-weight: bold; -fx-font-size: 11px;");
        HBox.setHgrow(nameLabel, Priority.ALWAYS);

        Label statusDot = new Label("●");
        statusDot.setStyle("-fx-text-fill: #2ed573; -fx-font-size: 14px;");
        statusDots.put(zone, statusDot);

        topRow.getChildren().addAll(iconLabel, nameLabel, statusDot);

        // Środkowy wiersz: Odczyt temperatury
        HBox tempRow = new HBox(8);
        tempRow.setAlignment(Pos.CENTER_LEFT);

        Label tempVal = new Label(String.format("%.1f°C", zone.getCurrentTemp()));
        tempVal.setStyle("-fx-text-fill: " + zone.getId().getAccentColorHex() + "; -fx-font-size: 16px; -fx-font-weight: bold;");
        tempLabels.put(zone, tempVal);

        Label targetVal = new Label(String.format("Cel: %.0f°C (%.0f%% wilg.)", zone.getTargetTemp(), zone.getHumidity()));
        targetVal.setStyle("-fx-text-fill: #718093; -fx-font-size: 11px;");

        tempRow.getChildren().addAll(tempVal, targetVal);

        // Dolny wiersz: Pasek zajętości
        ProgressBar occBar = new ProgressBar(zone.getOccupancyRatio());
        occBar.setMaxWidth(Double.MAX_VALUE);
        occBar.setStyle("-fx-accent: " + zone.getId().getPrimaryColorHex() + ";");
        occupancyBars.put(zone, occBar);

        Label occLabel = new Label(String.format("Partie: %d/%d (%.0f%%)", zone.getOccupied(), zone.getCapacity(), zone.getOccupancyRatio() * 100));
        occLabel.setStyle("-fx-text-fill: #a4b0be; -fx-font-size: 10px;");
        occupancyLabels.put(zone, occLabel);

        card.getChildren().addAll(topRow, tempRow, occBar, occLabel);

        card.setOnMouseClicked(e -> {
            currentlySelectedZone = zone;
            selectZone(zone);
            if (onZoneSelected != null) {
                onZoneSelected.accept(zone);
            }
        });

        return card;
    }

    /**
     * Odświeża wartości na kartach w rytm pracy silnika symulacji.
     */
    public void updateLiveValues() {
        for (StorageZone zone : map.getZones()) {
            Label tempLbl = tempLabels.get(zone);
            if (tempLbl != null) {
                tempLbl.setText(String.format("%.1f°C", zone.getCurrentTemp()));
            }

            Label dot = statusDots.get(zone);
            if (dot != null) {
                if (zone.getStatus() == ZoneStatus.CRITICAL) {
                    dot.setStyle("-fx-text-fill: #ff3860; -fx-font-size: 14px;");
                } else if (zone.getStatus() == ZoneStatus.WARNING) {
                    dot.setStyle("-fx-text-fill: #ffb830; -fx-font-size: 14px;");
                } else if (zone.getStatus() == ZoneStatus.OFFLINE) {
                    dot.setStyle("-fx-text-fill: #747d8c; -fx-font-size: 14px;");
                } else {
                    dot.setStyle("-fx-text-fill: #2ed573; -fx-font-size: 14px;");
                }
            }

            ProgressBar pb = occupancyBars.get(zone);
            if (pb != null) {
                pb.setProgress(zone.getOccupancyRatio());
            }

            Label occLbl = occupancyLabels.get(zone);
            if (occLbl != null) {
                occLbl.setText(String.format("Partie: %d/%d (%.0f%%)", zone.getOccupied(), zone.getCapacity(), zone.getOccupancyRatio() * 100));
            }
        }
    }

    public void selectZone(StorageZone selected) {
        this.currentlySelectedZone = selected;
        for (Map.Entry<StorageZone, VBox> entry : zoneCards.entrySet()) {
            boolean isSelected = entry.getKey().equals(selected);
            entry.getValue().setStyle(getCardStyle(entry.getKey(), isSelected));
        }
    }

    private String getCardStyle(StorageZone zone, boolean isSelected) {
        if (isSelected) {
            return "-fx-background-color: #16263b; -fx-border-color: #00f0ff; -fx-border-width: 2px; -fx-effect: dropshadow(three-pass-box, rgba(0,240,255,0.4), 8, 0, 0, 0);";
        } else {
            return "-fx-background-color: #0f1722; -fx-border-color: #1b2838; -fx-border-width: 1px;";
        }
    }

    public void setOnZoneSelected(Consumer<StorageZone> onZoneSelected) {
        this.onZoneSelected = onZoneSelected;
    }
}

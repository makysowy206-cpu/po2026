package pl.chlodnia.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import pl.chlodnia.model.*;

import java.util.Iterator;

/**
 * Prawy panel boczny (Inspector HUD).
 * Prezentuje na żywo szczegóły wybranej strefy lub obiektu (agregatu, drzwi, czujnika, regału, palety).
 * Umożliwia podejmowanie bezpośrednich akcji zarządczych (serwis, audyt farmaceutyczny, utylizacja).
 */
public class ObjectInfoPanel extends VBox {

    private final VBox contentBox;
    private Runnable onStateChangedCallback;

    private StorageZone currentZone;
    private MapObject currentObject;

    public ObjectInfoPanel() {
        setPrefWidth(280);
        setMinWidth(260);
        setMaxWidth(340);
        setPadding(new Insets(14));
        setSpacing(12);
        setStyle("-fx-background-color: #0b1017; -fx-border-color: #1b2f44; -fx-border-width: 0 0 0 2px;");

        Label header = new Label("[ INSPEKTOR OBIEKTU ]");
        header.setStyle("-fx-text-fill: #00f0ff; -fx-font-size: 13px; -fx-font-weight: bold; -fx-letter-spacing: 1px;");

        contentBox = new VBox(12);
        contentBox.setAlignment(Pos.TOP_LEFT);
        VBox.setVgrow(contentBox, Priority.ALWAYS);

        getChildren().addAll(header, new Separator(), contentBox);
        showDefaultWarehouseInfo();
    }

    public void setOnStateChangedCallback(Runnable callback) {
        this.onStateChangedCallback = callback;
    }

    private void notifyStateChanged() {
        if (onStateChangedCallback != null) {
            onStateChangedCallback.run();
        }
    }

    public void refreshCurrentSelection() {
        if (currentZone != null) {
            showZoneDetails(currentZone);
        } else if (currentObject != null) {
            showObjectDetails(currentObject);
        }
    }

    public void showDefaultWarehouseInfo() {
        this.currentZone = null;
        this.currentObject = null;
        contentBox.getChildren().clear();

        Label title = new Label("WIDOK OGÓLNY CHŁODNI");
        title.setStyle("-fx-text-fill: #e0f2fe; -fx-font-weight: bold; -fx-font-size: 14px;");

        Label desc = new Label("Kliknij dowolny obiekt na mapie 2D (drzwi, agregat, sensor, regał, paletę) lub strefę na liście, aby wyświetlić szczegółowe parametry i podjąć akcję.");
        desc.setWrapText(true);
        desc.setStyle("-fx-text-fill: #7fe8ff; -fx-font-size: 12px;");

        VBox hintBox = new VBox(6);
        hintBox.setPadding(new Insets(10));
        hintBox.setStyle("-fx-background-color: #101c29; -fx-border-color: #1e334a; -fx-border-width: 1px;");

        Label hint1 = new Label("• Drzwi: Otwarcie powoduje napływ ciepła");
        Label hint2 = new Label("• Agregat: Wyłączenie powoduje ocieplenie");
        Label hint3 = new Label("• Leki/Żywność: Zła temp. obniża jakość");
        for (Label l : new Label[]{hint1, hint2, hint3}) {
            l.setStyle("-fx-text-fill: #a4b0be; -fx-font-size: 11px;");
        }
        hintBox.getChildren().addAll(hint1, hint2, hint3);

        contentBox.getChildren().addAll(title, desc, hintBox);
    }

    public void showZoneDetails(StorageZone zone) {
        this.currentZone = zone;
        this.currentObject = null;
        contentBox.getChildren().clear();

        Label icon = new Label(zone.getId().getIcon());
        icon.setStyle("-fx-font-size: 24px;");

        Label title = new Label(zone.getName());
        title.setStyle("-fx-text-fill: " + zone.getId().getAccentColorHex() + "; -fx-font-weight: bold; -fx-font-size: 14px;");
        title.setWrapText(true);

        HBox titleBox = new HBox(8, icon, title);
        titleBox.setAlignment(Pos.CENTER_LEFT);

        Label safetyBadge = new Label(zone.getSafetyStatus());
        safetyBadge.getStyleClass().clear();
        if (zone.getStatus() == ZoneStatus.CRITICAL) {
            safetyBadge.getStyleClass().add("status-badge-critical");
        } else if (zone.getStatus() == ZoneStatus.WARNING) {
            safetyBadge.getStyleClass().add("status-badge-warning");
        } else if (zone.getStatus() == ZoneStatus.OFFLINE) {
            safetyBadge.setStyle("-fx-background-color: #2f3542; -fx-text-fill: #a4b0be; -fx-padding: 3 8;");
        } else {
            safetyBadge.getStyleClass().add("status-badge-ok");
        }

        VBox tempCard = new VBox(6);
        tempCard.setPadding(new Insets(8));
        tempCard.setStyle("-fx-background-color: #121f2d; -fx-border-color: #1f364d; -fx-border-width: 1px;");

        Label curTemp = new Label(String.format("Aktualna: %.1f°C", zone.getCurrentTemp()));
        curTemp.setStyle("-fx-text-fill: #00f0ff; -fx-font-size: 16px; -fx-font-weight: bold;");

        Label targetTemp = new Label(String.format("Nastawa: %.1f°C | Wilgotność: %.0f%%", zone.getTargetTemp(), zone.getHumidity()));
        targetTemp.setStyle("-fx-text-fill: #e0f2fe; -fx-font-size: 11px;");

        Label safeRange = new Label(String.format("Zakres bezpieczny: [%.1f°C do %.1f°C]", zone.getMinAllowedTemp(), zone.getMaxAllowedTemp()));
        safeRange.setStyle("-fx-text-fill: #718093; -fx-font-size: 11px;");

        tempCard.getChildren().addAll(curTemp, targetTemp, safeRange);

        Label occLabel = new Label(String.format("Zajętość: %d / %d partii", zone.getOccupied(), zone.getCapacity()));
        occLabel.setStyle("-fx-text-fill: #e0f2fe; -fx-font-size: 11px;");

        ProgressBar occBar = new ProgressBar(zone.getOccupancyRatio());
        occBar.setMaxWidth(Double.MAX_VALUE);
        occBar.setStyle("-fx-accent: " + zone.getId().getPrimaryColorHex() + ";");

        Label eqLabel = new Label(String.format("Sprzęt: %d agregat(y), %d czujnik(i), %d śluzy",
                zone.getCoolingUnits().size(), zone.getSensors().size(), zone.getDoors().size()));
        eqLabel.setStyle("-fx-text-fill: #a4b0be; -fx-font-size: 10px;");

        HBox tempAdjustBox = new HBox(6);
        tempAdjustBox.setAlignment(Pos.CENTER);
        Button tempDownBtn = new Button("❄ -1°C");
        tempDownBtn.getStyleClass().add("pixel-btn");
        tempDownBtn.setOnAction(e -> {
            zone.setTargetTemp(zone.getTargetTemp() - 1.0);
            notifyStateChanged();
        });

        Button tempUpBtn = new Button("🔥 +1°C");
        tempUpBtn.getStyleClass().add("pixel-btn");
        tempUpBtn.setOnAction(e -> {
            zone.setTargetTemp(zone.getTargetTemp() + 1.0);
            notifyStateChanged();
        });
        tempAdjustBox.getChildren().addAll(tempDownBtn, tempUpBtn);

        contentBox.getChildren().addAll(titleBox, safetyBadge, tempCard, occLabel, occBar, eqLabel, tempAdjustBox);
    }

    public void showObjectDetails(MapObject obj) {
        this.currentObject = obj;
        this.currentZone = null;
        contentBox.getChildren().clear();

        Label icon = new Label(obj.getIcon());
        icon.setStyle("-fx-font-size: 24px;");

        Label name = new Label(obj.getName());
        name.setStyle("-fx-text-fill: #00f0ff; -fx-font-size: 13px; -fx-font-weight: bold;");
        name.setWrapText(true);

        HBox titleBox = new HBox(8, icon, name);
        titleBox.setAlignment(Pos.CENTER_LEFT);

        Label statusDesc = new Label(obj.getStatusDescription());
        statusDesc.getStyleClass().add(obj instanceof Door && ((Door) obj).isOpen() ? "status-badge-warning" : "status-badge-ok");

        Label details = new Label(obj.getDetails());
        details.setWrapText(true);
        details.setStyle("-fx-text-fill: #e0f2fe; -fx-font-size: 11px; -fx-line-spacing: 3px;");

        VBox detailsCard = new VBox(details);
        detailsCard.setPadding(new Insets(8));
        detailsCard.setStyle("-fx-background-color: #121f2d; -fx-border-color: #1f364d; -fx-border-width: 1px;");

        contentBox.getChildren().addAll(titleBox, statusDesc, detailsCard);

        if (obj instanceof Door) {
            Door door = (Door) obj;
            Button toggleBtn = new Button(door.isOpen() ? "🔒 ZAMKNIJ DRZWI" : "🔓 OTWÓRZ DRZWI");
            toggleBtn.getStyleClass().add(door.isOpen() ? "pixel-btn-success" : "pixel-btn-danger");
            toggleBtn.setMaxWidth(Double.MAX_VALUE);
            toggleBtn.setOnAction(e -> {
                door.toggleOpen();
                showObjectDetails(door);
                notifyStateChanged();
            });
            contentBox.getChildren().add(toggleBtn);
        } else if (obj instanceof CoolingUnit) {
            CoolingUnit unit = (CoolingUnit) obj;
            Button toggleRunBtn = new Button(unit.isRunning() ? "⏸ WYŁĄCZ AGREGAT" : "▶ URUCHOM AGREGAT");
            toggleRunBtn.getStyleClass().add(unit.isRunning() ? "pixel-btn-danger" : "pixel-btn-success");
            toggleRunBtn.setMaxWidth(Double.MAX_VALUE);
            toggleRunBtn.setOnAction(e -> {
                unit.toggleRunning();
                showObjectDetails(unit);
                notifyStateChanged();
            });

            Button repairBtn = new Button("🛠 WYKONAJ SERWIS (100%)");
            repairBtn.getStyleClass().add("pixel-btn");
            repairBtn.setMaxWidth(Double.MAX_VALUE);
            repairBtn.setOnAction(e -> {
                unit.repair();
                showObjectDetails(unit);
                notifyStateChanged();
            });

            contentBox.getChildren().addAll(toggleRunBtn, repairBtn);
        } else if (obj instanceof TemperatureSensor) {
            TemperatureSensor sensor = (TemperatureSensor) obj;
            Button calibrateBtn = new Button("🔄 REKALIBRUJ CZUJNIK");
            calibrateBtn.getStyleClass().add("pixel-btn");
            calibrateBtn.setMaxWidth(Double.MAX_VALUE);
            calibrateBtn.setOnAction(e -> {
                sensor.recalibrate(20.0);
                showObjectDetails(sensor);
                notifyStateChanged();
            });

            Button failBtn = new Button("⚠ SYMULUJ AWARIĘ BATERII");
            failBtn.getStyleClass().add("pixel-btn-danger");
            failBtn.setMaxWidth(Double.MAX_VALUE);
            failBtn.setOnAction(e -> {
                sensor.setBatteryLevel(0.0);
                showObjectDetails(sensor);
                notifyStateChanged();
            });

            contentBox.getChildren().addAll(calibrateBtn, failBtn);
        } else if (obj instanceof Shelf) {
            Shelf shelf = (Shelf) obj;
            boolean hasPharmaRequiringInspection = false;
            boolean hasSpoiledGoods = false;

            for (Product p : shelf.getProducts()) {
                if (p.isPharmaceutical() && p.getStatus() == ProductStatus.REQUIRES_INSPECTION) {
                    hasPharmaRequiringInspection = true;
                }
                if (p.getStatus() == ProductStatus.SPOILED || p.getStatus() == ProductStatus.DISPOSE) {
                    hasSpoiledGoods = true;
                }
            }

            if (hasPharmaRequiringInspection) {
                Button inspectBtn = new Button("📋 AUDYT FARMACEUTYCZNY (GDP)");
                inspectBtn.getStyleClass().add("pixel-btn-success");
                inspectBtn.setMaxWidth(Double.MAX_VALUE);
                inspectBtn.setOnAction(e -> {
                    for (Product p : shelf.getProducts()) {
                        if (p.isPharmaceutical() && p.getStatus() == ProductStatus.REQUIRES_INSPECTION) {
                            p.inspectAndCertify("INSPEKTOR_FARMACJI_01");
                        }
                    }
                    showObjectDetails(shelf);
                    notifyStateChanged();
                });
                contentBox.getChildren().add(inspectBtn);
            }

            if (hasSpoiledGoods) {
                Button disposeBtn = new Button("🗑 ZLEĆ UTYLIZACJĘ PARTII");
                disposeBtn.getStyleClass().add("pixel-btn-danger");
                disposeBtn.setMaxWidth(Double.MAX_VALUE);
                disposeBtn.setOnAction(e -> {
                    Iterator<Product> it = shelf.getProducts().iterator();
                    while (it.hasNext()) {
                        Product p = it.next();
                        if (p.getStatus() == ProductStatus.SPOILED || p.getStatus() == ProductStatus.DISPOSE) {
                            it.remove();
                        }
                    }
                    showObjectDetails(shelf);
                    notifyStateChanged();
                });
                contentBox.getChildren().add(disposeBtn);
            }
        } else if (obj instanceof Pallet) {
            Pallet pallet = (Pallet) obj;
            Product p = pallet.getAssignedProduct();
            if (p != null) {
                if (p.isPharmaceutical() && p.getStatus() == ProductStatus.REQUIRES_INSPECTION) {
                    Button inspectBtn = new Button("📋 AUDYT PARTII FARMACEUTYCZNEJ");
                    inspectBtn.getStyleClass().add("pixel-btn-success");
                    inspectBtn.setMaxWidth(Double.MAX_VALUE);
                    inspectBtn.setOnAction(e -> {
                        p.inspectAndCertify("INSPEKTOR_FARMACJI_01");
                        showObjectDetails(pallet);
                        notifyStateChanged();
                    });
                    contentBox.getChildren().add(inspectBtn);
                }

                if (p.getStatus() == ProductStatus.SPOILED || p.getStatus() == ProductStatus.DISPOSE) {
                    Button disposeBtn = new Button("🗑 UTYLIZUJ NIEZDATNY TOWAR");
                    disposeBtn.getStyleClass().add("pixel-btn-danger");
                    disposeBtn.setMaxWidth(Double.MAX_VALUE);
                    disposeBtn.setOnAction(e -> {
                        pallet.setAssignedProduct(null);
                        showObjectDetails(pallet);
                        notifyStateChanged();
                    });
                    contentBox.getChildren().add(disposeBtn);
                }
            }
        }
    }
}

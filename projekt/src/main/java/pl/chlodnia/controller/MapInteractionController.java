package pl.chlodnia.controller;

import pl.chlodnia.model.*;
import pl.chlodnia.view.*;

/**
 * Kontroler obsługujący interakcje użytkownika z mapą 2D magazynu,
 * synchronizujący stan zaznaczeń między Canvasem, panelem stref, inspektorem i paskiem narzędzi.
 */
public class MapInteractionController {

    private final WarehouseMap map;
    private final WarehouseCanvas canvas;
    private final ZoneListPanel zoneListPanel;
    private final ObjectInfoPanel objectInfoPanel;
    private final GameBottomBar bottomBar;

    public MapInteractionController(WarehouseMap map,
                                    WarehouseCanvas canvas,
                                    ZoneListPanel zoneListPanel,
                                    ObjectInfoPanel objectInfoPanel,
                                    GameBottomBar bottomBar) {
        this.map = map;
        this.canvas = canvas;
        this.zoneListPanel = zoneListPanel;
        this.objectInfoPanel = objectInfoPanel;
        this.bottomBar = bottomBar;

        bindEvents();
    }

    private void bindEvents() {
        // Kliknięcie obiektu na mapie (drzwi, agregat, regał, sensor, paleta)
        canvas.setOnObjectClicked(this::handleObjectClicked);

        // Kliknięcie strefy (podłogi pomieszczenia) na mapie
        canvas.setOnZoneClicked(this::handleZoneClicked);

        // Wybór strefy z lewej listy
        zoneListPanel.setOnZoneSelected(this::handleZoneClicked);

        // Zmiana stanu w inspektorze (np. kliknięcie "Otwórz/Zamknij drzwi" w panelu)
        objectInfoPanel.setOnStateChangedCallback(() -> {
            bottomBar.setLogMessage("Zaktualizowano stan obiektu w panelu inspekcji.");
        });

        // Przycisk mapy termicznej
        bottomBar.getHeatmapBtn().setOnAction(e -> {
            canvas.getRenderer().toggleHeatmap();
            boolean active = canvas.getRenderer().isShowHeatmap();
            bottomBar.setLogMessage(active ? "Włączono termowizyjną mapę ciepła stref." : "Wyłączono tryb termowizyjny.");
        });

        // Przycisk awaryjnego zamykania wszystkich drzwi
        bottomBar.getCloseAllDoorsBtn().setOnAction(e -> closeAllDoors());

        // Przycisk odznaczenia
        bottomBar.getResetSelectionBtn().setOnAction(e -> resetSelection());
    }

    public void handleObjectClicked(MapObject obj) {
        canvas.getRenderer().setSelectedObject(obj);
        canvas.getRenderer().setSelectedZone(null);
        zoneListPanel.selectZone(null);
        objectInfoPanel.showObjectDetails(obj);

        if (obj instanceof Door) {
            Door door = (Door) obj;
            bottomBar.setLogMessage(String.format("Wybrano drzwi: %s [%s]. Kliknij przycisk w inspektorze, by zmienić stan.",
                    door.getName(), door.isOpen() ? "OTWARTE" : "ZAMKNIĘTE"));
        } else {
            bottomBar.setLogMessage(String.format("Wybrano obiekt: %s (%s)", obj.getName(), obj.getStatusDescription()));
        }
    }

    public void handleZoneClicked(StorageZone zone) {
        canvas.getRenderer().setSelectedZone(zone);
        canvas.getRenderer().setSelectedObject(null);
        zoneListPanel.selectZone(zone);
        objectInfoPanel.showZoneDetails(zone);

        bottomBar.setLogMessage(String.format("Wybrano strefę: %s [Temp: %.1f°C | Cel: %.1f°C]",
                zone.getName(), zone.getCurrentTemp(), zone.getTargetTemp()));
    }

    public void closeAllDoors() {
        int count = 0;
        for (MapObject obj : map.getMapObjects()) {
            if (obj instanceof Door) {
                Door d = (Door) obj;
                if (d.isOpen()) {
                    d.setOpen(false);
                    count++;
                }
            }
        }
        objectInfoPanel.showDefaultWarehouseInfo();
        bottomBar.setLogMessage(String.format("Awaryjne ryglowanie: Zamknięto %d otwartych śluz. Wszystkie strefy uszczelnione.", count));
    }

    public void resetSelection() {
        canvas.getRenderer().setSelectedObject(null);
        canvas.getRenderer().setSelectedZone(null);
        zoneListPanel.selectZone(null);
        objectInfoPanel.showDefaultWarehouseInfo();
        bottomBar.setLogMessage("Odznaczono obiekty. Powrót do widoku ogólnego chłodni.");
    }
}

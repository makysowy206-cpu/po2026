package pl.chlodnia.view;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import pl.chlodnia.model.*;

/**
 * Proceduralny silnik renderujący mapę magazynu w stylu gry indie 2D / pixel-art.
 * Rysuje posadzki stref, ściany z cieniem, regały z towarami, palety,
 * obracające się wentylatory agregatów, czujniki z diodami LED oraz drzwi z animacją stanu.
 */
public class WarehouseRenderer {

    private double tileSize = 28.0;
    private double offsetX = 20.0;
    private double offsetY = 20.0;

    // Stan interakcji myszy
    private int hoverTileX = -1;
    private int hoverTileY = -1;
    private MapObject selectedObject = null;
    private StorageZone selectedZone = null;
    private boolean showHeatmap = false;

    public void render(GraphicsContext gc, WarehouseMap map, double canvasWidth, double canvasHeight, double animationTick) {
        // Obliczenie optymalnego rozmiaru kafelka i wyśrodkowanie
        double availableW = canvasWidth - 40.0;
        double availableH = canvasHeight - 40.0;
        this.tileSize = Math.floor(Math.min(availableW / WarehouseMap.MAP_WIDTH, availableH / WarehouseMap.MAP_HEIGHT));
        this.tileSize = Math.max(18.0, Math.min(36.0, this.tileSize));

        this.offsetX = Math.floor((canvasWidth - (WarehouseMap.MAP_WIDTH * tileSize)) / 2.0);
        this.offsetY = Math.floor((canvasHeight - (WarehouseMap.MAP_HEIGHT * tileSize)) / 2.0);

        // 1. Tło główne chłodni
        gc.setFill(Color.web("#080c12"));
        gc.fillRect(0, 0, canvasWidth, canvasHeight);

        // 2. Rysowanie posadzek i stref
        renderFloors(gc, map);

        // 3. Rysowanie obrysów stref i etykiet
        renderZoneOverlays(gc, map);

        // 4. Rysowanie ścian
        renderWalls(gc, map);

        // 5. Rysowanie obiektów (drzwi, agregaty, regały, palety, czujniki)
        renderObjects(gc, map, animationTick);

        // 6. Podświetlenie najechanej strefy / kafelka
        renderHoverAndSelection(gc, map, animationTick);
    }

    private void renderFloors(GraphicsContext gc, WarehouseMap map) {
        for (int x = 0; x < WarehouseMap.MAP_WIDTH; x++) {
            for (int y = 0; y < WarehouseMap.MAP_HEIGHT; y++) {
                Tile tile = map.getTile(x, y);
                if (tile == null || tile.getType() == TileType.WALL) continue;

                double px = offsetX + x * tileSize;
                double py = offsetY + y * tileSize;

                Color floorColor;
                if (showHeatmap && tile.getZoneId() != ZoneId.CORRIDOR) {
                    StorageZone z = map.getZoneById(tile.getZoneId());
                    floorColor = getHeatmapColor(z != null ? z.getCurrentTemp() : 0.0);
                } else {
                    floorColor = getFloorColorForZone(tile.getZoneId(), (x + y) % 2 == 0);
                }

                gc.setFill(floorColor);
                gc.fillRect(px, py, tileSize, tileSize);

                // Siatka kafelkowa
                gc.setStroke(Color.web("#ffffff", 0.04));
                gc.setLineWidth(1.0);
                gc.strokeRect(px, py, tileSize, tileSize);
            }
        }
    }

    private void renderZoneOverlays(GraphicsContext gc, WarehouseMap map) {
        for (StorageZone zone : map.getZones()) {
            double zx = offsetX + zone.getTileX() * tileSize;
            double zy = offsetY + zone.getTileY() * tileSize;
            double zw = zone.getTileWidth() * tileSize;
            double zh = zone.getTileHeight() * tileSize;

            // Delikatna poświata aktywnej/wybranej strefy
            if (zone == selectedZone) {
                gc.setFill(Color.web(zone.getId().getAccentColorHex(), 0.12));
                gc.fillRect(zx, zy, zw, zh);

                gc.setStroke(Color.web(zone.getId().getAccentColorHex(), 0.8));
                gc.setLineWidth(2.5);
                gc.strokeRect(zx + 1, zy + 1, zw - 2, zh - 2);
            }

            // Etykieta strefy na podłodze (styl gier taktycznych/sim)
            gc.setFont(Font.font("Consolas", FontWeight.BOLD, Math.max(10, tileSize * 0.45)));
            gc.setFill(Color.web(zone.getId().getAccentColorHex(), 0.35));
            String tag = zone.getId().getIcon() + " " + zone.getName() + " [" + String.format("%.1f°C", zone.getCurrentTemp()) + "]";
            gc.fillText(tag, zx + 10, zy + tileSize * 0.8);
        }
    }

    private void renderWalls(GraphicsContext gc, WarehouseMap map) {
        for (int x = 0; x < WarehouseMap.MAP_WIDTH; x++) {
            for (int y = 0; y < WarehouseMap.MAP_HEIGHT; y++) {
                Tile tile = map.getTile(x, y);
                if (tile == null || tile.getType() != TileType.WALL) continue;

                double px = offsetX + x * tileSize;
                double py = offsetY + y * tileSize;

                // Cień ściany
                gc.setFill(Color.web("#040609"));
                gc.fillRect(px + 2, py + 2, tileSize, tileSize);

                // Korpus ściany z gradientem metaliczno-betonowym
                LinearGradient wallGrad = new LinearGradient(
                        0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0.0, Color.web("#2b3847")),
                        new Stop(1.0, Color.web("#141c24"))
                );
                gc.setFill(wallGrad);
                gc.fillRect(px, py, tileSize, tileSize);

                // Krawędź światła (pixel art highlight)
                gc.setStroke(Color.web("#486581"));
                gc.setLineWidth(1.0);
                gc.strokeLine(px, py, px + tileSize, py);
                gc.strokeLine(px, py, px, py + tileSize);

                // Nit / detal na ścianie
                gc.setFill(Color.web("#0e1720"));
                gc.fillRect(px + tileSize * 0.4, py + tileSize * 0.4, 2, 2);
            }
        }
    }

    private void renderObjects(GraphicsContext gc, WarehouseMap map, double tick) {
        for (MapObject obj : map.getMapObjects()) {
            double px = offsetX + obj.getX() * tileSize;
            double py = offsetY + obj.getY() * tileSize;
            double pw = obj.getWidth() * tileSize;
            double ph = obj.getHeight() * tileSize;

            if (obj instanceof Door) {
                renderDoor(gc, (Door) obj, px, py, pw, ph);
            } else if (obj instanceof CoolingUnit) {
                renderCoolingUnit(gc, (CoolingUnit) obj, px, py, pw, ph, tick);
            } else if (obj instanceof TemperatureSensor) {
                renderSensor(gc, (TemperatureSensor) obj, px, py, pw, ph, tick);
            } else if (obj instanceof Shelf) {
                renderShelf(gc, (Shelf) obj, px, py, pw, ph);
            } else if (obj instanceof Pallet) {
                renderPallet(gc, (Pallet) obj, px, py, pw, ph);
            }
        }
    }

    private void renderDoor(GraphicsContext gc, Door door, double x, double y, double w, double h) {
        if (door.isOpen()) {
            // Drzwi otwarte (rozsunięte skrzydła na boki z zieloną lampką)
            gc.setFill(Color.web("#132820"));
            gc.fillRect(x, y, w, h);

            gc.setStroke(Color.web("#2ed573"));
            gc.setLineWidth(2.0);
            if (door.isHorizontal()) {
                gc.strokeLine(x, y + 2, x + w * 0.3, y + 2);
                gc.strokeLine(x + w * 0.7, y + 2, x + w, y + 2);
            } else {
                gc.strokeLine(x + 2, y, x + 2, y + h * 0.3);
                gc.strokeLine(x + 2, y + h * 0.7, x + 2, y + h);
            }

            // Oznaczenie "OTWARTE" - zielona dioda
            gc.setFill(Color.web("#2ed573"));
            gc.fillOval(x + w / 2 - 3, y + h / 2 - 3, 6, 6);
        } else {
            // Drzwi zamknięte (masywne, uszczelnione skrzydło z czerwono-żółtym ostrzeżeniem)
            LinearGradient doorGrad = new LinearGradient(
                    0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0.0, Color.web("#4b6584")),
                    new Stop(1.0, Color.web("#1e272e"))
            );
            gc.setFill(doorGrad);
            gc.fillRect(x + 1, y + 1, w - 2, h - 2);

            gc.setStroke(Color.web("#00f0ff"));
            gc.setLineWidth(1.5);
            gc.strokeRect(x + 1, y + 1, w - 2, h - 2);

            // Czerwona dioda rygla (zamknięte)
            gc.setFill(Color.web("#ff3860"));
            gc.fillOval(x + w / 2 - 3, y + h / 2 - 3, 6, 6);
        }
    }

    private void renderCoolingUnit(GraphicsContext gc, CoolingUnit unit, double x, double y, double w, double h, double tick) {
        // Obudowa krio-agregatu
        gc.setFill(Color.web("#0c2461"));
        gc.fillRect(x + 2, y + 2, w - 4, h - 4);

        gc.setStroke(Color.web("#00f0ff"));
        gc.setLineWidth(2.0);
        gc.strokeRect(x + 2, y + 2, w - 4, h - 4);

        // Okrągły wlot wentylatora
        double centerX = x + w / 2;
        double centerY = y + h / 2;
        double radius = Math.min(w, h) * 0.36;

        gc.setFill(Color.web("#081220"));
        gc.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);

        // Obracające się łopatki wentylatora
        if (unit.isRunning()) {
            unit.updateFanAnimation(12.0);
        }
        double rad = Math.toRadians(unit.getFanAngle());
        gc.setStroke(Color.web("#7fe8ff"));
        gc.setLineWidth(3.0);
        for (int i = 0; i < 4; i++) {
            double angle = rad + i * (Math.PI / 2.0);
            double bladeX = centerX + Math.cos(angle) * (radius - 2);
            double bladeY = centerY + Math.sin(angle) * (radius - 2);
            gc.strokeLine(centerX, centerY, bladeX, bladeY);
        }

        // Dioda stanu
        gc.setFill(unit.isRunning() ? (unit.getHealth() > 70 ? Color.web("#2ed573") : Color.web("#ffb830")) : Color.web("#ff3860"));
        gc.fillOval(x + 5, y + 5, 5, 5);
    }

    private void renderSensor(GraphicsContext gc, TemperatureSensor sensor, double x, double y, double w, double h, double tick) {
        // Czujnik ścienny IoT
        gc.setFill(Color.web("#1e272e"));
        gc.fillRect(x + w * 0.2, y + h * 0.2, w * 0.6, h * 0.6);

        gc.setStroke(Color.web("#7fe8ff"));
        gc.setLineWidth(1.0);
        gc.strokeRect(x + w * 0.2, y + h * 0.2, w * 0.6, h * 0.6);

        // Pulsująca zielona/czerwona dioda LED
        boolean blink = ((int) tick / 20) % 2 == 0;
        gc.setFill(sensor.isOperational() ? (blink ? Color.web("#2ed573") : Color.web("#006266")) : Color.web("#ff3860"));
        gc.fillOval(x + w * 0.35, y + h * 0.35, w * 0.3, h * 0.3);
    }

    private void renderShelf(GraphicsContext gc, Shelf shelf, double x, double y, double w, double h) {
        // Rama regału (stalowe podpory)
        gc.setFill(Color.web("#1e2d3d"));
        gc.fillRect(x + 1, y + 1, w - 2, h - 2);

        gc.setStroke(Color.web("#4b6584"));
        gc.setLineWidth(1.5);
        gc.strokeRect(x + 1, y + 1, w - 2, h - 2);

        // Kartony / skrzynie z towarem
        int boxCount = (int) (shelf.getWidth() * 2.5);
        double boxW = (w - 6) / boxCount;
        for (int i = 0; i < boxCount; i++) {
            if (i < (int) (boxCount * shelf.getOccupancyRatio())) {
                Color boxColor = (i % 2 == 0) ? Color.web("#f39c12") : Color.web("#e67e22");
                if (shelf.getZoneId() == ZoneId.PHARMA_COLD) {
                    boxColor = (i % 2 == 0) ? Color.web("#00cec9") : Color.web("#81ecec");
                } else if (shelf.getZoneId() == ZoneId.FREEZER || shelf.getZoneId() == ZoneId.DEEP_FREEZE) {
                    boxColor = (i % 2 == 0) ? Color.web("#74b9ff") : Color.web("#0984e3");
                }
                gc.setFill(boxColor);
                gc.fillRect(x + 3 + i * boxW, y + 3, boxW - 2, h - 6);
            }
        }
    }

    private void renderPallet(GraphicsContext gc, Pallet pallet, double x, double y, double w, double h) {
        // Drewniana paleta euro
        gc.setFill(Color.web("#83582c"));
        gc.fillRect(x + 2, y + 2, w - 4, h - 4);

        // Deski palety
        gc.setStroke(Color.web("#4d3419"));
        gc.setLineWidth(1.0);
        gc.strokeLine(x + 2, y + h * 0.35, x + w - 2, y + h * 0.35);
        gc.strokeLine(x + 2, y + h * 0.70, x + w - 2, y + h * 0.70);

        // Karton ładunku na środku
        gc.setFill(Color.web("#f1c40f"));
        gc.fillRect(x + 5, y + 5, w - 10, h - 10);
        gc.setStroke(Color.web("#d35400"));
        gc.strokeRect(x + 5, y + 5, w - 10, h - 10);
    }

    private void renderHoverAndSelection(GraphicsContext gc, WarehouseMap map, double tick) {
        // 1. Podświetlenie po najechaniu myszą
        if (hoverTileX >= 0 && hoverTileX < WarehouseMap.MAP_WIDTH &&
            hoverTileY >= 0 && hoverTileY < WarehouseMap.MAP_HEIGHT) {

            double hx = offsetX + hoverTileX * tileSize;
            double hy = offsetY + hoverTileY * tileSize;

            MapObject hoveredObj = map.getObjectAt(hoverTileX, hoverTileY);
            if (hoveredObj != null) {
                // Podświetlenie całego obiektu
                double ox = offsetX + hoveredObj.getX() * tileSize;
                double oy = offsetY + hoveredObj.getY() * tileSize;
                double ow = hoveredObj.getWidth() * tileSize;
                double oh = hoveredObj.getHeight() * tileSize;

                gc.setStroke(Color.web("#00f0ff", 0.9));
                gc.setLineWidth(2.0);
                gc.strokeRect(ox, oy, ow, oh);
            } else {
                // Podświetlenie pojedynczego kafelka
                gc.setStroke(Color.web("#7fe8ff", 0.6));
                gc.setLineWidth(1.5);
                gc.strokeRect(hx, hy, tileSize, tileSize);
            }
        }

        // 2. Wyróżnienie zaznaczonego obiektu
        if (selectedObject != null) {
            double sx = offsetX + selectedObject.getX() * tileSize;
            double sy = offsetY + selectedObject.getY() * tileSize;
            double sw = selectedObject.getWidth() * tileSize;
            double sh = selectedObject.getHeight() * tileSize;

            // Efekt pulsującej neonowej ramki wokół zaznaczonego obiektu
            double pulse = 0.6 + 0.4 * Math.sin(tick * 0.1);
            gc.setStroke(Color.web("#00f0ff", pulse));
            gc.setLineWidth(3.0);
            gc.strokeRect(sx - 1, sy - 1, sw + 2, sh + 2);
        }
    }

    private Color getFloorColorForZone(ZoneId zoneId, boolean alternate) {
        switch (zoneId) {
            case FREEZER:
                return alternate ? Color.web("#102238") : Color.web("#0d1b2d");
            case DEEP_FREEZE:
                return alternate ? Color.web("#091d30") : Color.web("#061626");
            case FOOD_COLD:
                return alternate ? Color.web("#0c2923") : Color.web("#09211c");
            case PHARMA_COLD:
                return alternate ? Color.web("#1e1733") : Color.web("#181229");
            case DRY_STORAGE:
                return alternate ? Color.web("#261e14") : Color.web("#1f1810");
            case CORRIDOR:
            default:
                return alternate ? Color.web("#131a24") : Color.web("#10151e");
        }
    }

    private Color getHeatmapColor(double temp) {
        if (temp <= -25.0) return Color.web("#0984e3", 0.5);
        if (temp <= -18.0) return Color.web("#00cec9", 0.5);
        if (temp <= 6.0) return Color.web("#00b894", 0.5);
        if (temp <= 15.0) return Color.web("#fdcb6e", 0.5);
        return Color.web("#d63031", 0.5);
    }

    public int screenToTileX(double screenX) {
        return (int) Math.floor((screenX - offsetX) / tileSize);
    }

    public int screenToTileY(double screenY) {
        return (int) Math.floor((screenY - offsetY) / tileSize);
    }

    public void setHoverTile(int x, int y) {
        this.hoverTileX = x;
        this.hoverTileY = y;
    }

    public void setSelectedObject(MapObject obj) { this.selectedObject = obj; }
    public void setSelectedZone(StorageZone zone) { this.selectedZone = zone; }
    public void toggleHeatmap() { this.showHeatmap = !this.showHeatmap; }
    public boolean isShowHeatmap() { return showHeatmap; }
}

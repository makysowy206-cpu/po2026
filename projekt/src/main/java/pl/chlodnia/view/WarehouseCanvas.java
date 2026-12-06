package pl.chlodnia.view;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import pl.chlodnia.model.MapObject;
import pl.chlodnia.model.StorageZone;
import pl.chlodnia.model.WarehouseMap;

import java.util.function.Consumer;

/**
 * Komponent JavaFX Canvas osadzający interaktywną mapę chłodni 2D.
 * Obsługuje wejście myszy (hover, click) oraz pętlę renderowania (AnimationTimer).
 */
public class WarehouseCanvas extends Canvas {

    private final WarehouseMap map;
    private final WarehouseRenderer renderer;
    private AnimationTimer renderLoop;
    private double animationTick = 0;

    // Słuchacze zdarzeń interakcji
    private Consumer<MapObject> onObjectClicked;
    private Consumer<StorageZone> onZoneClicked;

    public WarehouseCanvas(WarehouseMap map) {
        super(800, 520);
        this.map = map;
        this.renderer = new WarehouseRenderer();

        initializeListeners();
        startRenderLoop();
    }

    private void initializeListeners() {
        // Obsługa najechania myszą (Hover)
        setOnMouseMoved(e -> {
            int tx = renderer.screenToTileX(e.getX());
            int ty = renderer.screenToTileY(e.getY());
            renderer.setHoverTile(tx, ty);
        });

        // Czyszczenie wskaźnika hover po opuszczeniu canvasu
        setOnMouseExited(e -> renderer.setHoverTile(-1, -1));

        // Obsługa kliknięcia (Click)
        setOnMouseClicked(e -> {
            int tx = renderer.screenToTileX(e.getX());
            int ty = renderer.screenToTileY(e.getY());

            MapObject clickedObj = map.getObjectAt(tx, ty);
            if (clickedObj != null) {
                renderer.setSelectedObject(clickedObj);
                renderer.setSelectedZone(null);
                if (onObjectClicked != null) {
                    onObjectClicked.accept(clickedObj);
                }
                return;
            }

            StorageZone clickedZone = map.getZoneAt(tx, ty);
            if (clickedZone != null) {
                renderer.setSelectedZone(clickedZone);
                renderer.setSelectedObject(null);
                if (onZoneClicked != null) {
                    onZoneClicked.accept(clickedZone);
                }
            } else {
                renderer.setSelectedObject(null);
                renderer.setSelectedZone(null);
            }
        });
    }

    private void startRenderLoop() {
        renderLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                animationTick++;
                GraphicsContext gc = getGraphicsContext2D();
                renderer.render(gc, map, getWidth(), getHeight(), animationTick);
            }
        };
        renderLoop.start();
    }

    public void stopRenderLoop() {
        if (renderLoop != null) {
            renderLoop.stop();
        }
    }

    public void setOnObjectClicked(Consumer<MapObject> onObjectClicked) {
        this.onObjectClicked = onObjectClicked;
    }

    public void setOnZoneClicked(Consumer<StorageZone> onZoneClicked) {
        this.onZoneClicked = onZoneClicked;
    }

    public WarehouseRenderer getRenderer() {
        return renderer;
    }

    @Override
    public boolean isResizable() {
        return true;
    }

    @Override
    public double prefWidth(double height) {
        return getWidth();
    }

    @Override
    public double prefHeight(double width) {
        return getHeight();
    }
}

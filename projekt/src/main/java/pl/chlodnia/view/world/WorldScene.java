package pl.chlodnia.view.world;

import javafx.geometry.Point3D;
import javafx.scene.*;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.Sphere;
import pl.chlodnia.model.*;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.simulation.SimulationEngine;

import java.util.*;
import java.util.function.Consumer;

/**
 * Świat 3D chłodni pierścieniowej FROSTNET: Rdzeń w centrum, trzy pierścienie sektorów,
 * cykl dnia i nocy zależny od zegara gry i pogody, technicy oraz znaczniki tasków.
 */
public class WorldScene {

    private final SimulationEngine engine;
    private final WarehouseMap map;
    private final Group root = new Group();
    private final SubScene subScene;
    private final CameraRig rig = new CameraRig();
    private final ParticleSystem particles = new ParticleSystem();
    private final CoreView coreView;
    private final Group sectorLayer = new Group();
    private final Group markerLayer = new Group();
    private final Group crewLayer = new Group();
    private final Map<Object, SectorView> viewsByTarget = new HashMap<>();
    private final List<SectorView> sectorViews = new ArrayList<>();
    private final Map<MaintenanceTask, TaskMarkerView> markers = new HashMap<>();
    private final Map<MaintenanceTask, TechnicianView> busyTechs = new HashMap<>();
    private final List<TechnicianView> idleTechs = new ArrayList<>();

    private final AmbientLight ambient = new AmbientLight(Color.web("#8090a0"));
    private final PointLight sun = new PointLight(Color.web("#fff1d6"));
    private final PointLight coreLight = new PointLight(Color.web("#7fe9ff"));
    private final PhongMaterial streetLampMat = Materials.glow(Color.web("#ffcf7a"));

    private Consumer<Object> onSelect = o -> {};
    private Consumer<Object> onHover = o -> {};
    private SectorView selectedView, hoveredView;
    private boolean heatmap;
    private double time;

    public WorldScene(SimulationEngine engine) {
        this.engine = engine;
        this.map = engine.getMap();
        this.coreView = new CoreView(map.getFrostCore());

        subScene = new SubScene(root, 1280, 720, true, SceneAntialiasing.BALANCED);
        rig.attach(subScene);

        buildTerrain();
        rebuildSectors();

        sun.setTranslateY(-1400);
        coreLight.setTranslateY(-140);
        coreLight.setMaxRange(520);
        root.getChildren().addAll(rig.getPivot(), ambient, sun, coreLight, sectorLayer, coreView,
                markerLayer, crewLayer, particles);

        subScene.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.isStillSincePress()) {
                Object target = findTarget(e.getPickResult().getIntersectedNode());
                onSelect.accept(target);
            }
        });
        subScene.addEventHandler(MouseEvent.MOUSE_MOVED, e -> {
            Object target = findTarget(e.getPickResult().getIntersectedNode());
            SectorView v = viewFor(target);
            if (v != hoveredView) {
                if (hoveredView != null) hoveredView.setHovered(false);
                hoveredView = v;
                if (v != null) v.setHovered(true);
            }
            onHover.accept(target);
        });
    }

    private void buildTerrain() {
        Cylinder snow = new Cylinder(WorldGeometry.GROUND_RADIUS, 4);
        snow.setTranslateY(2);
        snow.setMaterial(Materials.solid("#d3dee6"));

        Cylinder plaza = new Cylinder(WorldGeometry.WALL_RADIUS, 1.2);
        plaza.setTranslateY(-0.4);
        plaza.setMaterial(Materials.solid("#2a3037"));

        MeshView wall = MeshFactory.ring(WorldGeometry.WALL_RADIUS, WorldGeometry.WALL_RADIUS + 14, 30, 96);
        wall.setMaterial(Materials.metal("#343c44"));
        MeshView wallCap = MeshFactory.ring(WorldGeometry.WALL_RADIUS - 2, WorldGeometry.WALL_RADIUS + 16, 3, 96);
        wallCap.setTranslateY(-30);
        wallCap.setMaterial(Materials.metal("#b57c2e"));

        // Zaspy śniegu za murem
        Group drifts = new Group();
        Random r = new Random(3);
        for (int i = 0; i < 40; i++) {
            Sphere drift = new Sphere(20 + r.nextDouble() * 30, 10);
            Point3D p = WorldGeometry.polar(WorldGeometry.WALL_RADIUS + 50 + r.nextDouble() * 110, r.nextDouble() * 360);
            drift.setTranslateX(p.getX());
            drift.setTranslateZ(p.getZ());
            drift.setScaleY(0.3);
            drift.setMaterial(Materials.solid("#e8f0f5"));
            drifts.getChildren().add(drift);
        }

        // Latarnie wzdłuż dróg między pierścieniami
        Group lamps = new Group();
        double[] radii = {(WorldGeometry.RING_OUTER[0] + WorldGeometry.RING_INNER[1]) / 2,
                (WorldGeometry.RING_OUTER[1] + WorldGeometry.RING_INNER[2]) / 2};
        for (double rad : radii) {
            for (int a = 0; a < 360; a += 30) {
                Point3D p = WorldGeometry.polar(rad, a + 15);
                Cylinder pole = new Cylinder(1.2, 22);
                pole.setTranslateX(p.getX());
                pole.setTranslateZ(p.getZ());
                pole.setTranslateY(-11);
                pole.setMaterial(Materials.metal("#2b3238"));
                Sphere bulb = new Sphere(3);
                bulb.setTranslateX(p.getX());
                bulb.setTranslateZ(p.getZ());
                bulb.setTranslateY(-24);
                bulb.setMaterial(streetLampMat);
                lamps.getChildren().addAll(pole, bulb);
            }
        }
        for (Node n : List.of(snow, plaza, wall, wallCap, drifts, lamps)) n.setMouseTransparent(true);
        root.getChildren().addAll(snow, plaza, wall, wallCap, drifts, lamps);
    }

    /** Odtwarza widoki sektorów (po budowie). */
    public void rebuildSectors() {
        sectorLayer.getChildren().clear();
        sectorViews.clear();
        viewsByTarget.clear();
        for (RingSector s : map.getSectors()) {
            SectorView v;
            if (s.getZone() != null) {
                v = new ZoneView(s, s.getZone());
                viewsByTarget.put(s.getZone(), v);
                if (s.getBuilding() != null) viewsByTarget.put(s.getBuilding(), v);
            } else if (s.getBuilding() != null) {
                v = new BuildingView(s, s.getBuilding());
                viewsByTarget.put(s.getBuilding(), v);
            } else {
                v = new EmptySectorView(s);
            }
            viewsByTarget.put(s, v);
            sectorViews.add(v);
            sectorLayer.getChildren().add(v);
        }
        coreView.rebuildPipes(map);
        selectedView = null;
        hoveredView = null;
    }

    /** Aktualizacja co klatkę (wątek JavaFX). */
    public void update(double dt) {
        time += dt;
        double hour = engine.getCurrentDaySeconds() / 3600.0;
        double daylight = Math.max(0, Math.sin((hour - 6) / 12 * Math.PI));
        applyLighting(daylight, hour);

        FrameInfo f = new FrameInfo(time, dt, heatmap, daylight, particles);
        coreView.update(f);
        coreLight.setColor(coreView.getLightColor());
        for (SectorView v : sectorViews) v.update(f);
        syncMarkers(f);
        syncTechnicians();
        particles.update(dt);
    }

    private void applyLighting(double daylight, double hour) {
        WeatherCondition w = engine.getWeatherForecast().getDay(engine.getCurrentDay()).getCondition();
        Color daySky;
        switch (w) {
            case HEAT_WAVE: daySky = Color.web("#e9b98a"); break;
            case EXTREME_HEAT_WAVE: daySky = Color.web("#e98d5f"); break;
            case GRID_BROWNOUT: daySky = Color.web("#8b8f98"); break;
            case NIGHT_CHILL: daySky = Color.web("#88a5c2"); break;
            default: daySky = Color.web("#a8c3d4");
        }
        Color nightSky = Color.web("#060a14");
        double dusk = Math.max(0, 1 - Math.abs(daylight - 0.15) * 6); // pomarańczowy zmierzch/świt
        Color sky = Materials.lerp(nightSky, daySky, Math.pow(daylight, 0.6));
        sky = Materials.lerp(sky, Color.web("#d9774a"), dusk * 0.35);
        subScene.setFill(sky);

        Color amb = Materials.lerp(Color.web("#283652"), Color.web("#b7b2aa"), daylight);
        ambient.setColor(amb);
        sun.setColor(Materials.lerp(Color.web("#000000"), Color.web("#fff0d8"), daylight));
        Point3D sp = WorldGeometry.polar(900, hour / 24.0 * 360 + 90);
        sun.setTranslateX(sp.getX());
        sun.setTranslateZ(sp.getZ());

        Materials.setGlow(streetLampMat, Materials.lerp(Color.web("#ffcf7a"), Color.web("#6b6355"), daylight));
    }

    private void syncMarkers(FrameInfo f) {
        List<MaintenanceTask> tasks = engine.getCrewManager().getActiveTasks();
        Set<MaintenanceTask> alive = new HashSet<>(tasks);
        markers.entrySet().removeIf(e -> {
            if (!alive.contains(e.getKey()) || !e.getKey().isOpen()) {
                markerLayer.getChildren().remove(e.getValue());
                return true;
            }
            return false;
        });
        Map<Object, Integer> stacked = new HashMap<>();
        for (MaintenanceTask t : tasks) {
            if (!markers.containsKey(t) && t.isOpen()) {
                Point3D p = positionOfTask(t);
                SectorView sv = viewFor(map.getZoneById(t.getZoneId()));
                Object key = sv != null ? sv : "core";
                int stack = stacked.merge(key, 1, Integer::sum) - 1;
                double h = (sv != null ? sv.getMarkerHeight() : 150) + stack * 22;
                TaskMarkerView m = new TaskMarkerView(t, p.getX() + stack * 6, p.getZ(), h);
                markers.put(t, m);
                markerLayer.getChildren().add(m);
            }
        }
        for (TaskMarkerView m : markers.values()) m.update(f);
    }

    private void syncTechnicians() {
        List<MaintenanceTask> assigned = new ArrayList<>();
        for (MaintenanceTask t : engine.getCrewManager().getActiveTasks()) {
            if (t.isAssignedToCrew() && t.isOpen()) assigned.add(t);
        }
        busyTechs.entrySet().removeIf(e -> {
            if (!assigned.contains(e.getKey())) {
                crewLayer.getChildren().remove(e.getValue());
                return true;
            }
            return false;
        });
        for (MaintenanceTask t : assigned) {
            TechnicianView tv = busyTechs.computeIfAbsent(t, k -> {
                TechnicianView v = new TechnicianView();
                crewLayer.getChildren().add(v);
                return v;
            });
            Point3D target = positionOfTask(t);
            Point3D home = homeFor(target);
            double walk = t.getProgress() / 0.2; // pierwsze 20% pracy to dojście
            if (walk < 1) {
                Point3D p = TechnicianView.lerp(home, target, walk);
                tv.place(p.getX(), p.getZ(), true, time);
            } else {
                double a = time * 0.8 + t.hashCode() % 7;
                tv.place(target.getX() + Math.cos(a) * 14, target.getZ() + Math.sin(a) * 14, false, time);
            }
        }
        // Wolni technicy czekają przy Rdzeniu
        int idle = engine.getCrewManager().getAvailableTechnicians();
        while (idleTechs.size() < idle) {
            TechnicianView v = new TechnicianView();
            idleTechs.add(v);
            crewLayer.getChildren().add(v);
        }
        while (idleTechs.size() > idle) {
            crewLayer.getChildren().remove(idleTechs.remove(idleTechs.size() - 1));
        }
        for (int i = 0; i < idleTechs.size(); i++) {
            Point3D p = WorldGeometry.polar(WorldGeometry.CORE_RADIUS + 24, 200 + i * 22);
            idleTechs.get(i).place(p.getX(), p.getZ(), false, time + i);
        }
    }

    /** Najbliższy warsztat (albo Rdzeń) jako punkt startowy technika. */
    private Point3D homeFor(Point3D target) {
        Point3D best = WorldGeometry.polar(WorldGeometry.CORE_RADIUS + 24, 200);
        double bestD = best.distance(target);
        for (Building b : map.getBuildings()) {
            if (b instanceof Workshop) {
                Point3D p = WorldGeometry.sectorCenter(b.getSector());
                if (p.distance(target) < bestD) {
                    best = p;
                    bestD = p.distance(target);
                }
            }
        }
        return best;
    }

    /** Położenie obiektu, którego dotyczy task (na ziemi). */
    public Point3D positionOfTask(MaintenanceTask t) {
        if (t.getTargetObjectId().equals(map.getFrostCore().getId())) {
            return WorldGeometry.polar(WorldGeometry.CORE_RADIUS + 20, 45);
        }
        RingSector s = map.getSectorOfZone(t.getZoneId());
        return s != null ? WorldGeometry.sectorCenter(s) : Point3D.ZERO;
    }

    /** Położenie dowolnego zaznaczalnego obiektu. */
    public Point3D positionOf(Object o) {
        if (o instanceof MaintenanceTask) return positionOfTask((MaintenanceTask) o);
        SectorView v = viewFor(o);
        return v != null ? WorldGeometry.sectorCenter(v.getSector()) : Point3D.ZERO;
    }

    private static Object findTarget(Node n) {
        while (n != null) {
            if (n.getUserData() != null) return n.getUserData();
            n = n.getParent();
        }
        return null;
    }

    private SectorView viewFor(Object target) {
        if (target instanceof MaintenanceTask) {
            return viewFor(map.getZoneById(((MaintenanceTask) target).getZoneId()));
        }
        return target == null ? null : viewsByTarget.get(target);
    }

    public void setSelection(Object target) {
        if (selectedView != null) selectedView.setSelected(false);
        selectedView = viewFor(target);
        if (selectedView != null) selectedView.setSelected(true);
    }

    public void focusOn(Object target) {
        Point3D p = positionOf(target);
        rig.focusOn(p.getX(), p.getZ());
    }

    public void bindSize(javafx.beans.value.ObservableDoubleValue w, javafx.beans.value.ObservableDoubleValue h) {
        subScene.widthProperty().bind(w);
        subScene.heightProperty().bind(h);
    }

    public void setOnSelect(Consumer<Object> c) { this.onSelect = c; }
    public void setOnHover(Consumer<Object> c) { this.onHover = c; }
    public void toggleHeatmap() { heatmap = !heatmap; }
    public boolean isHeatmap() { return heatmap; }
    public SubScene getSubScene() { return subScene; }
    public CameraRig getCameraRig() { return rig; }
}

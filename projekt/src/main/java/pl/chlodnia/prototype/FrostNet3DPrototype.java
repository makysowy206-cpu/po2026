package pl.chlodnia.prototype;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.*;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.Sphere;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.transform.Rotate;
import javafx.stage.Stage;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Prosty prototyp scenerii 3D (kamera 3D + tekstury 2D i billboardy maszyn)
 * w stylu gry Frostpunk 1 dla systemu FROSTNET.
 *
 * Uruchamianie:
 * mvn javafx:run "-Djavafx.mainClass=pl.chlodnia.prototype.FrostNet3DPrototype"
 */
public class FrostNet3DPrototype extends Application {

    private static final double FLOOR_RADIUS = 360.0;

    // Kamera 3D (rig orbitalny)
    private final Group cameraPivot = new Group();
    private final Rotate yawRotate = new Rotate(25, Rotate.Y_AXIS);
    private final Rotate pitchRotate = new Rotate(-46, Rotate.X_AXIS);
    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private double cameraDistance = 680.0;
    private double lastMouseX;
    private double lastMouseY;
    private boolean autoOrbit = false;

    // Stan symulacji prototypu
    private int powerLevel = 2;
    private boolean overdrive = false;
    private double coreStress = 18.0;

    // Elementy sceny wymagające aktualizacji
    private final List<Rotate> billboardYawRotations = new ArrayList<>();
    private final List<Rotate> coreFanRotations = new ArrayList<>();
    private final List<SteamPuff> steamPuffs = new ArrayList<>();
    private final List<PhongMaterial> pipeMaterials = new ArrayList<>();
    private PhongMaterial coreGlowMaterial;
    private PointLight coreLight;
    private Image normalCoreGlowTex;
    private Image overdriveCoreGlowTex;

    // HUD
    private Label statusLabel;
    private Button overdriveBtn;
    private final Button[] powerBtns = new Button[5];

    private static class SteamPuff {
        final Sphere node;
        final double baseX;
        final double baseZ;
        double age;
        final double speed;

        SteamPuff(Sphere node, double baseX, double baseZ, double age, double speed) {
            this.node = node;
            this.baseX = baseX;
            this.baseZ = baseZ;
            this.age = age;
            this.speed = speed;
        }
    }

    @Override
    public void start(Stage stage) {
        Group root3D = build3DScene();

        SubScene subScene = new SubScene(root3D, 1280, 720, true, SceneAntialiasing.BALANCED);
        subScene.setFill(Color.web("#0c1116"));
        subScene.setCamera(camera);

        BorderPane hudOverlay = buildHudOverlay();
        hudOverlay.setPickOnBounds(false);

        StackPane root = new StackPane(subScene, hudOverlay);
        subScene.widthProperty().bind(root.widthProperty());
        subScene.heightProperty().bind(root.heightProperty());

        Scene scene = new Scene(root, 1280, 768);
        attachCameraControls(subScene, scene);

        stage.setTitle("FROSTNET // Prototyp Scenerii 3D (Kamera 3D + Tekstury 2D)");
        stage.setScene(scene);
        stage.show();

        startAnimationLoop();
    }

    private Group build3DScene() {
        Group world = new Group();

        // 1. Konfiguracja kamery 3D
        camera.setNearClip(1.0);
        camera.setFarClip(4000.0);
        camera.setFieldOfView(42.0);
        camera.setTranslateZ(-cameraDistance);

        cameraPivot.getTransforms().addAll(yawRotate, pitchRotate);
        cameraPivot.getChildren().add(camera);
        world.getChildren().add(cameraPivot);

        // 2. Światła: zimne światło otoczenia + dynamiczne światło Rdzenia FrostNet
        AmbientLight ambient = new AmbientLight(Color.web("#7b93a8"));
        coreLight = new PointLight(Color.web("#7fe8ff"));
        coreLight.setTranslateY(-55);
        world.getChildren().addAll(ambient, coreLight);

        // 3. Okrągła posadzka z teksturą 2D (układ pierścieni i kręgów)
        MeshView floorDisc = createTexturedCircularFloor(FLOOR_RADIUS, 48);
        world.getChildren().add(floorDisc);

        // Ciemna podstawa pod dyskiem (efekt studni/platformy jak we Frostpunku)
        Cylinder basePlinth = new Cylinder(FLOOR_RADIUS + 10, 26);
        basePlinth.setTranslateY(14);
        basePlinth.setMaterial(new PhongMaterial(Color.web("#141920")));
        world.getChildren().add(basePlinth);

        // 4. Centralny Rdzeń FrostNet 3D + promieniste rurociągi
        world.getChildren().add(buildFrostCoreAssembly());
        world.getChildren().add(buildRadialPipes());

        // 5. Prowizoryczne modele maszyn jako stojące billboardy z teksturami 2D
        populate2DBillboardMachines(world);

        // 6. Proste cząsteczki pary 3D nad Rdzeniem
        buildSteamPuffs(world);

        return world;
    }

    private MeshView createTexturedCircularFloor(double radius, int segments) {
        TriangleMesh mesh = new TriangleMesh();
        mesh.getPoints().addAll(0f, 0f, 0f);
        mesh.getTexCoords().addAll(0.5f, 0.5f);

        for (int i = 0; i <= segments; i++) {
            double theta = (i * 2.0 * Math.PI) / segments;
            float x = (float) (radius * Math.cos(theta));
            float z = (float) (radius * Math.sin(theta));
            float u = (float) (0.5 + 0.5 * Math.cos(theta));
            float v = (float) (0.5 + 0.5 * Math.sin(theta));
            mesh.getPoints().addAll(x, 0f, z);
            mesh.getTexCoords().addAll(u, v);
        }

        for (int i = 1; i <= segments; i++) {
            mesh.getFaces().addAll(0, 0, i, i, i + 1, i + 1);
        }

        MeshView disc = new MeshView(mesh);
        disc.setCullFace(CullFace.NONE);

        PhongMaterial floorMat = new PhongMaterial();
        floorMat.setDiffuseMap(loadOrCreateFloorTexture());
        floorMat.setSpecularColor(Color.web("#2a3540"));
        floorMat.setSpecularPower(18.0);
        disc.setMaterial(floorMat);
        return disc;
    }

    private Group buildFrostCoreAssembly() {
        Group coreGroup = new Group();

        // Zewnętrzny mosiężno-żelazny pierścień podstawy
        Cylinder outerRim = new Cylinder(54, 14);
        outerRim.setTranslateY(-7);
        PhongMaterial brassMat = new PhongMaterial(Color.web("#b57c2e"));
        brassMat.setSpecularColor(Color.web("#ffd58a"));
        outerRim.setMaterial(brassMat);

        // Świecąca komora Rdzenia (tekstura 2D self-illumination)
        normalCoreGlowTex = createCoreGlowTexture(false);
        overdriveCoreGlowTex = createCoreGlowTexture(true);

        coreGlowMaterial = new PhongMaterial(Color.WHITE);
        coreGlowMaterial.setDiffuseMap(normalCoreGlowTex);
        coreGlowMaterial.setSelfIlluminationMap(normalCoreGlowTex);

        Cylinder coreBody = new Cylinder(38, 46);
        coreBody.setTranslateY(-28);
        coreBody.setMaterial(coreGlowMaterial);

        // Górna korona z mosiądzu
        Cylinder topCap = new Cylinder(44, 8);
        topCap.setTranslateY(-54);
        topCap.setMaterial(brassMat);

        // Obracające się łopatki turbiny nad Rdzeniem
        Group turbine = new Group();
        turbine.setTranslateY(-60);
        Rotate turbineRot = new Rotate(0, Rotate.Y_AXIS);
        turbine.getTransforms().add(turbineRot);
        coreFanRotations.add(turbineRot);

        PhongMaterial steelMat = new PhongMaterial(Color.web("#5e7080"));
        Box blade1 = new Box(72, 4, 8);
        Box blade2 = new Box(8, 4, 72);
        blade1.setMaterial(steelMat);
        blade2.setMaterial(steelMat);
        turbine.getChildren().addAll(blade1, blade2);

        coreGroup.getChildren().addAll(outerRim, coreBody, topCap, turbine);
        return coreGroup;
    }

    private Group buildRadialPipes() {
        Group pipes = new Group();
        for (int i = 0; i < 6; i++) {
            double angleDeg = i * 60.0;
            double angleRad = Math.toRadians(angleDeg);

            Cylinder pipe = new Cylinder(4.5, FLOOR_RADIUS - 70);
            pipe.setRotationAxis(Rotate.Z_AXIS);
            pipe.setRotate(90);

            Group spoke = new Group(pipe);
            double midR = (FLOOR_RADIUS + 40) / 2.0;
            spoke.setTranslateX(Math.cos(angleRad) * midR);
            spoke.setTranslateZ(Math.sin(angleRad) * midR);
            spoke.setTranslateY(-6);
            spoke.setRotationAxis(Rotate.Y_AXIS);
            spoke.setRotate(-angleDeg);

            PhongMaterial mat = new PhongMaterial(Color.web("#c88a36"));
            mat.setSpecularColor(Color.web("#f5c77e"));
            pipe.setMaterial(mat);
            pipeMaterials.add(mat);

            pipes.getChildren().add(spoke);
        }
        return pipes;
    }

    private void populate2DBillboardMachines(Group world) {
        Image evapTex = createEvaporatorSpriteTexture();
        Image rackTex = createRackSpriteTexture();
        Image doorTex = createAirlockDoorSpriteTexture();
        Image sensorTex = createSensorSpriteTexture();

        // Pierścień I (wewnętrzny): Parowniki i Regały
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(i * 60.0 + 30.0);
            world.getChildren().add(createBillboard(evapTex, 48, 36, Math.cos(ang) * 125, Math.sin(ang) * 125));
            world.getChildren().add(createBillboard(sensorTex, 26, 36, Math.cos(ang + 0.25) * 145, Math.sin(ang + 0.25) * 145));
        }

        // Pierścień II (środkowy): Regały wysokiego składowania
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45.0 + 18.0);
            world.getChildren().add(createBillboard(rackTex, 46, 44, Math.cos(ang) * 218, Math.sin(ang) * 218));
        }

        // Pierścień III (zewnętrzny): Śluzy dokowe z kurtynami
        for (int i = 0; i < 4; i++) {
            double ang = Math.toRadians(i * 90.0 + 45.0);
            world.getChildren().add(createBillboard(doorTex, 52, 50, Math.cos(ang) * 310, Math.sin(ang) * 310));
        }
    }

    private Group createBillboard(Image sprite2D, double width, double height, double x, double z) {
        TriangleMesh quad = new TriangleMesh();
        float hw = (float) (width / 2.0);
        float h = (float) height;
        quad.getPoints().addAll(
                -hw, -h, 0f,
                 hw, -h, 0f,
                 hw,  0f, 0f,
                -hw,  0f, 0f
        );
        quad.getTexCoords().addAll(
                0f, 0f,
                1f, 0f,
                1f, 1f,
                0f, 1f
        );
        quad.getFaces().addAll(
                0, 0, 1, 1, 2, 2,
                0, 0, 2, 2, 3, 3
        );

        MeshView view = new MeshView(quad);
        view.setCullFace(CullFace.NONE);

        PhongMaterial mat = new PhongMaterial(Color.WHITE);
        mat.setDiffuseMap(sprite2D);
        mat.setSelfIlluminationMap(sprite2D);
        view.setMaterial(mat);

        Rotate billboardYaw = new Rotate(-yawRotate.getAngle(), Rotate.Y_AXIS);
        billboardYawRotations.add(billboardYaw);

        Group holder = new Group(view);
        holder.setTranslateX(x);
        holder.setTranslateZ(z);
        holder.getTransforms().add(billboardYaw);
        return holder;
    }

    private void buildSteamPuffs(Group world) {
        Random rnd = new Random(42);
        for (int i = 0; i < 18; i++) {
            Sphere puff = new Sphere(5 + rnd.nextDouble() * 5);
            PhongMaterial mat = new PhongMaterial(Color.web("#cde8f6", 0.35));
            puff.setMaterial(mat);
            double ang = rnd.nextDouble() * Math.PI * 2;
            double rad = 10 + rnd.nextDouble() * 24;
            SteamPuff sp = new SteamPuff(puff, Math.cos(ang) * rad, Math.sin(ang) * rad, rnd.nextDouble(), 0.35 + rnd.nextDouble() * 0.45);
            steamPuffs.add(sp);
            world.getChildren().add(puff);
        }
    }

    private BorderPane buildHudOverlay() {
        BorderPane hud = new BorderPane();
        hud.setPadding(new Insets(12));

        // Górny pasek w stylu Frostpunka
        HBox topBar = new HBox(16);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10, 16, 10, 16));
        topBar.setStyle("-fx-background-color: rgba(20, 24, 29, 0.88); -fx-border-color: #c88a36; -fx-border-width: 1.5px;");

        Label title = new Label("FROSTNET 3D // PROTOTYP SCENERII");
        title.setStyle("-fx-text-fill: #e0a952; -fx-font-family: 'Consolas', monospace; -fx-font-size: 14px; -fx-font-weight: bold;");

        Label weather = new Label("🌡 ZEWNĄTRZ: +36°C (FALA UPAŁÓW)");
        weather.setStyle("-fx-text-fill: #ff8c2b; -fx-font-family: 'Consolas', monospace; -fx-font-size: 12px; -fx-font-weight: bold; -fx-background-color: #2b1a12; -fx-padding: 4 10; -fx-border-color: #ff8c2b;");

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label controlsHint = new Label("Mysz: Obrót/Pochylenie 3D | Scroll: Zoom | W/S/A/D: Kamera");
        controlsHint.setStyle("-fx-text-fill: #a8d5e5; -fx-font-family: 'Consolas', monospace; -fx-font-size: 11px;");

        topBar.getChildren().addAll(title, weather, spacer, controlsHint);
        hud.setTop(topBar);

        // Dolny pasek sterowania Rdzeniem FrostNet
        HBox bottomBar = new HBox(10);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.setPadding(new Insets(10, 16, 10, 16));
        bottomBar.setStyle("-fx-background-color: rgba(20, 24, 29, 0.90); -fx-border-color: #c88a36; -fx-border-width: 1.5px;");

        Label powerLbl = new Label("MOC RDZENIA:");
        powerLbl.setStyle("-fx-text-fill: #d9cbb8; -fx-font-family: 'Consolas'; -fx-font-weight: bold;");
        bottomBar.getChildren().add(powerLbl);

        for (int lvl = 0; lvl <= 4; lvl++) {
            final int level = lvl;
            Button btn = new Button(lvl == 0 ? "WYŁ" : String.valueOf(lvl));
            btn.setOnAction(e -> {
                powerLevel = level;
                if (powerLevel == 0) overdrive = false;
                refreshCoreVisualState();
            });
            powerBtns[lvl] = btn;
            bottomBar.getChildren().add(btn);
        }

        overdriveBtn = new Button("🔥 OVERDRIVE: WYŁ");
        overdriveBtn.setOnAction(e -> {
            if (powerLevel == 0) powerLevel = 1;
            overdrive = !overdrive;
            refreshCoreVisualState();
        });

        Button orbitBtn = new Button("⟳ AUTO-OBRÓT");
        orbitBtn.setStyle(buttonStyle(false, "#a8d5e5"));
        orbitBtn.setOnAction(e -> {
            autoOrbit = !autoOrbit;
            orbitBtn.setStyle(buttonStyle(autoOrbit, "#a8d5e5"));
        });

        Button resetCamBtn = new Button("🎯 RESET KAMERY");
        resetCamBtn.setStyle(buttonStyle(false, "#d9cbb8"));
        resetCamBtn.setOnAction(e -> {
            yawRotate.setAngle(25);
            pitchRotate.setAngle(-46);
            cameraDistance = 680.0;
            camera.setTranslateZ(-cameraDistance);
            syncBillboards();
        });

        HBox bSpacer = new HBox();
        HBox.setHgrow(bSpacer, Priority.ALWAYS);

        statusLabel = new Label();
        statusLabel.setStyle("-fx-text-fill: #e8eef2; -fx-font-family: 'Consolas'; -fx-font-size: 12px;");

        bottomBar.getChildren().addAll(overdriveBtn, orbitBtn, resetCamBtn, bSpacer, statusLabel);
        hud.setBottom(bottomBar);

        refreshCoreVisualState();
        return hud;
    }

    private void refreshCoreVisualState() {
        for (int i = 0; i <= 4; i++) {
            powerBtns[i].setStyle(buttonStyle(powerLevel == i, "#c88a36"));
        }
        overdriveBtn.setText(overdrive ? "🔥 OVERDRIVE: AKTYWNY" : "🔥 OVERDRIVE: WYŁ");
        overdriveBtn.setStyle(buttonStyle(overdrive, "#ff4d3d"));

        if (coreGlowMaterial != null) {
            Image tex = overdrive ? overdriveCoreGlowTex : normalCoreGlowTex;
            coreGlowMaterial.setDiffuseMap(tex);
            coreGlowMaterial.setSelfIlluminationMap(tex);
            coreGlowMaterial.setDiffuseColor(powerLevel == 0 ? Color.web("#2b3844") : Color.WHITE);
        }
        if (coreLight != null) {
            coreLight.setColor(powerLevel == 0 ? Color.web("#2a3b4c") : (overdrive ? Color.web("#ff6238") : Color.web("#8ae4ff")));
        }
        for (PhongMaterial pm : pipeMaterials) {
            pm.setDiffuseColor(overdrive ? Color.web("#d94826") : Color.web("#c88a36"));
        }
        if (statusLabel != null) {
            statusLabel.setText(String.format("Moc: %d/4 | Overdrive: %s | Stres: %.0f%%",
                    powerLevel, overdrive ? "TAK" : "NIE", coreStress));
        }
    }

    private String buttonStyle(boolean active, String accentHex) {
        if (active) {
            return "-fx-background-color: " + accentHex + "; -fx-text-fill: #11151a; -fx-font-family: 'Consolas'; -fx-font-weight: bold; -fx-padding: 6 12; -fx-border-color: #ffffff; -fx-cursor: hand;";
        }
        return "-fx-background-color: #1c2229; -fx-text-fill: " + accentHex + "; -fx-font-family: 'Consolas'; -fx-font-weight: bold; -fx-padding: 6 12; -fx-border-color: " + accentHex + "; -fx-cursor: hand;";
    }

    private void attachCameraControls(SubScene subScene, Scene scene) {
        subScene.setOnMousePressed(e -> {
            lastMouseX = e.getSceneX();
            lastMouseY = e.getSceneY();
        });

        subScene.setOnMouseDragged(e -> {
            double dx = e.getSceneX() - lastMouseX;
            double dy = e.getSceneY() - lastMouseY;
            lastMouseX = e.getSceneX();
            lastMouseY = e.getSceneY();

            yawRotate.setAngle(yawRotate.getAngle() + dx * 0.4);
            double nextPitch = Math.max(-82.0, Math.min(-18.0, pitchRotate.getAngle() - dy * 0.35));
            pitchRotate.setAngle(nextPitch);
            syncBillboards();
        });

        subScene.setOnScroll(e -> {
            cameraDistance = Math.max(260.0, Math.min(1100.0, cameraDistance - e.getDeltaY() * 0.7));
            camera.setTranslateZ(-cameraDistance);
        });

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.A) yawRotate.setAngle(yawRotate.getAngle() - 4.0);
            if (e.getCode() == KeyCode.D) yawRotate.setAngle(yawRotate.getAngle() + 4.0);
            if (e.getCode() == KeyCode.W) pitchRotate.setAngle(Math.max(-82.0, pitchRotate.getAngle() - 3.0));
            if (e.getCode() == KeyCode.S) pitchRotate.setAngle(Math.min(-18.0, pitchRotate.getAngle() + 3.0));
            if (e.getCode() == KeyCode.SPACE) autoOrbit = !autoOrbit;
            syncBillboards();
        });
    }

    private void syncBillboards() {
        double yaw = yawRotate.getAngle();
        for (Rotate r : billboardYawRotations) {
            r.setAngle(yaw);
        }
    }

    private void startAnimationLoop() {
        AnimationTimer timer = new AnimationTimer() {
            private long lastNs = 0;

            @Override
            public void handle(long now) {
                if (lastNs == 0) {
                    lastNs = now;
                    return;
                }
                double dt = (now - lastNs) / 1_000_000_000.0;
                lastNs = now;

                if (autoOrbit) {
                    yawRotate.setAngle(yawRotate.getAngle() + 14.0 * dt);
                    syncBillboards();
                }

                // Obrót turbiny Rdzenia
                double rpm = powerLevel * (overdrive ? 120.0 : 65.0);
                for (Rotate r : coreFanRotations) {
                    r.setAngle((r.getAngle() + rpm * dt) % 360.0);
                }

                // Aktualizacja stresu w trybie Overdrive
                if (overdrive) {
                    coreStress = Math.min(100.0, coreStress + 2.5 * dt);
                } else {
                    coreStress = Math.max(0.0, coreStress - 1.25 * dt);
                }
                statusLabel.setText(String.format("Moc: %d/4 | Overdrive: %s | Stres: %.0f%%",
                        powerLevel, overdrive ? "TAK" : "NIE", coreStress));

                // Unosząca się para 3D
                for (SteamPuff sp : steamPuffs) {
                    sp.age += sp.speed * dt * (powerLevel == 0 ? 0.15 : (overdrive ? 1.8 : 1.0));
                    if (sp.age >= 1.0) sp.age = 0.0;
                    sp.node.setTranslateX(sp.baseX);
                    sp.node.setTranslateZ(sp.baseZ);
                    sp.node.setTranslateY(-55 - sp.age * 75);
                    double scale = (powerLevel == 0 ? 0.3 : 1.0) * (1.0 - sp.age * 0.65);
                    sp.node.setScaleX(scale);
                    sp.node.setScaleY(scale);
                    sp.node.setScaleZ(scale);
                }
            }
        };
        timer.start();
    }

    private Image loadOrCreateFloorTexture() {
        InputStream stream = getClass().getResourceAsStream("/textures/frostnet_floor.jpg");
        if (stream != null) {
            return new Image(stream);
        }
        return createFallbackFloorTexture();
    }

    private Image createFallbackFloorTexture() {
        Canvas c = new Canvas(512, 512);
        GraphicsContext gc = c.getGraphicsContext2D();
        gc.setFill(Color.web("#14181d"));
        gc.fillRect(0, 0, 512, 512);
        for (int r = 240; r >= 60; r -= 60) {
            gc.setStroke(Color.web("#c88a36"));
            gc.setLineWidth(4);
            gc.strokeOval(256 - r, 256 - r, r * 2, r * 2);
        }
        return c.snapshot(null, new WritableImage(512, 512));
    }

    private Image createCoreGlowTexture(boolean isOverdrive) {
        Canvas c = new Canvas(256, 128);
        GraphicsContext gc = c.getGraphicsContext2D();
        gc.setFill(Color.web("#181d22"));
        gc.fillRect(0, 0, 256, 128);
        gc.setFill(isOverdrive ? Color.web("#ff4d3d") : Color.web("#8ae4ff"));
        for (int x = 10; x < 256; x += 28) {
            gc.fillRect(x, 16, 16, 96);
        }
        gc.setStroke(Color.web("#c88a36"));
        gc.setLineWidth(6);
        gc.strokeRect(0, 0, 256, 128);
        return c.snapshot(null, new WritableImage(256, 128));
    }

    private Image createEvaporatorSpriteTexture() {
        Canvas c = new Canvas(128, 96);
        GraphicsContext gc = c.getGraphicsContext2D();
        gc.setFill(Color.web("#1d2630"));
        gc.fillRoundRect(6, 10, 116, 76, 8, 8);
        gc.setStroke(Color.web("#c88a36"));
        gc.setLineWidth(4);
        gc.strokeRoundRect(6, 10, 116, 76, 8, 8);
        gc.setFill(Color.web("#0f151b"));
        gc.fillOval(18, 24, 38, 38);
        gc.fillOval(72, 24, 38, 38);
        gc.setStroke(Color.web("#a8d5e5"));
        gc.setLineWidth(2.5);
        gc.strokeOval(18, 24, 38, 38);
        gc.strokeOval(72, 24, 38, 38);
        gc.setFill(Color.web("#e8f7ff", 0.55));
        gc.fillRect(10, 74, 108, 8);
        return snapshotTransparent(c);
    }

    private Image createRackSpriteTexture() {
        Canvas c = new Canvas(128, 128);
        GraphicsContext gc = c.getGraphicsContext2D();
        gc.setStroke(Color.web("#c88a36"));
        gc.setLineWidth(5);
        gc.strokeRect(10, 14, 108, 106);
        gc.strokeLine(10, 66, 118, 66);
        gc.setFill(Color.web("#4d8fb8"));
        gc.fillRect(18, 24, 40, 36);
        gc.setFill(Color.web("#7cc6e8"));
        gc.fillRect(68, 24, 42, 36);
        gc.setFill(Color.web("#a8702c"));
        gc.fillRect(18, 76, 44, 36);
        gc.fillRect(68, 76, 42, 36);
        return snapshotTransparent(c);
    }

    private Image createAirlockDoorSpriteTexture() {
        Canvas c = new Canvas(128, 128);
        GraphicsContext gc = c.getGraphicsContext2D();
        gc.setFill(Color.web("#252e38"));
        gc.fillRect(18, 12, 92, 112);
        gc.setStroke(Color.web("#c88a36"));
        gc.setLineWidth(5);
        gc.strokeRect(18, 12, 92, 112);
        gc.strokeLine(64, 14, 64, 122);
        gc.setFill(Color.web("#ff8c2b"));
        gc.fillOval(26, 20, 10, 10);
        gc.fillOval(92, 20, 10, 10);
        return snapshotTransparent(c);
    }

    private Image createSensorSpriteTexture() {
        Canvas c = new Canvas(64, 96);
        GraphicsContext gc = c.getGraphicsContext2D();
        gc.setFill(Color.web("#8c6228"));
        gc.fillRect(28, 34, 8, 58);
        gc.setFill(Color.web("#1c2229"));
        gc.fillOval(12, 8, 40, 40);
        gc.setStroke(Color.web("#e0a952"));
        gc.setLineWidth(3);
        gc.strokeOval(12, 8, 40, 40);
        gc.setFill(Color.web("#4ade80"));
        gc.fillOval(27, 23, 10, 10);
        return snapshotTransparent(c);
    }

    private Image snapshotTransparent(Canvas canvas) {
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        return canvas.snapshot(params, new WritableImage((int) canvas.getWidth(), (int) canvas.getHeight()));
    }

    public static void main(String[] args) {
        launch(args);
    }
}

package pl.chlodnia.view;

import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import pl.chlodnia.Main;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Menu Główne aplikacji stylizowane na niezależną grę indie 2D / pixel-art.
 * Zawiera animowane tło cząsteczkowe (kriogeniczny mróz), efekty świetlne,
 * interaktywne przyciski menu oraz okno modalne ustawień.
 */
public class MainMenu extends StackPane {

    private final Main app;
    private final Canvas backgroundCanvas;
    private AnimationTimer backgroundAnimation;
    private final List<CryoParticle> particles = new ArrayList<>();
    private final Random random = new Random();

    // Okno modalne ustawień
    private VBox settingsModal;

    public MainMenu(Main app) {
        this.app = app;
        this.backgroundCanvas = new Canvas(1280, 768);

        initializeBackground();
        initializeUI();
        startAnimation();
    }

    private void initializeBackground() {
        // Dopasowanie rozmiaru canvasu do kontenera
        backgroundCanvas.widthProperty().bind(widthProperty());
        backgroundCanvas.heightProperty().bind(heightProperty());

        // Inicjalizacja cząsteczek mrozu
        for (int i = 0; i < 120; i++) {
            particles.add(new CryoParticle(
                    random.nextDouble() * 1280,
                    random.nextDouble() * 768,
                    0.5 + random.nextDouble() * 2.0,
                    1 + random.nextInt(3),
                    0.2 + random.nextDouble() * 0.7
            ));
        }

        getChildren().add(backgroundCanvas);
    }

    private void initializeUI() {
        VBox menuContainer = new VBox(25);
        menuContainer.setAlignment(Pos.CENTER);
        menuContainer.setMaxWidth(600);
        menuContainer.setPadding(new Insets(30));
        menuContainer.setStyle("-fx-background-color: rgba(11, 16, 23, 0.85); -fx-border-color: #00f0ff; -fx-border-width: 2px; -fx-effect: dropshadow(three-pass-box, rgba(0,240,255,0.35), 25, 0, 0, 0);");

        // Tytuł gry
        Label titleLabel = new Label("KRIO-SYS");
        titleLabel.getStyleClass().add("game-title");

        Label subtitleLabel = new Label("SYSTEM ZARZĄDZANIA CHŁODNIĄ MAGAZYNOWĄ");
        subtitleLabel.getStyleClass().add("game-subtitle");

        Label tagLabel = new Label("• SIMULATION & COLD CHAIN MANAGEMENT •");
        tagLabel.setStyle("-fx-text-fill: #00e5a3; -fx-font-size: 11px; -fx-font-weight: bold; -fx-letter-spacing: 2px;");

        VBox headerBox = new VBox(6, titleLabel, subtitleLabel, tagLabel);
        headerBox.setAlignment(Pos.CENTER);

        // Kontener przycisków
        VBox buttonsBox = new VBox(15);
        buttonsBox.setAlignment(Pos.CENTER);
        buttonsBox.setPadding(new Insets(20, 0, 10, 0));

        Button newGameBtn = createMenuButton("▶  NOWA GRA");
        newGameBtn.setOnAction(e -> {
            stopAnimation();
            app.startGame();
        });

        Button continueBtn = createMenuButton("⌛  KONTYNUUJ");
        continueBtn.setOnAction(e -> {
            stopAnimation();
            app.startGame();
        });

        Button settingsBtn = createMenuButton("⚙  USTAWIENIA");
        settingsBtn.setOnAction(e -> toggleSettingsModal(true));

        Button exitBtn = createMenuButton("✖  WYJŚCIE");
        exitBtn.getStyleClass().add("pixel-btn-danger");
        exitBtn.setOnAction(e -> app.quit());

        buttonsBox.getChildren().addAll(newGameBtn, continueBtn, settingsBtn, exitBtn);

        // Stopka informacyjna
        Label footerLabel = new Label("Projekt Semestralny: Programowanie Obiektowe 2026\nWersja: v1.0.0-indie [JavaFX 21]");
        footerLabel.setStyle("-fx-text-fill: #4b6584; -fx-font-size: 11px; -fx-text-alignment: center;");

        menuContainer.getChildren().addAll(headerBox, buttonsBox, footerLabel);
        getChildren().add(menuContainer);

        // Przygotowanie ukrytego modalu ustawień
        buildSettingsModal();
    }

    private Button createMenuButton(String text) {
        Button btn = new Button(text);
        btn.getStyleClass().add("pixel-btn");
        btn.setPrefWidth(320);
        btn.setPrefHeight(45);
        return btn;
    }

    private void buildSettingsModal() {
        settingsModal = new VBox(20);
        settingsModal.setAlignment(Pos.CENTER);
        settingsModal.setMaxWidth(500);
        settingsModal.setMaxHeight(400);
        settingsModal.getStyleClass().add("retro-pane");
        settingsModal.setVisible(false);

        Label modalTitle = new Label("⚙  USTAWIENIA SYMULATORA");
        modalTitle.getStyleClass().add("retro-panel-header");

        CheckBox particlesCheck = new CheckBox("Efekty cząsteczkowe mrozu (Pixel Cryo)");
        particlesCheck.setSelected(true);
        particlesCheck.setStyle("-fx-text-fill: #e0f2fe;");

        CheckBox soundsCheck = new CheckBox("Dźwięki alarmów i agregatów chłodniczych");
        soundsCheck.setSelected(true);
        soundsCheck.setStyle("-fx-text-fill: #e0f2fe;");

        Label speedLabel = new Label("Domyślna prędkość upływu czasu symulacji:");
        speedLabel.setStyle("-fx-text-fill: #7fe8ff; -fx-font-size: 12px;");

        Slider speedSlider = new Slider(1, 5, 1);
        speedSlider.setShowTickLabels(true);
        speedSlider.setShowTickMarks(true);
        speedSlider.setMajorTickUnit(1);
        speedSlider.setMinorTickCount(0);
        speedSlider.setSnapToTicks(true);

        HBox buttonBar = new HBox(15);
        buttonBar.setAlignment(Pos.CENTER);

        Button saveCloseBtn = new Button("ZAPISZ I ZAMKNIJ");
        saveCloseBtn.getStyleClass().add("pixel-btn");
        saveCloseBtn.setOnAction(e -> toggleSettingsModal(false));

        buttonBar.getChildren().add(saveCloseBtn);

        settingsModal.getChildren().addAll(
                modalTitle,
                particlesCheck,
                soundsCheck,
                speedLabel,
                speedSlider,
                buttonBar
        );

        getChildren().add(settingsModal);
    }

    private void toggleSettingsModal(boolean show) {
        settingsModal.setVisible(show);
        if (show) {
            settingsModal.toFront();
        }
    }

    private void startAnimation() {
        backgroundAnimation = new AnimationTimer() {
            @Override
            public void handle(long now) {
                renderBackground();
            }
        };
        backgroundAnimation.start();
    }

    public void stopAnimation() {
        if (backgroundAnimation != null) {
            backgroundAnimation.stop();
        }
    }

    private void renderBackground() {
        GraphicsContext gc = backgroundCanvas.getGraphicsContext2D();
        double w = backgroundCanvas.getWidth();
        double h = backgroundCanvas.getHeight();

        // Ciemne tło
        gc.setFill(Color.web("#0b1017"));
        gc.fillRect(0, 0, w, h);

        // Siatka retro (delikatne linie chłodni)
        gc.setStroke(Color.web("#00f0ff", 0.04));
        gc.setLineWidth(1.0);
        double gridSize = 40.0;
        for (double x = 0; x < w; x += gridSize) {
            gc.strokeLine(x, 0, x, h);
        }
        for (double y = 0; y < h; y += gridSize) {
            gc.strokeLine(0, y, w, y);
        }

        // Rysowanie i ruch cząsteczek mrozu
        for (CryoParticle p : particles) {
            gc.setFill(Color.web("#7fe8ff", p.opacity));
            gc.fillRect(p.x, p.y, p.size, p.size);

            p.y += p.speed;
            p.x += Math.sin(p.y * 0.05) * 0.4;

            if (p.y > h) {
                p.y = -5;
                p.x = random.nextDouble() * w;
            }
        }
    }

    /**
     * Wewnętrzna klasa reprezentująca pojedynczą cząsteczkę mrozu/śniegu.
     */
    private static class CryoParticle {
        double x, y;
        double speed;
        double size;
        double opacity;

        CryoParticle(double x, double y, double speed, double size, double opacity) {
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.size = size;
            this.opacity = opacity;
        }
    }
}

package pl.chlodnia.view;

import javafx.animation.Animation;
import javafx.animation.RotateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import pl.chlodnia.Main;
import pl.chlodnia.simulation.EndlessMode;
import pl.chlodnia.simulation.GameModeStrategy;
import pl.chlodnia.simulation.SevenDaysScenarioMode;
import pl.chlodnia.view.hud.Ui;

import java.io.InputStream;
import java.util.function.Supplier;

/**
 * Menu główne: powoli obracający się rzut chłodni pierścieniowej w tle, wybór trybu gry i samouczka.
 */
public class MainMenu extends StackPane {

    private final Main app;
    private final CheckBox tutorial = new CheckBox("Pokaż samouczek na starcie");
    private Supplier<GameModeStrategy> selectedMode = SevenDaysScenarioMode::new;
    private VBox sevenCard, endlessCard;
    private RotateTransition spin;

    public MainMenu(Main app) {
        this.app = app;
        setStyle("-fx-background-color: #05070a;");
        buildBackground();
        buildForeground();
    }

    private void buildBackground() {
        InputStream in = getClass().getResourceAsStream("/textures/frostnet_floor.jpg");
        if (in != null) {
            ImageView floor = new ImageView(new Image(in));
            floor.setPreserveRatio(true);
            floor.fitHeightProperty().bind(heightProperty().multiply(1.35));
            floor.setOpacity(0.55);
            spin = new RotateTransition(Duration.seconds(240), floor);
            spin.setByAngle(360);
            spin.setCycleCount(Animation.INDEFINITE);
            spin.setInterpolator(javafx.animation.Interpolator.LINEAR);
            spin.play();
            getChildren().add(floor);
        }
        Region shade = new Region();
        shade.setStyle("-fx-background-color: radial-gradient(center 50% 50%, radius 75%, rgba(5,7,10,0.35), rgba(5,7,10,0.96));");
        getChildren().add(shade);
    }

    private void buildForeground() {
        Label title = new Label("FROSTNET");
        title.setStyle("-fx-font-size: 72px; -fx-font-weight: bold; -fx-text-fill: #e8f6ff; -fx-font-family: 'Segoe UI Black';"
                + " -fx-effect: dropshadow(gaussian, #ff9f43, 24, 0.25, 0, 0);");
        Label subtitle = Ui.label("CHŁODNIA PIERŚCIENIOWA • FALA UPAŁÓW", "fn-muted");
        subtitle.setStyle("-fx-font-size: 15px; -fx-letter-spacing: 4;");
        Label quote = Ui.label("„Rdzeń musi pracować. Towar nie może się zepsuć. Ludzie muszą wierzyć, że to się uda.”", "fn-label");
        quote.setStyle("-fx-font-style: italic; -fx-opacity: 0.8;");

        sevenCard = modeCard(new SevenDaysScenarioMode(), "☀ 7 DNI", SevenDaysScenarioMode::new);
        endlessCard = modeCard(new EndlessMode(), "∞ ENDLESS", () -> new EndlessMode(System.nanoTime()));
        HBox modes = new HBox(18, sevenCard, endlessCard);
        modes.setAlignment(Pos.CENTER);
        markSelected(sevenCard);

        tutorial.setSelected(true);
        tutorial.setStyle("-fx-text-fill: #d6dde3; -fx-font-size: 14px;");

        addEventHandler(javafx.event.ActionEvent.ACTION, e -> pl.chlodnia.view.audio.SoundManager.get().play(pl.chlodnia.view.audio.Sfx.CLICK));
        var start = Ui.button("▶  ROZPOCZNIJ ZMIANĘ", () -> {
            if (spin != null) spin.stop();
            app.startGame(selectedMode.get(), tutorial.isSelected());
        });
        start.getStyleClass().add("fn-btn-active");
        start.setStyle("-fx-font-size: 18px; -fx-padding: 12 40;");
        var exit = Ui.button("Wyjdź", app::quit);
        exit.getStyleClass().add("fn-btn-danger");

        Label hint = Ui.label("Mysz: PPM obrót • kółko zoom • ŚPM przesuw | Spacja pauza • 1–4 prędkość • H mapa ciepła • B Księga • M dźwięk", "fn-muted");

        VBox center = new VBox(14, title, subtitle, quote, spacer(18), modes, tutorial, spacer(6), start, exit, spacer(18), hint);
        center.setAlignment(Pos.CENTER);
        center.setPadding(new Insets(30));
        getChildren().add(center);
    }

    private VBox modeCard(GameModeStrategy mode, String header, Supplier<GameModeStrategy> factory) {
        Label h = Ui.label(header, "fn-title");
        h.setStyle("-fx-font-size: 22px;");
        Label name = Ui.label(mode.getModeName(), "fn-value");
        Label desc = Ui.label(mode.getDescription(), "fn-muted");
        desc.setWrapText(true);
        VBox card = new VBox(8, h, name, desc);
        card.getStyleClass().add("fn-card");
        card.setPadding(new Insets(16));
        card.setPrefSize(280, 140);
        card.setMaxSize(280, 140);
        card.setStyle("-fx-cursor: hand;");
        card.setOnMouseClicked(e -> {
            selectedMode = factory;
            markSelected(card);
        });
        return card;
    }

    private void markSelected(VBox card) {
        for (VBox c : new VBox[]{sevenCard, endlessCard}) {
            if (c != null) c.getStyleClass().remove("fn-card-today");
        }
        card.getStyleClass().add("fn-card-today");
    }

    private static Region spacer(double h) {
        Region r = new Region();
        r.setMinHeight(h);
        return r;
    }
}

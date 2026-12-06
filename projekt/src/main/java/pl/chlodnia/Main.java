package pl.chlodnia;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import pl.chlodnia.view.GameView;
import pl.chlodnia.view.MainMenu;

import java.net.URL;

/**
 * Główna klasa startowa aplikacji JavaFX.
 * Odpowiada za cykl życia okna gry, ładowanie motywu CSS i nawigację
 * między Menu Głównym a symulatorem chłodni.
 */
public class Main extends Application {

    private Stage primaryStage;
    private Scene mainScene;
    private MainMenu mainMenu;
    private GameView gameView;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;

        stage.setTitle("KRIO-SYS // System Zarządzania Chłodnią Magazynową [Indie Sim 2D]");
        stage.setMinWidth(1024);
        stage.setMinHeight(640);
        stage.setWidth(1280);
        stage.setHeight(768);

        this.mainMenu = new MainMenu(this);
        this.mainScene = new Scene(mainMenu, 1280, 768);

        URL cssResource = getClass().getResource("/css/game.css");
        if (cssResource != null) {
            mainScene.getStylesheets().add(cssResource.toExternalForm());
        }

        stage.setScene(mainScene);
        stage.setOnCloseRequest(e -> quit());
        stage.show();
    }

    /**
     * Przełącza widok na Menu Główne, zatrzymując wątki symulacji.
     */
    public void showMainMenu() {
        if (gameView != null) {
            gameView.cleanup();
            gameView = null;
        }
        if (mainMenu == null) {
            mainMenu = new MainMenu(this);
        }
        mainScene.setRoot(mainMenu);
    }

    /**
     * Uruchamia główny ekran gry / symulacji chłodni.
     */
    public void startGame() {
        if (gameView != null) {
            gameView.cleanup();
        }
        this.gameView = new GameView(this);
        mainScene.setRoot(gameView);
    }

    /**
     * Zamyka aplikację i bezpiecznie kończy pracę wątków.
     */
    public void quit() {
        if (gameView != null) {
            gameView.cleanup();
        }
        Platform.exit();
        System.exit(0);
    }

    public static void main(String[] args) {
        launch(args);
    }
}

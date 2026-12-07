package pl.chlodnia.view.minigame;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pl.chlodnia.view.hud.Ui;

/** Okno nad sceną z mini-grą; po sukcesie wywołuje {@code onSuccess}. */
public class MiniGameDialog extends StackPane {

    private final MiniGame game;

    public MiniGameDialog(MiniGame game, Runnable onSuccess, Runnable onClose) {
        this.game = game;
        setStyle("-fx-background-color: rgba(0,0,0,0.5);");
        Label title = Ui.label(game.getTask().getType().getIcon() + " " + game.getTask().getType().getLabel().toUpperCase(), "fn-title");
        Label instr = Ui.label(game.getInstructions(), "fn-label");
        instr.setWrapText(true);
        HBox header = new HBox(10, title, Ui.grow(), Ui.button("✖ Anuluj", () -> {
            game.stop();
            onClose.run();
        }));
        header.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(10, header, instr, game);
        box.setPadding(new Insets(14));
        box.getStyleClass().add("fn-panel");
        box.setMaxSize(VBox.USE_PREF_SIZE, VBox.USE_PREF_SIZE);
        getChildren().add(box);
        game.setOnSuccess(() -> {
            onSuccess.run();
            onClose.run();
        });
        game.start();
    }

    public void cancel() { game.stop(); }
}

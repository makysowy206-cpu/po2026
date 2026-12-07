package pl.chlodnia.view.hud;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.Region;

/** Drobne fabryki kontrolek HUD w jednolitym stylu. */
public final class Ui {
    private Ui() {}

    public static Label label(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        return l;
    }

    public static Button button(String text, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add("fn-btn");
        b.setOnAction(e -> action.run());
        b.setFocusTraversable(false);
        return b;
    }

    public static ProgressBar bar(String styleClass, double width) {
        ProgressBar p = new ProgressBar(0);
        p.getStyleClass().add(styleClass);
        p.setPrefWidth(width);
        p.setMaxWidth(Double.MAX_VALUE);
        return p;
    }

    public static Region separator() {
        Region r = new Region();
        r.getStyleClass().add("fn-sep");
        return r;
    }

    public static Region grow() {
        Region r = new Region();
        javafx.scene.layout.HBox.setHgrow(r, javafx.scene.layout.Priority.ALWAYS);
        return r;
    }

    /** Ustawia klasę stanu (dobry/ostrzeżenie/zły), usuwając poprzednią. */
    public static void setState(Label l, String stateClass) {
        l.getStyleClass().removeAll("fn-good", "fn-warn", "fn-bad", "fn-value");
        l.getStyleClass().add(stateClass);
    }
}

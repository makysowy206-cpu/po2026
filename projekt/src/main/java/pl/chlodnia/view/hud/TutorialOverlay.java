package pl.chlodnia.view.hud;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Krótki samouczek: kilka dymków wyjaśniających interfejs (gra jest w tym czasie zapauzowana). */
public class TutorialOverlay extends StackPane {

    private static final String[][] STEPS = {
            {"Witaj w FROSTNET", "Zarządzasz pierścieniową chłodnią w czasie fali upałów. Twoim celem jest utrzymać towar w normie, "
                    + "a Zaufanie klientów powyżej zera i Kryzys poniżej 100%.", "CENTER"},
            {"Rdzeń FrostNet", "Panel po lewej steruje Rdzeniem w centrum mapy. Wyższa moc to więcej chłodu dla stref, które się nagrzewają, "
                    + "ale też większe zużycie energii. Overdrive daje +50% chłodu, lecz szybko przegrzewa Rdzeń — przy 100% stresu nastąpi awaria.", "CENTER_LEFT"},
            {"Pogoda", "Termometr i prognoza na 5 dni są w lewym górnym rogu. Najcieplej jest około 15:00, a fale upałów nadchodzą od drugiego dnia.", "TOP_LEFT"},
            {"Usterki i technicy", "Gdy coś się psuje, nad budynkiem pojawia się żółty romb, a task trafia na dolny pasek. "
                    + "Kliknij strefę i napraw usterkę ręcznie w mini-grze (więcej Zaufania) albo wyślij technika, który dojdzie na miejsce i zrobi to w tle.", "BOTTOM_CENTER"},
            {"Budowa", "Wolne sektory z palikami można zabudować. Stacja agregatów wzmacnia sąsiednią strefę, warsztat daje technika, "
                    + "a nowa komora magazynowa zwiększa dzienny przychód z kontraktów.", "CENTER_RIGHT"},
            {"Dyrektywy i sterowanie", "Księga Dyrektyw [B] zawiera trwałe decyzje, które zmieniają Zaufanie i Kryzys. Kamera: prawy przycisk myszy obraca, kółko przybliża, "
                    + "WASD przesuwa. Spacja pauzuje grę, klawisze 1–4 zmieniają prędkość, H włącza mapę ciepła. Powodzenia!", "CENTER"}
    };

    private int step = 0;
    private final Label title = Ui.label("", "fn-title");
    private final Label text = Ui.label("", "fn-label");
    private final Label counter = Ui.label("", "fn-muted");
    private final VBox bubble = new VBox(10);
    private final Runnable onFinish;
    private final javafx.scene.control.Button next;

    public TutorialOverlay(Runnable onFinish) {
        this.onFinish = onFinish;
        setStyle("-fx-background-color: rgba(0,0,0,0.35);");
        text.setWrapText(true);
        title.setStyle("-fx-font-size: 18px;");
        next = Ui.button("Dalej ▶", this::advance);
        HBox buttons = new HBox(8, counter, Ui.grow(), Ui.button("Pomiń", onFinish), next);
        buttons.setAlignment(Pos.CENTER_LEFT);
        bubble.getChildren().addAll(title, text, buttons);
        bubble.getStyleClass().add("fn-panel");
        bubble.setMaxWidth(440);
        bubble.setMaxHeight(USE_PREF_SIZE);
        getChildren().add(bubble);
        show();
    }

    private void advance() {
        step++;
        if (step >= STEPS.length) onFinish.run();
        else show();
    }

    private void show() {
        title.setText(STEPS[step][0]);
        text.setText(STEPS[step][1]);
        counter.setText((step + 1) + " / " + STEPS.length);
        next.setText(step == STEPS.length - 1 ? "Zaczynamy ✔" : "Dalej ▶");
        Pos pos = Pos.valueOf(STEPS[step][2]);
        StackPane.setAlignment(bubble, pos);
        StackPane.setMargin(bubble, new Insets(pos == Pos.CENTER ? 0 : 170, 330, 170, 250));
    }
}

package pl.chlodnia.view.hud;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pl.chlodnia.simulation.Directive;
import pl.chlodnia.simulation.SimulationEngine;

/** Księga Dyrektyw — stylizowana na oprawioną w mosiądz księgę praw chłodni. */
public class DirectiveBookDialog extends StackPane {

    private final SimulationEngine engine;
    private final VBox list = new VBox(8);
    private final Label cooldownLbl = Ui.label("", "fn-muted");

    public DirectiveBookDialog(SimulationEngine engine, Runnable onClose) {
        this.engine = engine;
        setStyle("-fx-background-color: rgba(0,0,0,0.55);");
        VBox book = new VBox(10);
        book.setMaxWidth(620);
        book.setMaxHeight(USE_PREF_SIZE);
        book.setPadding(new Insets(18));
        book.setStyle("-fx-background-color: linear-gradient(to bottom, #3b2c1a, #241a0f);"
                + "-fx-border-color: #e8c27a; -fx-border-width: 3; -fx-border-radius: 6; -fx-background-radius: 6;"
                + "-fx-effect: dropshadow(gaussian, black, 30, 0.3, 0, 6);");
        Label title = Ui.label("📜 KSIĘGA DYREKTYW", "fn-big");
        Label sub = Ui.label("Każda dyrektywa obowiązuje do końca gry. Po podpisaniu trzeba odczekać, zanim rada zatwierdzi kolejną.", "fn-muted");
        sub.setWrapText(true);
        HBox header = new HBox(10, title, Ui.grow(), Ui.button("✖", onClose));
        header.setAlignment(Pos.CENTER_LEFT);
        book.getChildren().addAll(header, sub, cooldownLbl, Ui.separator(), list);
        getChildren().add(book);
        rebuild();
    }

    private void rebuild() {
        list.getChildren().clear();
        boolean canSign = engine.getDirectiveBook().canSign();
        cooldownLbl.setText(canSign ? "✒ Rada czeka na Twoją decyzję."
                : String.format("⏳ Kolejna dyrektywa możliwa za %.0f s symulacji.", engine.getDirectiveBook().getCooldownSeconds()));
        for (Directive d : engine.getDirectiveBook().getAvailableDirectives()) {
            Label t = Ui.label(d.getTitle(), "fn-title");
            Label desc = Ui.label(d.getDescription(), "fn-label");
            desc.setWrapText(true);
            Label eff = Ui.label(String.format("Zaufanie %+.0f   •   Kryzys %+.0f", d.getTrustDelta(), d.getCrisisDelta()), "fn-muted");
            Button sign = Ui.button(d.isSigned() ? "✔ PODPISANA" : "✒ Podpisz", () -> {
                engine.signDirective(d.getId());
                rebuild();
            });
            sign.setDisable(d.isSigned() || !canSign);
            VBox card = new VBox(4, new HBox(8, t, Ui.grow(), sign), desc, eff);
            card.getStyleClass().add("fn-card");
            if (d.isSigned()) card.setOpacity(0.6);
            list.getChildren().add(card);
        }
    }

    public void refresh() {
        rebuild();
    }
}

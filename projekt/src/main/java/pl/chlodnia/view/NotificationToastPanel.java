package pl.chlodnia.view;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import pl.chlodnia.model.EventSeverity;
import pl.chlodnia.model.WarehouseEvent;

import java.util.function.Consumer;

/**
 * Pływający panel wyskakujących powiadomień (Toast Notifications) w stylu gry 2D Indie.
 * Wyświetla animowane kafelki alarmów i komunikatów z przyciskiem szybkiego przejścia do obiektu.
 */
public class NotificationToastPanel extends VBox {

    private final Consumer<WarehouseEvent> onNavigateToObject;

    public NotificationToastPanel(Consumer<WarehouseEvent> onNavigateToObject) {
        this.onNavigateToObject = onNavigateToObject;
        setAlignment(Pos.TOP_RIGHT);
        setPadding(new Insets(16));
        setSpacing(10);
        setMaxWidth(380);
        setMouseTransparent(false);
        setPickOnBounds(false); // Pozwala klikać w mapę pod pustą przestrzenią
    }

    public void showNotification(WarehouseEvent event) {
        VBox toast = new VBox(6);
        toast.setMaxWidth(360);
        toast.setPadding(new Insets(10, 12, 10, 12));
        toast.setStyle(getToastStyle(event.getSeverity()));

        // Górny wiersz: Ikona ważności + Tytuł + Czas + Przycisk zamknięcia
        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label iconLbl = new Label(event.getSeverity().getIcon());
        iconLbl.setStyle("-fx-font-size: 16px;");

        Label titleLbl = new Label(event.getTitle());
        titleLbl.setStyle("-fx-text-fill: " + event.getSeverity().getColorHex() + "; -fx-font-weight: bold; -fx-font-size: 12px;");
        HBox.setHgrow(titleLbl, Priority.ALWAYS);

        Label timeLbl = new Label(event.getGameTime());
        timeLbl.setStyle("-fx-text-fill: #718093; -fx-font-size: 10px; -fx-font-family: 'Consolas';");

        Button closeBtn = new Button("✖");
        closeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #a4b0be; -fx-cursor: hand; -fx-font-size: 11px; -fx-padding: 0 4;");

        topRow.getChildren().addAll(iconLbl, titleLbl, timeLbl, closeBtn);

        // Opis problemu
        Label descLbl = new Label(event.getDescription());
        descLbl.setWrapText(true);
        descLbl.setStyle("-fx-text-fill: #e0f2fe; -fx-font-size: 11px;");

        // Dolny wiersz: Przycisk akcji "Przejdź do obiektu"
        HBox actionRow = new HBox(8);
        actionRow.setAlignment(Pos.CENTER_RIGHT);

        Button navBtn = new Button("🔍 PRZEJDŹ DO OBIEKTU");
        navBtn.setStyle("-fx-background-color: #132233; -fx-text-fill: #00f0ff; -fx-font-size: 10px; -fx-font-weight: bold; -fx-border-color: #00f0ff; -fx-border-width: 1px; -fx-cursor: hand; -fx-padding: 3 8;");
        navBtn.setOnAction(e -> {
            if (onNavigateToObject != null) {
                onNavigateToObject.accept(event);
            }
            dismissToast(toast);
        });

        actionRow.getChildren().add(navBtn);
        toast.getChildren().addAll(topRow, descLbl, actionRow);

        closeBtn.setOnAction(e -> dismissToast(toast));

        // Animacja pojawiania się (Fade In)
        toast.setOpacity(0.0);
        getChildren().add(0, toast);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(250), toast);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);
        fadeIn.play();

        // Automatyczne znikanie dla zdarzeń o niższym priorytecie (INFO, WARNING)
        if (event.getSeverity() == EventSeverity.INFO || event.getSeverity() == EventSeverity.WARNING) {
            PauseTransition delay = new PauseTransition(Duration.seconds(6.0));
            delay.setOnFinished(e -> dismissToast(toast));
            delay.play();
        }
    }

    private void dismissToast(VBox toast) {
        FadeTransition fadeOut = new FadeTransition(Duration.millis(250), toast);
        fadeOut.setFromValue(toast.getOpacity());
        fadeOut.setToValue(0.0);
        fadeOut.setOnFinished(e -> getChildren().remove(toast));
        fadeOut.play();
    }

    private String getToastStyle(EventSeverity severity) {
        String borderColor = severity.getColorHex();
        String shadowColor = severity == EventSeverity.EMERGENCY ? "rgba(255,0,85,0.6)" :
                            (severity == EventSeverity.CRITICAL ? "rgba(255,56,96,0.5)" : "rgba(0,240,255,0.3)");

        return String.format(
                "-fx-background-color: rgba(11, 16, 23, 0.94); -fx-border-color: %s; -fx-border-width: 2px; -fx-effect: dropshadow(three-pass-box, %s, 12, 0, 0, 0);",
                borderColor, shadowColor
        );
    }
}

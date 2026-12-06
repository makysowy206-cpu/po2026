package pl.chlodnia.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/**
 * Dolny pasek narzędzi i dziennika zdarzeń (Bottom Toolbar HUD).
 * Zawiera przyciski funkcyjne (termowizja/heatmapa, awaryjne zamykanie śluz)
 * oraz pasek ostatnich powiadomień.
 */
public class GameBottomBar extends HBox {

    private final Label logLabel;
    private final Button heatmapBtn;
    private final Button closeAllDoorsBtn;
    private final Button resetSelectionBtn;

    public GameBottomBar() {
        setAlignment(Pos.CENTER_LEFT);
        setPadding(new Insets(8, 16, 8, 16));
        setSpacing(14);
        setStyle("-fx-background-color: #0b1017; -fx-border-color: #1b2f44; -fx-border-width: 2px 0 0 0;");

        heatmapBtn = new Button("🌡 MAPA CIEPŁA (HEATMAP)");
        heatmapBtn.getStyleClass().add("pixel-btn");

        closeAllDoorsBtn = new Button("🔒 ZAMKNIJ WSZYSTKIE DRZWI");
        closeAllDoorsBtn.getStyleClass().add("pixel-btn-danger");

        resetSelectionBtn = new Button("ODZNACZ OBIEKT");
        resetSelectionBtn.getStyleClass().add("pixel-btn");

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label logPrefix = new Label("[KOMUNIKAT SYSTEMOWY]:");
        logPrefix.setStyle("-fx-text-fill: #00f0ff; -fx-font-weight: bold; -fx-font-size: 11px;");

        logLabel = new Label("System gotowy. Kliknij obiekt na mapie 2D, aby rozpocząć interakcję.");
        logLabel.setStyle("-fx-text-fill: #7fe8ff; -fx-font-size: 11px;");

        HBox logBox = new HBox(6, logPrefix, logLabel);
        logBox.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(heatmapBtn, closeAllDoorsBtn, resetSelectionBtn, spacer, logBox);
    }

    public void setLogMessage(String message) {
        logLabel.setText(message);
    }

    public Button getHeatmapBtn() { return heatmapBtn; }
    public Button getCloseAllDoorsBtn() { return closeAllDoorsBtn; }
    public Button getResetSelectionBtn() { return resetSelectionBtn; }
}

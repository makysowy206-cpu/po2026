package pl.chlodnia.view.hud;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pl.chlodnia.model.WeatherCondition;
import pl.chlodnia.simulation.WeatherDay;
import pl.chlodnia.simulation.WeatherForecast;

import java.util.List;

/** Pasek prognozy na 5 dni. */
public class ForecastStrip extends HBox {

    private int shownDay = -1;

    public ForecastStrip() {
        super(5);
        setAlignment(Pos.CENTER_LEFT);
    }

    public void refresh(WeatherForecast forecast, int currentDay) {
        if (currentDay == shownDay) return;
        shownDay = currentDay;
        getChildren().clear();
        List<WeatherDay> days = forecast.getUpcomingDays(currentDay, 5);
        for (WeatherDay d : days) {
            VBox card = new VBox(1);
            card.setAlignment(Pos.CENTER);
            card.setPrefWidth(62);
            card.getStyleClass().add("fn-card");
            if (d.getDay() == currentDay) card.getStyleClass().add("fn-card-today");
            Label day = Ui.label(d.getDay() == currentDay ? "DZIŚ" : "Dz. " + d.getDay(), "fn-muted");
            Label icon = new Label(d.getCondition().getIcon());
            icon.setStyle("-fx-font-size: 18px;");
            Label temps = Ui.label(String.format("%.0f° / %.0f°", d.getPeakAmbientTemp(), d.getNightAmbientTemp()), "fn-value");
            temps.setStyle("-fx-font-size: 10px; -fx-text-fill: " + colorFor(d.getCondition()) + ";");
            card.getChildren().addAll(day, icon, temps);
            javafx.scene.control.Tooltip.install(card, new javafx.scene.control.Tooltip(d.getCondition().getLabel()));
            getChildren().add(card);
        }
    }

    private static String colorFor(WeatherCondition c) {
        switch (c) {
            case EXTREME_HEAT_WAVE: return "#ff5e57";
            case HEAT_WAVE: return "#ffb347";
            case GRID_BROWNOUT: return "#c8d6e5";
            case NIGHT_CHILL: return "#7fe9ff";
            default: return "#f3e6c8";
        }
    }
}

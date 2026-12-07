package pl.chlodnia.view.hud;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pl.chlodnia.simulation.SimulationEngine;
import pl.chlodnia.simulation.TrustAndCrisisModel;

/** Górny pasek: termometr i prognoza, zegar z prędkością gry, zasoby oraz Zaufanie i Kryzys. */
public class TopHud extends HBox {

    private static final double[] SPEEDS = {0, 1, 2, 5, 10};

    private final SimulationEngine engine;
    private final ThermometerWidget thermometer = new ThermometerWidget();
    private final Label ambientLbl = Ui.label("", "fn-big");
    private final Label weatherLbl = Ui.label("", "fn-muted");
    private final ForecastStrip forecast = new ForecastStrip();
    private final Label dayLbl = Ui.label("", "fn-big");
    private final Label timeLbl = Ui.label("", "fn-title");
    private final Label modeLbl = Ui.label("", "fn-muted");
    private final Button[] speedBtns = new Button[SPEEDS.length];
    private final Label budgetLbl = Ui.label("", "fn-value");
    private final Label revenueLbl = Ui.label("", "fn-value");
    private final Label energyLbl = Ui.label("", "fn-value");
    private final Label crewLbl = Ui.label("", "fn-value");
    private final ProgressBar trustBar = Ui.bar("fn-bar-trust", 170);
    private final ProgressBar crisisBar = Ui.bar("fn-bar-crisis", 170);
    private final Label trustLbl = Ui.label("", "fn-value");
    private final Label crisisLbl = Ui.label("", "fn-value");

    public TopHud(SimulationEngine engine) {
        super(10);
        this.engine = engine;
        setPadding(new Insets(8));
        setAlignment(Pos.TOP_LEFT);
        setPickOnBounds(false);

        // Lewo: termometr + prognoza
        VBox weatherText = new VBox(2, Ui.label("TEMPERATURA OTOCZENIA", "fn-muted"), ambientLbl, weatherLbl, forecast);
        HBox weather = new HBox(8, thermometer, weatherText);
        weather.getStyleClass().add("fn-panel");

        // Środek: zegar i prędkość
        HBox speeds = new HBox(4);
        String[] names = {"⏸", "1×", "2×", "5×", "10×"};
        for (int i = 0; i < SPEEDS.length; i++) {
            double s = SPEEDS[i];
            speedBtns[i] = Ui.button(names[i], () -> engine.setSpeedMultiplier(s));
            speeds.getChildren().add(speedBtns[i]);
        }
        VBox clock = new VBox(3, modeLbl, dayLbl, timeLbl, speeds);
        clock.setAlignment(Pos.CENTER);
        clock.getStyleClass().add("fn-panel");
        clock.setMinWidth(220);

        // Prawo: zasoby i stabilność
        GridPane res = new GridPane();
        res.setHgap(8);
        res.setVgap(3);
        res.addRow(0, Ui.label("💰 Budżet", "fn-label"), budgetLbl);
        res.addRow(1, Ui.label("📈 Bilans doby", "fn-label"), revenueLbl);
        res.addRow(2, Ui.label("🏭 Komory", "fn-label"), energyLbl);
        res.addRow(3, Ui.label("👷 Technicy", "fn-label"), crewLbl);
        VBox stability = new VBox(3,
                new HBox(6, Ui.label("ZAUFANIE", "fn-title"), Ui.grow(), trustLbl), trustBar,
                new HBox(6, Ui.label("KRYZYS", "fn-title"), Ui.grow(), crisisLbl), crisisBar);
        stability.setMinWidth(190);
        HBox right = new HBox(14, res, stability);
        right.getStyleClass().add("fn-panel");

        getChildren().addAll(weather, Ui.grow(), clock, Ui.grow(), right);
    }

    public void refresh() {
        double amb = engine.getWeatherForecast().getCurrentAmbientTemp();
        thermometer.setTemperature(amb);
        ambientLbl.setText(String.format("%.1f°C", amb));
        var day = engine.getWeatherForecast().getDay(engine.getCurrentDay());
        weatherLbl.setText(day.getCondition().getIcon() + " " + day.getCondition().getLabel());
        forecast.refresh(engine.getWeatherForecast(), engine.getCurrentDay());

        modeLbl.setText(engine.getGameMode().getModeName().toUpperCase());
        dayLbl.setText("DZIEŃ " + engine.getCurrentDay());
        timeLbl.setText(engine.getCurrentTimeString().substring(0, 5));
        for (int i = 0; i < SPEEDS.length; i++) {
            speedBtns[i].getStyleClass().remove("fn-btn-active");
            if (engine.getSpeedMultiplier() == SPEEDS[i]) speedBtns[i].getStyleClass().add("fn-btn-active");
        }

        budgetLbl.setText(String.format("%,.0f PLN", engine.getBudget()));
        Ui.setState(budgetLbl, engine.getBudget() < 5000 ? "fn-bad" : "fn-value");
        revenueLbl.setText(engine.getCurrentDay() <= 1 && engine.getLastDailyRevenue() == 0
                ? String.format("dziś koszty −%,.0f", engine.getCostsToday())
                : String.format("+%,.0f / −%,.0f", engine.getLastDailyRevenue(), engine.getLastDailyCosts()));
        int have = engine.getMap().getZones().size(), need = engine.getRequiredStorageZones();
        energyLbl.setText(have + " / " + need + " oczekiwanych" + (have < need ? " ⚠" : ""));
        Ui.setState(energyLbl, have < need ? "fn-bad" : "fn-value");
        crewLbl.setText(engine.getCrewManager().getAvailableTechnicians() + " / " + engine.getCrewManager().getTotalTechnicians() + " wolnych");

        TrustAndCrisisModel s = engine.getStabilityModel();
        trustBar.setProgress(s.getTrustLevel() / 100.0);
        crisisBar.setProgress(s.getCrisisLevel() / 100.0);
        trustLbl.setText(String.format("%.0f%%", s.getTrustLevel()));
        crisisLbl.setText(String.format("%.0f%%", s.getCrisisLevel()));
        Ui.setState(trustLbl, s.isTrustCritical() ? "fn-bad" : "fn-value");
        Ui.setState(crisisLbl, s.isCrisisCritical() ? "fn-bad" : "fn-value");
    }
}

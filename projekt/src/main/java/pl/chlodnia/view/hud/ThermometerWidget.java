package pl.chlodnia.view.hud;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

/** Duży termometr temperatury otoczenia (0–45°C). */
public class ThermometerWidget extends Canvas {

    private static final double MIN = 0, MAX = 45;

    public ThermometerWidget() {
        super(54, 128);
        setTemperature(20);
    }

    public void setTemperature(double t) {
        GraphicsContext g = getGraphicsContext2D();
        double w = getWidth(), h = getHeight();
        g.clearRect(0, 0, w, h);
        double tubeX = 12, tubeW = 12, top = 8, bulbR = 11, bottom = h - bulbR * 2 - 2;
        Color fill = t < 25 ? Color.web("#7fe9ff") : t < 33 ? Color.web("#ffb347") : Color.web("#ff4a3a");

        g.setFill(Color.web("#0d1014"));
        g.fillRoundRect(tubeX, top, tubeW, bottom - top + 6, tubeW, tubeW);
        g.fillOval(tubeX + tubeW / 2 - bulbR, bottom, bulbR * 2, bulbR * 2);

        double ratio = Math.max(0, Math.min(1, (t - MIN) / (MAX - MIN)));
        double level = bottom - (bottom - top - 4) * ratio;
        g.setFill(fill);
        g.fillRoundRect(tubeX + 3, level, tubeW - 6, bottom - level + 8, 6, 6);
        g.fillOval(tubeX + tubeW / 2 - bulbR + 3, bottom + 3, bulbR * 2 - 6, bulbR * 2 - 6);

        g.setStroke(Color.web("#b57c2e"));
        g.setLineWidth(1.5);
        g.strokeRoundRect(tubeX, top, tubeW, bottom - top + 6, tubeW, tubeW);
        g.strokeOval(tubeX + tubeW / 2 - bulbR, bottom, bulbR * 2, bulbR * 2);

        g.setFont(Font.font("Segoe UI", 9));
        g.setFill(Color.web("#8f9ba6"));
        for (int v = 0; v <= 40; v += 10) {
            double y = bottom - (bottom - top - 4) * (v - MIN) / (MAX - MIN);
            g.fillRect(tubeX + tubeW + 2, y, 5, 1);
            g.fillText(v + "°", tubeX + tubeW + 9, y + 3);
        }
    }
}

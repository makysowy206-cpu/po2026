package pl.chlodnia.view.world;

import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;

import java.util.HashMap;
import java.util.Map;

/** Fabryka i pamięć podręczna materiałów sceny. */
public final class Materials {

    private static final Map<String, PhongMaterial> CACHE = new HashMap<>();

    private Materials() {}

    /** Współdzielony materiał matowy (nie modyfikować!). */
    public static PhongMaterial solid(String hex) {
        return CACHE.computeIfAbsent("s" + hex, k -> {
            PhongMaterial m = new PhongMaterial(Color.web(hex));
            m.setSpecularColor(Color.web(hex).brighter().deriveColor(0, 0.3, 1, 0.4));
            m.setSpecularPower(24);
            return m;
        });
    }

    /** Współdzielony materiał metaliczny z wyraźnym połyskiem. */
    public static PhongMaterial metal(String hex) {
        return CACHE.computeIfAbsent("m" + hex, k -> {
            PhongMaterial m = new PhongMaterial(Color.web(hex));
            m.setSpecularColor(Color.web("#fff3d6"));
            m.setSpecularPower(48);
            return m;
        });
    }

    /** Nowy (niewspółdzielony) materiał do animowania koloru. */
    public static PhongMaterial dynamic(Color color) {
        PhongMaterial m = new PhongMaterial(color);
        m.setSpecularColor(Color.gray(0.3));
        return m;
    }

    /** Nowy materiał świecący (samoświecenie przez mapę 1×1). */
    public static PhongMaterial glow(Color color) {
        PhongMaterial m = new PhongMaterial(color);
        setGlow(m, color);
        return m;
    }

    public static void setGlow(PhongMaterial m, Color color) {
        WritableImage img = new WritableImage(1, 1);
        img.getPixelWriter().setColor(0, 0, color);
        m.setDiffuseColor(color);
        m.setSelfIlluminationMap(img);
    }

    /** Interpolacja kolorów (t w 0..1). */
    public static Color lerp(Color a, Color b, double t) {
        return a.interpolate(b, Math.max(0, Math.min(1, t)));
    }
}

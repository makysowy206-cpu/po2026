package pl.chlodnia.view.world;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Sphere;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Prosty system cząsteczek z pulą obiektów: para z kominów, mgła z Rdzenia, żar nad przegrzanymi strefami.
 */
public class ParticleSystem extends Group {

    private static final int POOL_SIZE = 160;

    private static class Particle {
        final Sphere sphere;
        final PhongMaterial material;
        double vx, vy, vz, life, maxLife, baseScale;
        Color color;
        boolean alive;

        Particle() {
            material = new PhongMaterial(Color.TRANSPARENT);
            sphere = new Sphere(1, 6);
            sphere.setMaterial(material);
            sphere.setVisible(false);
            sphere.setMouseTransparent(true);
        }
    }

    private final List<Particle> pool = new ArrayList<>();
    private final Random random = new Random(7);

    public ParticleSystem() {
        setMouseTransparent(true);
        for (int i = 0; i < POOL_SIZE; i++) {
            Particle p = new Particle();
            pool.add(p);
            getChildren().add(p.sphere);
        }
    }

    /** Emituje cząsteczkę unoszącą się w górę. */
    public void emit(double x, double y, double z, Color color, double size, double riseSpeed, double life) {
        for (Particle p : pool) {
            if (!p.alive) {
                p.alive = true;
                p.life = 0;
                p.maxLife = life * (0.7 + random.nextDouble() * 0.6);
                p.vx = (random.nextDouble() - 0.5) * 8;
                p.vz = (random.nextDouble() - 0.5) * 8;
                p.vy = -riseSpeed * (0.7 + random.nextDouble() * 0.6);
                p.baseScale = size * (0.7 + random.nextDouble() * 0.6);
                p.color = color;
                p.sphere.setTranslateX(x);
                p.sphere.setTranslateY(y);
                p.sphere.setTranslateZ(z);
                p.sphere.setVisible(true);
                return;
            }
        }
    }

    public void update(double dt) {
        for (Particle p : pool) {
            if (!p.alive) continue;
            p.life += dt;
            if (p.life >= p.maxLife) {
                p.alive = false;
                p.sphere.setVisible(false);
                continue;
            }
            double t = p.life / p.maxLife;
            p.sphere.setTranslateX(p.sphere.getTranslateX() + p.vx * dt);
            p.sphere.setTranslateY(p.sphere.getTranslateY() + p.vy * dt);
            p.sphere.setTranslateZ(p.sphere.getTranslateZ() + p.vz * dt);
            double s = p.baseScale * (0.6 + t * 1.6);
            p.sphere.setScaleX(s);
            p.sphere.setScaleY(s);
            p.sphere.setScaleZ(s);
            p.material.setDiffuseColor(p.color.deriveColor(0, 1, 1, (1 - t) * p.color.getOpacity()));
        }
    }
}

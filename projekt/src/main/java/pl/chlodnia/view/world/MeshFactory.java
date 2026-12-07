package pl.chlodnia.view.world;

import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;

/**
 * Siatki proceduralne: wycinek pierścienia (sektor) — podłoga sektorów, drogi i mury.
 */
public final class MeshFactory {

    private MeshFactory() {}

    /**
     * Wycinek pierścienia o grubości {@code height} (od y = 0 w górę, czyli do y = -height).
     */
    public static MeshView annulusSector(double rIn, double rOut, double a0Deg, double a1Deg, double height, int segments) {
        TriangleMesh mesh = new TriangleMesh();
        mesh.getTexCoords().addAll(0, 0);
        int n = Math.max(1, segments);
        // Dla każdego kroku 4 punkty: wewn. dół, wewn. góra, zewn. dół, zewn. góra
        for (int i = 0; i <= n; i++) {
            double a = Math.toRadians(a0Deg + (a1Deg - a0Deg) * i / n);
            float cx = (float) Math.cos(a), sz = (float) Math.sin(a);
            mesh.getPoints().addAll(
                    (float) rIn * cx, 0f, (float) rIn * sz,
                    (float) rIn * cx, (float) -height, (float) rIn * sz,
                    (float) rOut * cx, 0f, (float) rOut * sz,
                    (float) rOut * cx, (float) -height, (float) rOut * sz);
        }
        for (int i = 0; i < n; i++) {
            int b = i * 4, c = (i + 1) * 4;
            quad(mesh, b + 1, c + 1, c + 3, b + 3); // góra
            quad(mesh, b + 2, b + 3, c + 3, c + 2); // ściana zewnętrzna
            quad(mesh, b, c, c + 1, b + 1);         // ściana wewnętrzna
        }
        int last = n * 4;
        quad(mesh, 0, 1, 3, 2);                       // zaślepka początku
        quad(mesh, last, last + 2, last + 3, last + 1); // zaślepka końca
        MeshView view = new MeshView(mesh);
        view.setCullFace(CullFace.NONE);
        return view;
    }

    /** Pełny pierścień (np. droga albo mur). */
    public static MeshView ring(double rIn, double rOut, double height, int segments) {
        return annulusSector(rIn, rOut, 0, 360, height, segments);
    }

    private static void quad(TriangleMesh m, int a, int b, int c, int d) {
        m.getFaces().addAll(a, 0, b, 0, c, 0);
        m.getFaces().addAll(a, 0, c, 0, d, 0);
    }
}

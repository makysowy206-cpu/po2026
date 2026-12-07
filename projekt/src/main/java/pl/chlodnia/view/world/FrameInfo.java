package pl.chlodnia.view.world;

/** Dane jednej klatki przekazywane do widoków 3D. */
public final class FrameInfo {
    public final double time;        // czas animacji [s]
    public final double dt;          // krok klatki [s]
    public final boolean heatmap;    // tryb mapy ciepła
    public final double daylight;    // 0 (noc) … 1 (południe)
    public final ParticleSystem particles;

    public FrameInfo(double time, double dt, boolean heatmap, double daylight, ParticleSystem particles) {
        this.time = time;
        this.dt = dt;
        this.heatmap = heatmap;
        this.daylight = daylight;
        this.particles = particles;
    }
}

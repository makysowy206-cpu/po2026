package pl.chlodnia.view.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.util.EnumMap;
import java.util.Map;

/**
 * Dźwięk gry (Singleton): trzy zapętlone podkłady (wiatr, maszynownia, muzyka) i efekty.
 * Dźwięki są syntezowane przy starcie w osobnym wątku; brak karty dźwiękowej = cisza bez błędów.
 */
public final class SoundManager {

    private static final SoundManager INSTANCE = new SoundManager();
    private static final AudioFormat FORMAT = new AudioFormat(Synth.RATE, 16, 1, true, false);
    private static final double LOOP_SECONDS = 24.0, MUSIC_SECONDS = 32.0;

    private final Map<Sfx, Clip> effects = new EnumMap<>(Sfx.class);
    private Clip wind, hum, music;
    private volatile boolean ready, muted, available = true;
    private double machineIntensity = 0.4;

    private SoundManager() {
        Thread loader = new Thread(this::load, "frostnet-audio");
        loader.setDaemon(true);
        loader.start();
    }

    public static SoundManager get() { return INSTANCE; }

    private void load() {
        try {
            wind = clip(Synth.wind(LOOP_SECONDS, 11));
            hum = clip(Synth.hum(LOOP_SECONDS));
            music = clip(Synth.music(MUSIC_SECONDS));
            for (Sfx s : Sfx.values()) effects.put(s, clip(s.generator.get()));
            setGain(wind, 0.8);
            setGain(music, 1.0);
            applyMachineGain();
            ready = true;
            if (!muted) startLoops();
        } catch (Exception | LinkageError e) {
            available = false;
            System.err.println("FROSTNET: dźwięk niedostępny (" + e.getMessage() + ")");
        }
    }

    private static Clip clip(float[] samples) throws Exception {
        byte[] pcm = Synth.toPcm(samples);
        Clip c = AudioSystem.getClip();
        c.open(FORMAT, pcm, 0, pcm.length);
        return c;
    }

    private static void setGain(Clip c, double linear) {
        if (c == null || !c.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl g = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
        double db = 20 * Math.log10(Math.max(0.0001, linear));
        g.setValue((float) Math.max(g.getMinimum(), Math.min(g.getMaximum(), db)));
    }

    private void startLoops() {
        for (Clip c : new Clip[]{wind, hum, music}) {
            if (c != null) c.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    private void stopLoops() {
        for (Clip c : new Clip[]{wind, hum, music}) {
            if (c != null) c.stop();
        }
    }

    /** Odtwarza efekt (ponowne wywołanie przerywa poprzednie odtworzenie tego samego efektu). */
    public void play(Sfx sfx) {
        if (!ready || muted) return;
        Clip c = effects.get(sfx);
        if (c == null) return;
        setGain(c, sfx.volume);
        c.stop();
        c.setFramePosition(0);
        c.start();
    }

    /** Głośność maszynowni zależna od mocy Rdzenia (0…1). */
    public void setMachineIntensity(double intensity) {
        double v = Math.max(0, Math.min(1, intensity));
        if (Math.abs(v - machineIntensity) < 0.02) return;
        machineIntensity = v;
        applyMachineGain();
    }

    private void applyMachineGain() { setGain(hum, 0.15 + 0.85 * machineIntensity); }

    public boolean toggleMute() {
        muted = !muted;
        if (ready) {
            if (muted) stopLoops();
            else startLoops();
        }
        return muted;
    }

    public boolean isMuted() { return muted; }
    public boolean isAvailable() { return available; }
}

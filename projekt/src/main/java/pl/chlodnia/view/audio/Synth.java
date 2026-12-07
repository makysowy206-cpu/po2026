package pl.chlodnia.view.audio;

import java.util.Random;

/**
 * Proceduralna synteza dźwięku (mono, 16 bit). Wszystkie dźwięki gry powstają tutaj z prostych
 * oscylatorów, szumu i obwiedni — bez zewnętrznych plików audio.
 */
final class Synth {

    static final int RATE = 22050;
    private static final double TAU = Math.PI * 2;

    private Synth() {}

    static float[] buffer(double seconds) { return new float[(int) (seconds * RATE)]; }

    /** Dodaje próbkę z zawinięciem (dla płynnie zapętlonych podkładów). */
    private static void addWrapped(float[] b, int i, double v) { b[((i % b.length) + b.length) % b.length] += (float) v; }

    // ------------------------------------------------------------------ podkłady (pętle)

    /** Wiatr: szum brązowy z podmuchami, bezszwowo zapętlony. */
    static float[] wind(double seconds, long seed) {
        int n = (int) (seconds * RATE), fade = RATE;
        float[] raw = new float[n + fade];
        Random r = new Random(seed);
        double brown = 0, lp = 0;
        for (int i = 0; i < raw.length; i++) {
            brown = brown * 0.997 + (r.nextDouble() * 2 - 1) * 0.06;
            lp += (brown - lp) * 0.08;
            raw[i] = (float) lp;
        }
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            double v = raw[i];
            if (i < fade) {
                double w = (double) i / fade;
                v = raw[i] * w + raw[n + i] * (1 - w);
            }
            double t = (double) i / RATE;
            double gust = 0.55 + 0.25 * Math.sin(TAU * t * 2 / seconds) + 0.2 * Math.sin(TAU * t * 5 / seconds + 1.3);
            out[i] = (float) (v * gust);
        }
        return normalize(out, 0.12);
    }

    /** Buczenie maszynowni Rdzenia: 55 Hz z harmonicznymi i wolnym pulsowaniem sprężarek. */
    static float[] hum(double seconds) {
        float[] b = buffer(seconds);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / RATE;
            double pulse = 0.75 + 0.25 * Math.sin(TAU * t * 12 / seconds);
            double v = 0.22 * Math.sin(TAU * 55 * t) + 0.12 * Math.sin(TAU * 110 * t + 0.4)
                    + 0.06 * Math.sin(TAU * 165 * t + 1.1) + 0.03 * Math.sin(TAU * 220 * t);
            b[i] = (float) (v * pulse);
        }
        // metaliczne trzaski konstrukcji w stałych miejscach pętli
        double[] at = {3.1, 11.7, 19.4};
        for (double s : at) creak(b, (int) (s * RATE));
        return b;
    }

    private static void creak(float[] b, int start) {
        int len = (int) (0.45 * RATE);
        double phase = 0;
        for (int i = 0; i < len; i++) {
            double t = (double) i / RATE;
            double f = 310 - 140 * t / 0.45;
            phase += TAU * f / RATE;
            double env = Math.sin(Math.PI * i / len) * 0.07;
            addWrapped(b, start + i, env * (Math.sin(phase) + 0.4 * Math.sin(phase * 2.03)) * (1 + 0.5 * Math.sin(TAU * 23 * t)));
        }
    }

    /** Muzyka tła: wolne akordy (a-moll · F · C · G) jako miękki pad + rzadkie dzwonki. */
    static float[] music(double seconds) {
        float[] b = buffer(seconds);
        double[][] chords = {
                {110.00, 130.81, 164.81, 220.00},   // Am
                {87.31, 110.00, 130.81, 174.61},    // F
                {130.81, 164.81, 196.00, 261.63},   // C
                {98.00, 123.47, 146.83, 196.00}};   // G
        double chordLen = seconds / chords.length;
        for (int c = 0; c < chords.length; c++) {
            int start = (int) (c * chordLen * RATE);
            int len = (int) ((chordLen + 2.5) * RATE);
            for (double f : chords[c]) {
                for (double detune : new double[]{-0.35, 0.35}) {
                    double ph = 0;
                    for (int i = 0; i < len; i++) {
                        double t = (double) i / RATE;
                        double env = Math.min(1, t / 2.5) * Math.min(1, (len - i) / (2.5 * RATE));
                        ph += TAU * (f + detune) / RATE;
                        double v = Math.sin(ph) + 0.25 * Math.sin(ph * 2) + 0.08 * Math.sin(ph * 3);
                        addWrapped(b, start + i, v * env * 0.05);
                    }
                }
            }
        }
        double[] bells = {440.0, 523.25, 659.25, 587.33, 523.25, 440.0, 392.0, 329.63};
        Random r = new Random(7);
        for (int k = 0; k < bells.length; k++) {
            double at = k * seconds / bells.length + 0.8 + r.nextDouble() * 0.6;
            bell(b, (int) (at * RATE), bells[k], 2.8, 0.08, true);
        }
        return b;
    }

    // ------------------------------------------------------------------ efekty

    static void bell(float[] b, int start, double f, double decay, double amp, boolean wrap) {
        int len = (int) (decay * RATE);
        double[] partials = {1.0, 2.76, 5.40};
        double[] gains = {1.0, 0.35, 0.12};
        for (int i = 0; i < len; i++) {
            double t = (double) i / RATE;
            double env = Math.exp(-t * 4.0 / decay) * Math.min(1, t * 400);
            double v = 0;
            for (int p = 0; p < partials.length; p++) v += gains[p] * Math.sin(TAU * f * partials[p] * t) * Math.exp(-t * p * 2);
            if (wrap) addWrapped(b, start + i, v * env * amp);
            else if (start + i < b.length) b[start + i] += (float) (v * env * amp);
        }
    }

    static float[] click() {
        float[] b = buffer(0.06);
        Random r = new Random(1);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / RATE;
            b[i] = (float) ((Math.sin(TAU * 1900 * t) * 0.5 + (r.nextDouble() - 0.5) * 0.4) * Math.exp(-t * 90) * 0.5);
        }
        return b;
    }

    static float[] chime() {
        float[] b = buffer(1.3);
        bell(b, 0, 659.25, 0.9, 0.35, false);
        bell(b, (int) (0.13 * RATE), 880.0, 1.1, 0.35, false);
        return b;
    }

    static float[] ping() {
        float[] b = buffer(0.9);
        bell(b, 0, 987.77, 0.8, 0.22, false);
        for (int i = 0; i < (int) (0.08 * RATE); i++) {
            double t = (double) i / RATE;
            b[i] += (float) (Math.sin(TAU * 140 * t) * Math.exp(-t * 50) * 0.3);
        }
        return b;
    }

    static float[] alarm() {
        float[] b = buffer(1.5);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / RATE;
            int seg = (int) (t / 0.19);
            double f = seg % 2 == 0 ? 660 : 520;
            double local = t - seg * 0.19;
            double env = Math.min(1, local * 200) * Math.min(1, (0.19 - local) * 200) * (1 - t / 1.6);
            double sq = Math.signum(Math.sin(TAU * f * t)) * 0.35 + Math.sin(TAU * f * t) * 0.65;
            b[i] = (float) (sq * env * 0.22);
        }
        return b;
    }

    static float[] build() {
        float[] b = buffer(1.6);
        Random r = new Random(3);
        double[] partials = {220, 563, 897, 1312};
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / RATE;
            double thump = Math.sin(TAU * (70 - 30 * Math.min(1, t * 4)) * t) * Math.exp(-t * 9) * 0.6;
            double clang = 0;
            for (int p = 0; p < partials.length; p++) clang += Math.sin(TAU * partials[p] * t) * Math.exp(-t * (2.5 + p)) / (p + 1);
            double noise = (r.nextDouble() - 0.5) * Math.exp(-t * 25) * 0.5;
            b[i] = (float) ((thump + clang * 0.25 + noise) * 0.6);
        }
        return b;
    }

    static float[] steam() {
        float[] b = buffer(0.9);
        Random r = new Random(5);
        double prev = 0;
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / RATE;
            double w = r.nextDouble() * 2 - 1;
            double hp = w - prev;
            prev = w;
            double env = Math.min(1, t * 30) * Math.exp(-t * 3.5);
            b[i] = (float) (hp * env * 0.18);
        }
        return b;
    }

    static float[] dayBell() {
        float[] b = buffer(3.5);
        bell(b, 0, 220.0, 3.2, 0.45, false);
        bell(b, (int) (0.02 * RATE), 110.0, 3.4, 0.25, false);
        return b;
    }

    static float[] victory() {
        float[] b = buffer(3.0);
        double[] notes = {440.0, 554.37, 659.25, 880.0};
        for (int k = 0; k < notes.length; k++) bell(b, (int) (k * 0.22 * RATE), notes[k], 2.2, 0.3, false);
        return b;
    }

    static float[] defeat() {
        float[] b = buffer(3.5);
        double[] notes = {220.0, 207.65, 174.61, 146.83};
        for (int k = 0; k < notes.length; k++) {
            int start = (int) (k * 0.5 * RATE);
            for (int i = 0; i < (int) (1.6 * RATE) && start + i < b.length; i++) {
                double t = (double) i / RATE;
                double v = Math.sin(TAU * notes[k] * t) + 0.3 * Math.sin(TAU * notes[k] * 2 * t);
                b[start + i] += (float) (v * Math.exp(-t * 1.8) * Math.min(1, t * 20) * 0.22);
            }
        }
        return b;
    }

    static float[] fail() {
        float[] b = buffer(0.3);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / RATE;
            b[i] = (float) (Math.signum(Math.sin(TAU * 110 * t)) * Math.exp(-t * 10) * 0.18);
        }
        return b;
    }

    /** Skaluje sygnał do zadanego poziomu RMS (szum losowy ma nieprzewidywalną amplitudę). */
    static float[] normalize(float[] b, double targetRms) {
        double sum = 0;
        for (float f : b) sum += f * f;
        double rms = Math.sqrt(sum / b.length);
        if (rms > 0) for (int i = 0; i < b.length; i++) b[i] *= (float) (targetRms / rms);
        return b;
    }

    /** Konwersja do 16-bit PCM little-endian z miękkim ograniczeniem szczytów. */
    static byte[] toPcm(float[] b) {
        byte[] out = new byte[b.length * 2];
        for (int i = 0; i < b.length; i++) {
            double v = Math.tanh(b[i] * 1.2);
            short s = (short) (v * 32000);
            out[2 * i] = (byte) s;
            out[2 * i + 1] = (byte) (s >> 8);
        }
        return out;
    }
}

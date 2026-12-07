package pl.chlodnia.view.audio;

import java.util.function.Supplier;

/** Efekty dźwiękowe gry. */
public enum Sfx {
    CLICK(Synth::click, 0.5),
    CHIME(Synth::chime, 0.9),
    PING(Synth::ping, 0.8),
    ALARM(Synth::alarm, 0.7),
    BUILD(Synth::build, 0.9),
    STEAM(Synth::steam, 0.7),
    NEW_DAY(Synth::dayBell, 0.9),
    VICTORY(Synth::victory, 1.0),
    DEFEAT(Synth::defeat, 1.0),
    FAIL(Synth::fail, 0.6);

    final Supplier<float[]> generator;
    final double volume;

    Sfx(Supplier<float[]> generator, double volume) {
        this.generator = generator;
        this.volume = volume;
    }
}

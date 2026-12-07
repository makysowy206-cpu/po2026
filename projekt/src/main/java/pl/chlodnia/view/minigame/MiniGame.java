package pl.chlodnia.view.minigame;

import javafx.animation.AnimationTimer;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import pl.chlodnia.simulation.MaintenanceTask;
import pl.chlodnia.view.hud.Ui;

/**
 * Bazowa mini-gra naprawy (styl "tasków" z gier imprezowych). Podklasa buduje planszę
 * i wywołuje {@link #succeed()}, gdy gracz wykona zadanie. Opcjonalna pętla animacji: {@link #tick(double)}.
 */
public abstract class MiniGame extends Pane {

    public static final double WIDTH = 520, HEIGHT = 280;

    protected final MaintenanceTask task;
    protected final Label status = Ui.label("", "fn-warn");
    private Runnable onSuccess = () -> {};
    private boolean finished;
    private AnimationTimer timer;

    protected MiniGame(MaintenanceTask task) {
        this.task = task;
        setPrefSize(WIDTH, HEIGHT);
        setMinSize(WIDTH, HEIGHT);
        setMaxSize(WIDTH, HEIGHT);
        setStyle("-fx-background-color: #0f1318; -fx-border-color: #3d3326; -fx-border-width: 1;");
        status.setLayoutX(12);
        status.setLayoutY(HEIGHT - 26);
    }

    /** Krótka instrukcja wyświetlana nad planszą. */
    public abstract String getInstructions();

    /** Budowa planszy — wywoływana raz, przed startem. */
    protected abstract void build();

    /** Krok animacji (domyślnie brak). */
    protected void tick(double dt) {}

    public final void start() {
        build();
        getChildren().add(status);
        timer = new AnimationTimer() {
            private long last = -1;
            @Override
            public void handle(long now) {
                double dt = last < 0 ? 0 : (now - last) / 1e9;
                last = now;
                if (!finished) tick(Math.min(dt, 0.05));
            }
        };
        timer.start();
    }

    public final void stop() {
        if (timer != null) timer.stop();
    }

    protected final void succeed() {
        if (finished) return;
        finished = true;
        status.setText("✔ Zrobione!");
        Ui.setState(status, "fn-good");
        javafx.animation.PauseTransition delay = new javafx.animation.PauseTransition(javafx.util.Duration.millis(450));
        delay.setOnFinished(e -> {
            stop();
            onSuccess.run();
        });
        delay.play();
    }

    protected final boolean isFinished() { return finished; }

    /** Sygnał nieudanej próby (dźwięk). */
    protected final void miss() {
        pl.chlodnia.view.audio.SoundManager.get().play(pl.chlodnia.view.audio.Sfx.FAIL);
    }

    public void setOnSuccess(Runnable r) { this.onSuccess = r; }
    public MaintenanceTask getTask() { return task; }
}

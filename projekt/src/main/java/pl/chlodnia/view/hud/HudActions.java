package pl.chlodnia.view.hud;

import pl.chlodnia.simulation.MaintenanceTask;

/** Akcje, które panele HUD zlecają widokowi gry. */
public interface HudActions {
    void openMiniGame(MaintenanceTask task);

    void select(Object target);

    void openDirectiveBook();

    void openHistory();

    void toggleHeatmap();

    void openTutorial();

    /** Włącza/wyłącza dźwięk; zwraca true, gdy wyciszono. */
    boolean toggleSound();
}

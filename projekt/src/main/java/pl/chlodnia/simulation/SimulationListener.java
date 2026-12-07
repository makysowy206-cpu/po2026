package pl.chlodnia.simulation;

import pl.chlodnia.model.StorageZone;
import pl.chlodnia.model.WarehouseEvent;

/**
 * Interfejs nasłuchujący zdarzeń emitowanych przez silnik symulacji chłodni.
 */
public interface SimulationListener {
    void onClockTick(int day, String timeStr);

    void onStateUpdated();

    void onAlarmRaised(StorageZone zone, String title, String message, boolean isCritical);

    void onAlarmResolved(StorageZone zone, String message);

    default void onEventGenerated(WarehouseEvent event) {}

    /** Nowy task serwisowy (ikona na obiekcie, wpis w panelu inspektora). */
    default void onTaskCreated(MaintenanceTask task) {}

    /** Task zakończony ręcznie przez gracza ({@code manual}) lub przez ekipę techniczną. */
    default void onTaskCompleted(MaintenanceTask task, boolean manual) {}

    /** Koniec rozgrywki: zwycięstwo scenariusza lub porażka (Zaufanie 0 / Kryzys 100). */
    default void onGameOver(boolean victory, String message) {}

    /** Początek nowego dnia wraz z przychodem z kontraktów. */
    default void onNewDay(int day, double revenue) {}

    /** Ukończono budowę w sektorze pierścienia. */
    default void onBuildingConstructed(pl.chlodnia.model.Building building) {}
}

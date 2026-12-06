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
}

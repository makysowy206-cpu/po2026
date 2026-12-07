package pl.chlodnia.view.minigame;

import pl.chlodnia.simulation.MaintenanceTask;

/** Dobiera mini-grę do typu taska (Metoda Wytwórcza). */
public final class MiniGameFactory {

    private MiniGameFactory() {}

    public static MiniGame create(MaintenanceTask task) {
        switch (task.getType()) {
            case WINDOW_SEAL: return new WindowSealGame(task);
            case DEFROST_EVAPORATOR: return new DefrostGame(task);
            case PIPE_PRESSURE: return new PipePressureGame(task);
            case SENSOR_CALIBRATION: return new SensorCalibrationGame(task);
            case AIRLOCK_SEAL: return new AirlockSealGame(task);
            case PHARMA_AUDIT: return new PharmaAuditGame(task);
            default: throw new IllegalArgumentException("Brak mini-gry dla " + task.getType());
        }
    }
}

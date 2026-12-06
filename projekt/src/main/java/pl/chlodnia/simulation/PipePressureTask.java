package pl.chlodnia.simulation;

import pl.chlodnia.model.FrostCore;
import pl.chlodnia.model.TaskType;

/** Uszczelnienie rurociągu Rdzenia i uzupełnienie czynnika chłodniczego. */
public class PipePressureTask extends MaintenanceTask {
    /** Poniżej tego poziomu czynnika uznajemy, że jest wyciek do naprawy. */
    public static final double LEAK_THRESHOLD = 60.0;

    private final FrostCore core;

    public PipePressureTask(String id, FrostCore core) {
        super(id, TaskType.PIPE_PRESSURE, core.getZoneId(), core.getId());
        this.core = core;
    }

    @Override
    protected void applyFix() { core.refillRefrigerant(100.0); }

    @Override
    public boolean isProblemPresent() { return core.getRefrigerantPercent() < LEAK_THRESHOLD; }

    @Override
    public String getDescription() {
        return String.format("Wyrównaj ciśnienie w rurociągu i dobij czynnik (obecnie %.0f%%).", core.getRefrigerantPercent());
    }
}

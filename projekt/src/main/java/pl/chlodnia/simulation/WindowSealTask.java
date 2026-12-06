package pl.chlodnia.simulation;

import pl.chlodnia.model.TaskType;
import pl.chlodnia.model.TechnicalWindow;

/** Domknięcie rozszczelnionego okna technicznego. */
public class WindowSealTask extends MaintenanceTask {
    private final TechnicalWindow window;

    public WindowSealTask(String id, TechnicalWindow window) {
        super(id, TaskType.WINDOW_SEAL, window.getZoneId(), window.getId());
        this.window = window;
    }

    @Override
    protected void applyFix() { window.seal(); }

    @Override
    public boolean isProblemPresent() { return !window.isSealed(); }

    @Override
    public String getDescription() {
        return "Przesuń zasuwę i dokręć 4 śruby dociskowe okna '" + window.getName() + "'.";
    }

    public TechnicalWindow getWindow() { return window; }
}

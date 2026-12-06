package pl.chlodnia.simulation;

import pl.chlodnia.model.Door;
import pl.chlodnia.model.TaskType;

/** Domknięcie i uszczelnienie pozostawionej otwartej śluzy. */
public class AirlockSealTask extends MaintenanceTask {
    private final Door door;

    public AirlockSealTask(String id, Door door) {
        super(id, TaskType.AIRLOCK_SEAL, door.getZoneId(), door.getId());
        this.door = door;
    }

    @Override
    protected void applyFix() { door.setOpen(false); }

    @Override
    public boolean isProblemPresent() { return door.isOpen(); }

    @Override
    public String getDescription() {
        return "Domknij śluzę '" + door.getName() + "' i sprawdź uszczelkę.";
    }
}

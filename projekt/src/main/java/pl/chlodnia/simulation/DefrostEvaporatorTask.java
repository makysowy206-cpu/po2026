package pl.chlodnia.simulation;

import pl.chlodnia.model.CoolingUnit;
import pl.chlodnia.model.TaskType;

/** Odszranianie oblodzonego parownika agregatu. */
public class DefrostEvaporatorTask extends MaintenanceTask {
    private final CoolingUnit unit;

    public DefrostEvaporatorTask(String id, CoolingUnit unit) {
        super(id, TaskType.DEFROST_EVAPORATOR, unit.getZoneId(), unit.getId());
        this.unit = unit;
    }

    @Override
    protected void applyFix() { unit.defrost(); }

    @Override
    public boolean isProblemPresent() { return unit.isFrosted(); }

    @Override
    public String getDescription() {
        return String.format("Przełącz zawór gorących par i opróżnij skropliny agregatu '%s' (szron %.0f%%).",
                unit.getName(), unit.getFrostLevel());
    }

    public CoolingUnit getUnit() { return unit; }
}

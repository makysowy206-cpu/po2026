package pl.chlodnia.model;

/** Stacja agregatów — dokłada agregat do najbliższej strefy w pierścieniu. */
public class CoolerStation extends Building {

    public static final double POWER_KW = 14.0;

    private CoolingUnit unit;
    private StorageZone servedZone;

    public CoolerStation(String id, RingSector sector) {
        super(id, BuildingType.COOLER_STATION, sector, ZoneId.CORRIDOR);
    }

    @Override
    public void onConstructed(BuildContext context) {
        servedZone = context.getMap().findNearestZone(getSector());
        if (servedZone == null) {
            return;
        }
        unit = new CoolingUnit(getId() + "_UNIT", "Agregat " + getId(), 0, 0,
                servedZone.getId(), servedZone.getTargetTemp(), POWER_KW);
        servedZone.getCoolingUnits().add(unit);
        context.getMap().getMapObjects().add(unit);
    }

    public CoolingUnit getUnit() { return unit; }
    public StorageZone getServedZone() { return servedZone; }

    @Override
    public String getDetails() {
        return super.getDetails() + (servedZone != null ? "\nZasila strefę: " + servedZone.getName() : "");
    }
}

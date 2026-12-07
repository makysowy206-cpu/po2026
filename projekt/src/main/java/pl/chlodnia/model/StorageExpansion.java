package pl.chlodnia.model;

/** Komora magazynowa budowana przez gracza: strefa z wyposażeniem i towarem kontraktowym. */
public class StorageExpansion extends Building {

    private StorageZone zone;

    public StorageExpansion(String id, BuildingType type, RingSector sector) {
        super(id, type, sector, type.getCreatedZoneId());
        if (type.getCreatedZoneId() == null) {
            throw new IllegalArgumentException("Typ " + type + " nie tworzy strefy magazynowej");
        }
    }

    @Override
    public void onConstructed(BuildContext context) {
        zone = ZoneBlueprints.create(getType().getCreatedZoneId(), getId());
        context.getMap().registerZone(zone, getSector(), this);
    }

    public StorageZone getZone() { return zone; }
}

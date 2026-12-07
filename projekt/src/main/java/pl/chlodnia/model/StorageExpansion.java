package pl.chlodnia.model;

/** Rozbudowa — nowa komora magazynowa z wyposażeniem i towarem. */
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
        ZoneId id = getType().getCreatedZoneId();
        double target = id.getDefaultTargetTemp();
        zone = new StorageZone(id, id.getDisplayName().toUpperCase(), target, target,
                id.getMinSafeTemp(), id.getMaxSafeTemp(), 0, 0, 0, 0, 8,
                target < 0 ? 60.0 : 80.0);

        String p = getId();
        CoolingUnit unit = new CoolingUnit(p + "_COOL", "Agregat " + id.getDisplayName(), 0, 0, id, target, target < 0 ? 20.0 : 16.0);
        TemperatureSensor sensor = new TemperatureSensor(p + "_SENS", "Czujnik " + id.getDisplayName(), 0, 0, id, target);
        Door door = new Door(p + "_DOOR", "Śluza " + id.getDisplayName(), 0, 0, true, id, "Pierścień");
        zone.getCoolingUnits().add(unit);
        zone.getSensors().add(sensor);
        zone.getDoors().add(door);

        if (target < 0) {
            zone.getProducts().add(new Product(p + "_P1", "Pierogi mrożone", ProductCategory.FOOD_FROZEN, "LOT-EXP-F1",
                    900, "kg", "2026-12-01", "2027-06-01", -24.0, -16.0));
            zone.getProducts().add(new Product(p + "_P2", "Lody rzemieślnicze", ProductCategory.FOOD_FROZEN, "LOT-EXP-F2",
                    400, "l", "2026-12-01", "2027-04-01", -24.0, -16.0));
            zone.getProducts().add(new Product(p + "_P3", "Owoce mrożone", ProductCategory.FOOD_FROZEN, "LOT-EXP-F3",
                    700, "kg", "2026-12-01", "2027-10-01", -24.0, -16.0));
        } else {
            zone.getProducts().add(new Product(p + "_P1", "Jogurty naturalne", ProductCategory.FOOD_FRESH, "LOT-EXP-C1",
                    800, "szt", "2026-12-01", "2026-12-20", 1.0, 7.0));
            zone.getProducts().add(new Product(p + "_P2", "Wędliny plastrowane", ProductCategory.FOOD_FRESH, "LOT-EXP-C2",
                    300, "kg", "2026-12-01", "2026-12-18", 1.0, 7.0));
            zone.getProducts().add(new Product(p + "_P3", "Sałaty myte", ProductCategory.FOOD_FRESH, "LOT-EXP-C3",
                    250, "kg", "2026-12-01", "2026-12-10", 1.0, 7.0));
        }
        context.getMap().registerZone(zone, getSector(), this);
    }

    public StorageZone getZone() { return zone; }
}

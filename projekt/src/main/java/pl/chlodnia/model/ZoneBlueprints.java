package pl.chlodnia.model;

/**
 * Projekty komór magazynowych budowanych przez gracza: parametry strefy, agregat, czujnik,
 * śluza i towar kontraktowy zależnie od typu strefy.
 */
public final class ZoneBlueprints {

    private ZoneBlueprints() {}

    /** Tworzy kompletną strefę; identyfikatory urządzeń mają prefiks {@code prefix}. */
    public static StorageZone create(ZoneId id, String prefix) {
        double target = id.getDefaultTargetTemp();
        StorageZone zone = new StorageZone(id, id.getDisplayName().toUpperCase(), target, target,
                id.getMinSafeTemp(), id.getMaxSafeTemp(), 0, 0, 0, 0, 10, humidityFor(id));
        zone.getCoolingUnits().add(new CoolingUnit(prefix + "_COOL", unitNameFor(id), 0, 0, id, target, unitPowerFor(id)));
        zone.getSensors().add(new TemperatureSensor(prefix + "_SENS", "Czujnik " + id.getDisplayName(), 0, 0, id, target));
        zone.getDoors().add(new Door(prefix + "_DOOR", "Śluza " + id.getDisplayName(), 0, 0, true, id, "Pierścień"));
        addProducts(zone, id, prefix);
        return zone;
    }

    private static double humidityFor(ZoneId id) {
        switch (id) {
            case FOOD_COLD: case EXPANSION_COLD: return 85.0;
            case DEEP_FREEZE: return 50.0;
            case PHARMA_COLD: return 45.0;
            case DRY_STORAGE: return 40.0;
            default: return 65.0;
        }
    }

    private static double unitPowerFor(ZoneId id) {
        switch (id) {
            case DEEP_FREEZE: return 24.0;
            case FOOD_COLD: return 20.0;
            case FREEZER: case EXPANSION_FREEZER: return 19.0;
            case EXPANSION_COLD: return 16.0;
            case PHARMA_COLD: return 12.0;
            default: return 10.0;
        }
    }

    private static String unitNameFor(ZoneId id) {
        switch (id) {
            case DEEP_FREEZE: return "KrioAgregat Titan Polar";
            case PHARMA_COLD: return "Agregat Precyzyjny PharmaCool";
            case DRY_STORAGE: return "Klimatyzator Strefowy HVAC";
            case FREEZER: case EXPANSION_FREEZER: return "KrioAgregat Alpha";
            default: return "Agregat EcoChill";
        }
    }

    private static void addProducts(StorageZone z, ZoneId id, String p) {
        switch (id) {
            case FREEZER:
                add(z, p, 1, "Filet z łososia mrożony", ProductCategory.FOOD_FROZEN, 500, "kg", "2027-05-10", -25, -18);
                add(z, p, 2, "Wołowina mrożona", ProductCategory.FOOD_FROZEN, 800, "kg", "2027-06-12", -25, -18);
                add(z, p, 3, "Warzywa na patelnię", ProductCategory.FOOD_FROZEN, 350, "kg", "2027-11-15", -25, -18);
                break;
            case DEEP_FREEZE:
                add(z, p, 1, "Osocze mrożone", ProductCategory.FOOD_FROZEN, 120, "l", "2027-03-01", -35, -26);
                add(z, p, 2, "Szczepy laboratoryjne", ProductCategory.FOOD_FROZEN, 50, "fiol", "2028-11-05", -35, -26);
                add(z, p, 3, "Owoce morza premium", ProductCategory.FOOD_FROZEN, 300, "kg", "2027-08-01", -35, -26);
                break;
            case PHARMA_COLD:
                add(z, p, 1, "Szczepionki", ProductCategory.PHARMA_VACCINE, 2500, "dawek", "2027-02-14", 2, 8);
                add(z, p, 2, "Insulina", ProductCategory.PHARMA_INSULIN, 1400, "amp", "2027-08-12", 2, 8);
                add(z, p, 3, "Przeciwciała monoklonalne", ProductCategory.PHARMA_VACCINE, 600, "fiol", "2027-04-16", 2, 8);
                break;
            case FOOD_COLD:
                add(z, p, 1, "Mleko pasteryzowane", ProductCategory.FOOD_FRESH, 1200, "l", "2026-12-25", 1, 6);
                add(z, p, 2, "Ser gouda w blokach", ProductCategory.FOOD_FRESH, 600, "kg", "2027-01-10", 1, 6);
                add(z, p, 3, "Filet z kurczaka", ProductCategory.FOOD_FRESH, 450, "kg", "2026-12-22", 0, 6);
                break;
            case DRY_STORAGE:
                add(z, p, 1, "Opakowania sterylne", ProductCategory.DRY_GOODS, 5000, "szt", "2029-10-01", 15, 25);
                add(z, p, 2, "Konserwy warzywne", ProductCategory.DRY_GOODS, 1800, "puszek", "2028-09-01", 10, 25);
                add(z, p, 3, "Mąka i kasze", ProductCategory.DRY_GOODS, 2000, "kg", "2027-09-01", 10, 25);
                break;
            case EXPANSION_FREEZER:
                add(z, p, 1, "Pierogi mrożone", ProductCategory.FOOD_FROZEN, 900, "kg", "2027-06-01", -24, -16);
                add(z, p, 2, "Lody rzemieślnicze", ProductCategory.FOOD_FROZEN, 400, "l", "2027-04-01", -24, -16);
                add(z, p, 3, "Owoce mrożone", ProductCategory.FOOD_FROZEN, 700, "kg", "2027-10-01", -24, -16);
                break;
            default:
                add(z, p, 1, "Jogurty naturalne", ProductCategory.FOOD_FRESH, 800, "szt", "2026-12-20", 1, 7);
                add(z, p, 2, "Wędliny plastrowane", ProductCategory.FOOD_FRESH, 300, "kg", "2026-12-18", 1, 7);
                add(z, p, 3, "Sałaty myte", ProductCategory.FOOD_FRESH, 250, "kg", "2026-12-10", 1, 7);
                break;
        }
    }

    private static void add(StorageZone z, String prefix, int n, String name, ProductCategory cat,
                            int qty, String unit, String expiry, double min, double max) {
        z.getProducts().add(new Product(prefix + "_P" + n, name, cat, "LOT-" + prefix + "-" + n,
                qty, unit, "2026-12-01", expiry, min, max));
    }
}

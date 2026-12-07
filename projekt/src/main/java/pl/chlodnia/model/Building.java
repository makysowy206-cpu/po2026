package pl.chlodnia.model;

/**
 * Budynek postawiony przez gracza w sektorze pierścienia.
 * Efekt budowy definiuje każda podklasa w {@link #onConstructed(BuildContext)}.
 */
public abstract class Building extends MapObject {

    private final BuildingType type;
    private final RingSector sector;

    protected Building(String id, BuildingType type, RingSector sector, ZoneId zoneId) {
        super(id, type.getLabel(), 0, 0, 1, 1, zoneId, type.getIcon());
        this.type = type;
        this.sector = sector;
    }

    /** Efekt ukończenia budowy (wywoływany jednokrotnie). */
    public abstract void onConstructed(BuildContext context);

    public BuildingType getType() { return type; }
    public RingSector getSector() { return sector; }

    @Override
    public String getStatusDescription() {
        return "W EKSPLOATACJI ✓";
    }

    @Override
    public String getDetails() {
        return String.format("%s %s\n%s\nLokalizacja: %s", type.getIcon(), getName(), type.getDescription(), sector);
    }
}

package pl.chlodnia.model;

/** Warsztat techników — powiększa załogę o jednego technika. */
public class Workshop extends Building {

    public Workshop(String id, RingSector sector) {
        super(id, BuildingType.WORKSHOP, sector, ZoneId.CORRIDOR);
    }

    @Override
    public void onConstructed(BuildContext context) {
        context.addTechnician();
    }
}

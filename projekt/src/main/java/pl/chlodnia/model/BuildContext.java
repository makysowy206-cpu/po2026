package pl.chlodnia.model;

/**
 * To, czego budynek potrzebuje od gry w chwili ukończenia budowy.
 * Implementowane przez warstwę symulacji, dzięki czemu model nie zależy od silnika.
 */
public interface BuildContext {
    WarehouseMap getMap();

    void addTechnician();
}

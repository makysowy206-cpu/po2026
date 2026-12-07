package pl.chlodnia.simulation;

import pl.chlodnia.model.*;

/**
 * Budowa w sektorach pierścieni: walidacja (wolny sektor, budżet, unikalne strefy),
 * pobranie opłaty i uruchomienie efektu budynku (polimorficzne {@code onConstructed}).
 */
public class ConstructionManager {

    /** Wynik sprawdzenia możliwości budowy (null = można budować). */
    public static final String OK = null;

    private final SimulationEngine engine;
    private int buildingSeq = 0;

    public ConstructionManager(SimulationEngine engine) {
        this.engine = engine;
    }

    /** @return null, gdy można budować, w przeciwnym razie powód odmowy dla gracza */
    public String checkCanBuild(RingSector sector, BuildingType type) {
        if (sector == null || type == null) return "Nie wybrano sektora lub budynku.";
        if (!sector.isEmpty()) return "Sektor jest zajęty.";
        if (engine.getBudget() < type.getCostPln()) {
            return String.format("Brak środków: potrzeba %.0f PLN.", type.getCostPln());
        }
        ZoneId created = type.getCreatedZoneId();
        if (created != null && engine.getMap().getZoneById(created) != null) {
            return "Ta rozbudowa już istnieje.";
        }
        return OK;
    }

    public Building build(RingSector sector, BuildingType type) {
        String reason = checkCanBuild(sector, type);
        if (reason != null) {
            throw new IllegalStateException(reason);
        }
        String id = String.format("BLD_%02d", ++buildingSeq);
        Building building;
        switch (type) {
            case COOLER_STATION: building = new CoolerStation(id, sector); break;
            case WORKSHOP: building = new Workshop(id, sector); break;
            default: building = new StorageExpansion(id, type, sector); break;
        }
        engine.adjustBudget(-type.getCostPln());
        WarehouseMap map = engine.getMap();
        map.placeBuilding(building);
        building.onConstructed(new BuildContext() {
            @Override public WarehouseMap getMap() { return map; }
            @Override public void addTechnician() { engine.getCrewManager().hireTechnician(); }
        });
        return building;
    }
}

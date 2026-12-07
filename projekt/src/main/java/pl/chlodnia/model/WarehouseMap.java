package pl.chlodnia.model;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Główny model mapy 2D magazynu.
 * Zarządza siatką kafelków, pokojami stref, urządzeniami oraz partiami produktów.
 */
public class WarehouseMap {
    public static final int MAP_WIDTH = 36;
    public static final int MAP_HEIGHT = 22;

    private final Tile[][] tiles = new Tile[MAP_WIDTH][MAP_HEIGHT];
    /** Liczba sektorów w pierścieniach I, II i III (siatka budowy). */
    public static final int[] SECTORS_PER_RING = {4, 6, 8};

    // Listy współbieżne: silnik (wątek symulacji) dopisuje strefy/budynki, a widok 3D czyta je co klatkę
    private final List<StorageZone> zones = new CopyOnWriteArrayList<>();
    private final List<MapObject> mapObjects = new CopyOnWriteArrayList<>();
    private final List<RingLayer> rings = new ArrayList<>();
    private final List<RingSector> sectors = new ArrayList<>();
    private final List<Building> buildings = new CopyOnWriteArrayList<>();
    private final FrostCore frostCore = new FrostCore("CORE_01", "Rdzeń FrostNet", 17, 10);

    /** Pełny, klasyczny układ: 5 stref + rampa (używany w testach i jako scenariusz demonstracyjny). */
    public WarehouseMap() {
        this(true);
    }

    private WarehouseMap(boolean fullLayout) {
        initializeGrid();
        if (fullLayout) {
            createZones();
            createWallsAndDoors();
            createEquipmentAndCargo();
        }
        createLoadingDock();
        createRingsAndWindows();
    }

    /**
     * "Goły start": tylko Rdzeń i rampa załadunkowa, wszystkie pozostałe sektory wolne —
     * komory magazynowe gracz buduje sam.
     */
    public static WarehouseMap bareStart() {
        return new WarehouseMap(false);
    }

    /** Rampa załadunkowa — strefa zewnętrznego pierścienia (bez reprezentacji na starej siatce 2D). */
    private void createLoadingDock() {
        StorageZone dock = new StorageZone(ZoneId.LOADING_DOCK, "RAMPA ZAŁADUNKOWA", 10.0, 10.0, 6.0, 14.0,
                0, 0, 0, 0, 10, 75.0);
        dock.getCoolingUnits().add(new CoolingUnit("COOL_06", "Kurtyna chłodnicza Dock-Air", 0, 0, ZoneId.LOADING_DOCK, 10.0, 12.0));
        dock.getSensors().add(new TemperatureSensor("SENS_06", "Czujnik Temp T-106", 0, 0, ZoneId.LOADING_DOCK, 10.0));
        dock.getDoors().add(new Door("DOOR_06", "Brama Rampy", 0, 0, true, ZoneId.LOADING_DOCK, "Plac manewrowy"));
        dock.getProducts().add(new Product("PROD_14", "Jabłka w skrzyniach", ProductCategory.FOOD_FRESH, "LOT-APL-06",
                2000, "kg", "2026-12-01", "2027-02-01", 2.0, 14.0));
        dock.getProducts().add(new Product("PROD_15", "Ziemniaki workowane", ProductCategory.FOOD_FRESH, "LOT-POT-31",
                3000, "kg", "2026-12-01", "2027-03-01", 4.0, 14.0));
        for (CoolingUnit u : dock.getCoolingUnits()) mapObjects.add(u);
        for (TemperatureSensor sn : dock.getSensors()) mapObjects.add(sn);
        for (Door d : dock.getDoors()) mapObjects.add(d);
        zones.add(dock);
    }

    /**
     * Układ pierścieni FROSTNET (izolacja maleje od środka na zewnątrz).
     * Rdzeń i okna techniczne nie trafiają jeszcze do {@code mapObjects} —
     * zostaną narysowane w nowym widoku (Etap 3).
     */
    private void createRingsAndWindows() {
        RingLayer ring1 = new RingLayer(1, "Pierścień I - Krytyczny", 0.92);
        RingLayer ring2 = new RingLayer(2, "Pierścień II - Buforowy", 0.75);
        RingLayer ring3 = new RingLayer(3, "Pierścień III - Zewnętrzny", 0.55);

        rings.add(ring1);
        rings.add(ring2);
        rings.add(ring3);

        // Siatka sektorów: sektor 0 zaczyna się na "północy" (-90°)
        for (int r = 0; r < SECTORS_PER_RING.length; r++) {
            int n = SECTORS_PER_RING[r];
            for (int i = 0; i < n; i++) {
                sectors.add(new RingSector(r + 1, i, n, -90.0 + i * 360.0 / n));
            }
        }
        placeInitialZone(ZoneId.FREEZER, 1, 0);
        placeInitialZone(ZoneId.PHARMA_COLD, 1, 2);
        placeInitialZone(ZoneId.DEEP_FREEZE, 2, 1);
        placeInitialZone(ZoneId.FOOD_COLD, 2, 4);
        placeInitialZone(ZoneId.DRY_STORAGE, 3, 2);
        placeInitialZone(ZoneId.LOADING_DOCK, 3, 6);

        int n = 1;
        for (StorageZone zone : zones) {
            String id = String.format("WIN_%02d", n++);
            TechnicalWindow window = new TechnicalWindow(id, "Okno techniczne " + id,
                    zone.getTileX() + zone.getTileWidth() - 1, zone.getTileY(), zone.getId());
            zone.getWindows().add(window);
        }
    }

    private void placeInitialZone(ZoneId id, int ring, int sector) {
        StorageZone zone = getZoneById(id);
        if (zone == null) return;
        getRing(ring).addSector(zone);
        getSector(ring, sector).assignZone(zone);
    }

    private void initializeGrid() {
        for (int x = 0; x < MAP_WIDTH; x++) {
            for (int y = 0; y < MAP_HEIGHT; y++) {
                tiles[x][y] = new Tile(x, y, TileType.CORRIDOR_FLOOR, ZoneId.CORRIDOR, true);
            }
        }
    }

    private void createZones() {
        // 1. MROŹNIA (-22°C) - Góra po lewej
        StorageZone freezer = new StorageZone(
                ZoneId.FREEZER, "MROŹNIA STANDARD", -22.0, -22.0, -25.0, -18.0,
                1, 1, 10, 8, 12, 65.0
        );

        // 2. GŁĘBOKIE MROŻENIE (-30°C) - Góra w środku
        StorageZone deepFreeze = new StorageZone(
                ZoneId.DEEP_FREEZE, "GŁĘBOKIE MROŻENIE", -30.0, -30.0, -35.0, -26.0,
                12, 1, 10, 8, 10, 50.0
        );

        // 3. CHŁODNIA LEKÓW (+5°C) - Góra po prawej
        StorageZone pharma = new StorageZone(
                ZoneId.PHARMA_COLD, "CHŁODNIA LEKÓW", 5.0, 5.0, 2.0, 8.0,
                23, 1, 12, 8, 10, 45.0
        );

        // 4. CHŁODNIA SPOŻYWCZA (+4°C) - Dół po lewej
        StorageZone food = new StorageZone(
                ZoneId.FOOD_COLD, "CHŁODNIA SPOŻYWCZA", 4.0, 4.0, 1.0, 6.0,
                1, 12, 16, 9, 20, 85.0
        );

        // 5. MAGAZYN SUCHY (+20°C) - Dół po prawej
        StorageZone dry = new StorageZone(
                ZoneId.DRY_STORAGE, "MAGAZYN SUCHY", 20.0, 20.0, 15.0, 25.0,
                18, 12, 17, 9, 25, 40.0
        );

        zones.add(freezer);
        zones.add(deepFreeze);
        zones.add(pharma);
        zones.add(food);
        zones.add(dry);

        for (StorageZone zone : zones) {
            for (int x = zone.getTileX(); x < zone.getTileX() + zone.getTileWidth(); x++) {
                for (int y = zone.getTileY(); y < zone.getTileY() + zone.getTileHeight(); y++) {
                    tiles[x][y].setType(TileType.FLOOR);
                    tiles[x][y].setZoneId(zone.getId());
                }
            }
        }
    }

    private void createWallsAndDoors() {
        for (int x = 0; x < MAP_WIDTH; x++) {
            setWall(x, 0);
            setWall(x, MAP_HEIGHT - 1);
        }
        for (int y = 0; y < MAP_HEIGHT; y++) {
            setWall(0, y);
            setWall(MAP_WIDTH - 1, y);
        }

        for (int y = 1; y < 9; y++) setWall(11, y);
        for (int y = 1; y < 9; y++) setWall(22, y);
        for (int x = 1; x < MAP_WIDTH - 1; x++) setWall(x, 9);
        for (int x = 1; x < MAP_WIDTH - 1; x++) setWall(x, 11);
        for (int y = 12; y < MAP_HEIGHT - 1; y++) setWall(17, y);

        // Śluzy / Drzwi chłodnicze
        Door d1 = new Door("DOOR_01", "Śluza Mroźni", 5, 9, true, ZoneId.FREEZER, "Korytarz Główny");
        addDoor(d1, ZoneId.FREEZER);

        Door d2 = new Door("DOOR_02", "Śluza Gł. Mrożenia", 16, 9, true, ZoneId.DEEP_FREEZE, "Korytarz Główny");
        addDoor(d2, ZoneId.DEEP_FREEZE);

        Door d3 = new Door("DOOR_03", "Hermetyczne Drzwi Leków", 27, 9, true, ZoneId.PHARMA_COLD, "Korytarz Główny");
        addDoor(d3, ZoneId.PHARMA_COLD);

        Door d4 = new Door("DOOR_04", "Wrota Chłodni Spożywczej", 8, 11, true, ZoneId.FOOD_COLD, "Korytarz Główny");
        addDoor(d4, ZoneId.FOOD_COLD);

        Door d5 = new Door("DOOR_05", "Brama Magazynu Suchego", 24, 11, true, ZoneId.DRY_STORAGE, "Korytarz Główny");
        addDoor(d5, ZoneId.DRY_STORAGE);
    }

    private void setWall(int x, int y) {
        tiles[x][y].setType(TileType.WALL);
        tiles[x][y].setWalkable(false);
    }

    private void addDoor(Door door, ZoneId zoneId) {
        mapObjects.add(door);
        tiles[door.getX()][door.getY()].setType(TileType.CORRIDOR_FLOOR);
        if (door.isHorizontal()) {
            tiles[door.getX() + 1][door.getY()].setType(TileType.CORRIDOR_FLOOR);
        } else {
            tiles[door.getX()][door.getY() + 1].setType(TileType.CORRIDOR_FLOOR);
        }

        for (StorageZone zone : zones) {
            if (zone.getId() == zoneId) {
                zone.getDoors().add(door);
            }
        }
    }

    private void createEquipmentAndCargo() {
        // --- 1. MROŹNIA (-22°C) ---
        CoolingUnit c1 = new CoolingUnit("COOL_01", "KrioAgregat Alpha", 2, 2, ZoneId.FREEZER, -22.0, 18.5);
        TemperatureSensor s1 = new TemperatureSensor("SENS_01", "Czujnik Temp T-101", 9, 2, ZoneId.FREEZER, -22.0);
        registerEquipment(c1, s1);

        Product pFish = new Product("PROD_01", "Filet z Łososia Mrożony", ProductCategory.FOOD_FROZEN, "LOT-SAL-01", 500, "kg", "2026-11-10", "2027-05-10", -25.0, -18.0);
        Product pMeat = new Product("PROD_02", "Wołowina Ekstra Mrożona", ProductCategory.FOOD_FROZEN, "LOT-BEEF-44", 800, "kg", "2026-11-12", "2027-06-12", -24.0, -18.0);

        Shelf sh1 = new Shelf("SH_01", "Regał A-01", 2, 5, 4, 1, ZoneId.FREEZER, 6, "MROZ-A1");
        sh1.addProduct(pFish);
        sh1.addProduct(pMeat);

        Shelf sh2 = new Shelf("SH_02", "Regał A-02", 2, 7, 4, 1, ZoneId.FREEZER, 6, "MROZ-A2");
        Product pVeg = new Product("PROD_03", "Warzywa na patelnię mix", ProductCategory.FOOD_FROZEN, "LOT-VEG-11", 350, "kg", "2026-11-15", "2027-11-15", -24.0, -18.0);
        sh2.addProduct(pVeg);

        Pallet pal1 = new Pallet("PAL_01", "Paleta Łosoś Norweski", 8, 6, ZoneId.FREEZER, pFish);

        mapObjects.add(sh1);
        mapObjects.add(sh2);
        mapObjects.add(pal1);
        registerZoneProducts(ZoneId.FREEZER, pFish, pMeat, pVeg);

        // --- 2. GŁĘBOKIE MROŻENIE (-30°C) ---
        CoolingUnit c2 = new CoolingUnit("COOL_02", "KrioAgregat Titan Polar", 13, 2, ZoneId.DEEP_FREEZE, -30.0, 24.0);
        TemperatureSensor s2 = new TemperatureSensor("SENS_02", "Czujnik Temp T-102", 20, 2, ZoneId.DEEP_FREEZE, -30.0);
        registerEquipment(c2, s2);

        Product pBio = new Product("PROD_04", "Biopreparaty Plazma Mrożona", ProductCategory.FOOD_FROZEN, "LOT-BIO-77", 120, "l", "2026-11-01", "2027-03-01", -35.0, -26.0);
        Product pStrains = new Product("PROD_05", "Szczepy laboratoryjne", ProductCategory.FOOD_FROZEN, "LOT-LAB-09", 50, "fiol", "2026-11-05", "2028-11-05", -35.0, -28.0);

        Shelf sh3 = new Shelf("SH_03", "Regał B-01", 14, 5, 4, 1, ZoneId.DEEP_FREEZE, 5, "POLAR-B1");
        sh3.addProduct(pBio);
        Shelf sh4 = new Shelf("SH_04", "Regał B-02", 14, 7, 4, 1, ZoneId.DEEP_FREEZE, 5, "POLAR-B2");
        sh4.addProduct(pStrains);

        Pallet pal2 = new Pallet("PAL_02", "Paleta Suchy Lód", 19, 6, ZoneId.DEEP_FREEZE, pBio);

        mapObjects.add(sh3);
        mapObjects.add(sh4);
        mapObjects.add(pal2);
        registerZoneProducts(ZoneId.DEEP_FREEZE, pBio, pStrains);

        // --- 3. CHŁODNIA LEKÓW (+5°C) ---
        CoolingUnit c3 = new CoolingUnit("COOL_03", "Agregat Precyzyjny PharmaCool", 24, 2, ZoneId.PHARMA_COLD, 5.0, 12.0);
        TemperatureSensor s3 = new TemperatureSensor("SENS_03", "Czujnik Temp T-103 GDP", 33, 2, ZoneId.PHARMA_COLD, 5.0);
        registerEquipment(c3, s3);

        Product pVax = new Product("PROD_06", "Szczepionki mRNA Comirnaty", ProductCategory.PHARMA_VACCINE, "VAX-2026-X", 2500, "dawek", "2026-11-14", "2027-02-14", 2.0, 8.0);
        Product pIns = new Product("PROD_07", "Insulina Lantus Solostar", ProductCategory.PHARMA_INSULIN, "INS-4421-A", 1400, "amp", "2026-11-12", "2027-08-12", 2.0, 8.0);
        Product pBioPharm = new Product("PROD_08", "Przeciwciała Monoklonalne", ProductCategory.PHARMA_VACCINE, "MAB-8812-P", 600, "fiol", "2026-11-16", "2027-04-16", 2.0, 8.0);

        Shelf sh5 = new Shelf("SH_05", "Regał C-01", 24, 5, 5, 1, ZoneId.PHARMA_COLD, 5, "PHARMA-C1");
        sh5.addProduct(pVax);
        sh5.addProduct(pIns);

        Shelf sh6 = new Shelf("SH_06", "Regał C-02", 24, 7, 5, 1, ZoneId.PHARMA_COLD, 5, "PHARMA-C2");
        sh6.addProduct(pBioPharm);

        Pallet pal3 = new Pallet("PAL_03", "Paleta Fiolki Szczepionkowe", 31, 6, ZoneId.PHARMA_COLD, pVax);

        mapObjects.add(sh5);
        mapObjects.add(sh6);
        mapObjects.add(pal3);
        registerZoneProducts(ZoneId.PHARMA_COLD, pVax, pIns, pBioPharm);

        // --- 4. CHŁODNIA SPOŻYWCZA (+4°C) ---
        CoolingUnit c4 = new CoolingUnit("COOL_04", "Agregat Przemysłowy EcoChill", 2, 13, ZoneId.FOOD_COLD, 4.0, 20.0);
        TemperatureSensor s4 = new TemperatureSensor("SENS_04", "Czujnik Temp T-104 HACCP", 15, 13, ZoneId.FOOD_COLD, 4.0);
        registerEquipment(c4, s4);

        Product pMilk = new Product("PROD_09", "Mleko Świeże Pasteryzowane 3.2%", ProductCategory.FOOD_FRESH, "LOT-MILK-99", 1200, "l", "2026-11-16", "2026-11-25", 1.0, 6.0);
        Product pCheese = new Product("PROD_10", "Ser Gouda bloki", ProductCategory.FOOD_FRESH, "LOT-CHEESE-88", 600, "kg", "2026-11-10", "2027-01-10", 1.0, 6.0);
        Product pChicken = new Product("PROD_11", "Filet z piersi kurczaka", ProductCategory.FOOD_FRESH, "LOT-CHK-02", 450, "kg", "2026-11-17", "2026-11-22", 0.0, 4.0);

        Shelf sh7 = new Shelf("SH_07", "Regał D-01", 3, 16, 5, 1, ZoneId.FOOD_COLD, 8, "FOOD-D1");
        sh7.addProduct(pMilk);
        sh7.addProduct(pCheese);

        Shelf sh8 = new Shelf("SH_08", "Regał D-02", 3, 18, 5, 1, ZoneId.FOOD_COLD, 8, "FOOD-D2");
        sh8.addProduct(pChicken);

        Shelf sh9 = new Shelf("SH_09", "Regał D-03", 10, 16, 5, 1, ZoneId.FOOD_COLD, 8, "FOOD-D3");

        Pallet pal4 = new Pallet("PAL_04", "Paleta Ser Gouda", 11, 19, ZoneId.FOOD_COLD, pCheese);

        mapObjects.add(sh7);
        mapObjects.add(sh8);
        mapObjects.add(sh9);
        mapObjects.add(pal4);
        registerZoneProducts(ZoneId.FOOD_COLD, pMilk, pCheese, pChicken);

        // --- 5. MAGAZYN SUCHY (+20°C) ---
        CoolingUnit c5 = new CoolingUnit("COOL_05", "Klimatyzator Strefowy HVAC", 19, 13, ZoneId.DRY_STORAGE, 20.0, 10.0);
        TemperatureSensor s5 = new TemperatureSensor("SENS_05", "Czujnik Temp T-105", 33, 13, ZoneId.DRY_STORAGE, 20.0);
        registerEquipment(c5, s5);

        Product pPacks = new Product("PROD_12", "Opakowania próżniowe sterylne", ProductCategory.DRY_GOODS, "LOT-PACK-12", 5000, "szt", "2026-10-01", "2029-10-01", 15.0, 25.0);
        Product pCans = new Product("PROD_13", "Konserwy sterylizowane warzywne", ProductCategory.DRY_GOODS, "LOT-CAN-33", 1800, "puszek", "2026-09-01", "2028-09-01", 10.0, 25.0);

        Shelf sh10 = new Shelf("SH_10", "Regał E-01", 20, 16, 5, 1, ZoneId.DRY_STORAGE, 10, "DRY-E1");
        sh10.addProduct(pPacks);

        Shelf sh11 = new Shelf("SH_11", "Regał E-02", 20, 18, 5, 1, ZoneId.DRY_STORAGE, 10, "DRY-E2");
        sh11.addProduct(pCans);

        Shelf sh12 = new Shelf("SH_12", "Regał E-03", 27, 16, 5, 1, ZoneId.DRY_STORAGE, 10, "DRY-E3");

        Pallet pal5 = new Pallet("PAL_05", "Paleta Kartony próżniowe", 29, 19, ZoneId.DRY_STORAGE, pPacks);

        mapObjects.add(sh10);
        mapObjects.add(sh11);
        mapObjects.add(sh12);
        mapObjects.add(pal5);
        registerZoneProducts(ZoneId.DRY_STORAGE, pPacks, pCans);
    }

    private void registerEquipment(CoolingUnit unit, TemperatureSensor sensor) {
        mapObjects.add(unit);
        mapObjects.add(sensor);

        for (StorageZone zone : zones) {
            if (zone.getId() == unit.getZoneId()) {
                zone.getCoolingUnits().add(unit);
                zone.getSensors().add(sensor);
            }
        }
    }

    private void registerZoneProducts(ZoneId zoneId, Product... prods) {
        StorageZone zone = getZoneById(zoneId);
        if (zone != null) {
            for (Product p : prods) {
                zone.getProducts().add(p);
            }
        }
    }

    public Tile getTile(int x, int y) {
        if (x < 0 || x >= MAP_WIDTH || y < 0 || y >= MAP_HEIGHT) {
            return null;
        }
        return tiles[x][y];
    }

    public MapObject getObjectAt(int x, int y) {
        for (MapObject obj : mapObjects) {
            if (obj.containsTile(x, y)) {
                return obj;
            }
        }
        return null;
    }

    public StorageZone getZoneAt(int x, int y) {
        for (StorageZone zone : zones) {
            if (zone.containsTile(x, y)) {
                return zone;
            }
        }
        return null;
    }

    public StorageZone getZoneById(ZoneId id) {
        for (StorageZone zone : zones) {
            if (zone.getId() == id) {
                return zone;
            }
        }
        return null;
    }

    public RingLayer getRingOf(ZoneId id) {
        for (RingLayer ring : rings) {
            if (ring.contains(id)) {
                return ring;
            }
        }
        return null;
    }

    public RingSector getSector(int ringIndex, int sectorIndex) {
        for (RingSector s : sectors) {
            if (s.getRingIndex() == ringIndex && s.getSectorIndex() == sectorIndex) return s;
        }
        return null;
    }

    public RingSector getSectorOfZone(ZoneId id) {
        for (RingSector s : sectors) {
            if (s.getZone() != null && s.getZone().getId() == id) return s;
        }
        return null;
    }

    public RingLayer getRing(int ringIndex) {
        for (RingLayer r : rings) {
            if (r.getRingIndex() == ringIndex) return r;
        }
        return null;
    }

    /** Najbliższa strefa magazynowa: najpierw w tym samym pierścieniu, potem w dowolnym. */
    public StorageZone findNearestZone(RingSector from) {
        StorageZone best = null;
        double bestScore = Double.MAX_VALUE;
        for (RingSector s : sectors) {
            if (s.getZone() == null || s == from) continue;
            double score = s.angularDistanceTo(from) + (s.getRingIndex() == from.getRingIndex() ? 0.0 : 1000.0);
            if (score < bestScore) {
                bestScore = score;
                best = s.getZone();
            }
        }
        return best;
    }

    /** Umieszcza budynek w wolnym sektorze. */
    public void placeBuilding(Building building) {
        building.getSector().placeBuilding(building);
        buildings.add(building);
        mapObjects.add(building);
    }

    /** Rejestruje nową strefę utworzoną przez budynek rozbudowy. */
    public void registerZone(StorageZone zone, RingSector sector, Building owner) {
        if (getZoneById(zone.getId()) != null) {
            throw new IllegalStateException("Strefa " + zone.getId() + " już istnieje");
        }
        sector.attachExpansionZone(zone);
        getRing(sector.getRingIndex()).addSector(zone);
        String winId = "WIN_" + owner.getId();
        zone.getWindows().add(new TechnicalWindow(winId, "Okno techniczne " + winId, 0, 0, zone.getId()));
        for (CoolingUnit u : zone.getCoolingUnits()) mapObjects.add(u);
        for (TemperatureSensor sn : zone.getSensors()) mapObjects.add(sn);
        for (Door d : zone.getDoors()) mapObjects.add(d);
        zones.add(zone);
    }

    public List<RingSector> getSectors() { return sectors; }
    public List<Building> getBuildings() { return buildings; }
    public FrostCore getFrostCore() { return frostCore; }
    public List<RingLayer> getRings() { return rings; }
    public List<StorageZone> getZones() { return zones; }
    public List<MapObject> getMapObjects() { return mapObjects; }
}

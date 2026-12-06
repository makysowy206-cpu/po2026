package pl.chlodnia.model;

/**
 * Reprezentuje pojedynczy kafelek na siatce 2D magazynu.
 */
public class Tile {
    private final int x;
    private final int y;
    private TileType type;
    private ZoneId zoneId;
    private boolean walkable;

    public Tile(int x, int y, TileType type, ZoneId zoneId, boolean walkable) {
        this.x = x;
        this.y = y;
        this.type = type;
        this.zoneId = zoneId;
        this.walkable = walkable;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public TileType getType() { return type; }
    public void setType(TileType type) { this.type = type; }
    public ZoneId getZoneId() { return zoneId; }
    public void setZoneId(ZoneId zoneId) { this.zoneId = zoneId; }
    public boolean isWalkable() { return walkable; }
    public void setWalkable(boolean walkable) { this.walkable = walkable; }
}

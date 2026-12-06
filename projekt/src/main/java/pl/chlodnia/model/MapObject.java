package pl.chlodnia.model;

/**
 * Klasa bazowa dla wszystkich interaktywnych obiektów rozmieszczonych na mapie magazynu 2D.
 */
public abstract class MapObject {
    private final String id;
    private String name;
    private int x; // współrzędna kafelkowa X
    private int y; // współrzędna kafelkowa Y
    private int width;  // szerokość w kafelkach
    private int height; // wysokość w kafelkach
    private ZoneId zoneId;
    private String icon;

    public MapObject(String id, String name, int x, int y, int width, int height, ZoneId zoneId, String icon) {
        this.id = id;
        this.name = name;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.zoneId = zoneId;
        this.icon = icon;
    }

    public boolean containsTile(int tileX, int tileY) {
        return tileX >= x && tileX < x + width && tileY >= y && tileY < y + height;
    }

    public abstract String getStatusDescription();
    public abstract String getDetails();

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getX() { return x; }
    public void setX(int x) { this.x = x; }
    public int getY() { return y; }
    public void setY(int y) { this.y = y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public ZoneId getZoneId() { return zoneId; }
    public void setZoneId(ZoneId zoneId) { this.zoneId = zoneId; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
}

package pl.chlodnia.model;

/**
 * Reprezentuje pojedyncze zdarzenie lub alarm wygenerowany w chłodni.
 * Przechowuje czas w grze, powiązany obiekt lub strefę, status aktywności
 * oraz naliczone straty finansowe z tytułu ignorowania problemu.
 */
public class WarehouseEvent {
    private final String id;
    private final WarehouseEventType type;
    private final EventSeverity severity;
    private final int day;
    private final String gameTime;
    private final ZoneId zoneId;
    private final String targetObjectId;
    private final String title;
    private final String description;

    private boolean active;
    private boolean acknowledged;
    private double penaltyAccumulated;
    private double activeDurationSeconds;

    public WarehouseEvent(String id, WarehouseEventType type, EventSeverity severity,
                          int day, String gameTime, ZoneId zoneId, String targetObjectId,
                          String title, String description) {
        this.id = id;
        this.type = type;
        this.severity = severity;
        this.day = day;
        this.gameTime = gameTime;
        this.zoneId = zoneId;
        this.targetObjectId = targetObjectId;
        this.title = title;
        this.description = description;
        this.active = type.isRequiresAttention();
        this.acknowledged = false;
        this.penaltyAccumulated = 0.0;
        this.activeDurationSeconds = 0.0;
    }

    public void updateActiveTime(double deltaSeconds, double penaltyPerSecond) {
        if (active) {
            activeDurationSeconds += deltaSeconds;
            penaltyAccumulated += penaltyPerSecond * deltaSeconds;
        }
    }

    public void acknowledge() {
        this.acknowledged = true;
    }

    public void resolve() {
        this.active = false;
    }

    public String getId() { return id; }
    public WarehouseEventType getType() { return type; }
    public EventSeverity getSeverity() { return severity; }
    public int getDay() { return day; }
    public String getGameTime() { return gameTime; }
    public ZoneId getZoneId() { return zoneId; }
    public String getTargetObjectId() { return targetObjectId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isActive() { return active; }
    public boolean isAcknowledged() { return acknowledged; }
    public double getPenaltyAccumulated() { return penaltyAccumulated; }
    public double getActiveDurationSeconds() { return activeDurationSeconds; }
}

package pl.chlodnia.model;

/**
 * Rodzaje zadań serwisowych (tasków) FROSTNET. Każdy typ określa, ile czasu
 * zajmuje ekipie technicznej, jakie zdarzenie zamyka i ile Zaufania daje
 * wykonanie ręczne przez gracza (mini-gra).
 */
public enum TaskType {
    WINDOW_SEAL("Uszczelnienie okna technicznego", 90.0, WarehouseEventType.WINDOW_UNSEALED, 2.0, "▦"),
    DEFROST_EVAPORATOR("Odszranianie parownika", 150.0, WarehouseEventType.COOLING_UNIT_FROSTED, 2.0, "❄"),
    PIPE_PRESSURE("Uszczelnienie rurociągu i dobicie czynnika", 180.0, WarehouseEventType.PIPE_LEAK_REFRIGERANT, 3.0, "🔧"),
    SENSOR_CALIBRATION("Kalibracja czujnika temperatury", 60.0, WarehouseEventType.SENSOR_CALIBRATION_DRIFT, 1.0, "📡"),
    AIRLOCK_SEAL("Domknięcie śluzy", 30.0, WarehouseEventType.DOOR_OPEN_TOO_LONG, 1.0, "🚪"),
    PHARMA_AUDIT("Audyt partii leków (GDP)", 240.0, WarehouseEventType.PHARMA_CHAIN_BREACH, 4.0, "💊");

    private final String label;
    private final double crewDurationSeconds;
    private final WarehouseEventType resolvesEvent;
    private final double manualTrustReward;
    private final String icon;

    TaskType(String label, double crewDurationSeconds, WarehouseEventType resolvesEvent, double manualTrustReward, String icon) {
        this.label = label;
        this.crewDurationSeconds = crewDurationSeconds;
        this.resolvesEvent = resolvesEvent;
        this.manualTrustReward = manualTrustReward;
        this.icon = icon;
    }

    public String getLabel() { return label; }
    /** Czas wykonania przez jednego technika przy wydajności 1.0 [s symulacji]. */
    public double getCrewDurationSeconds() { return crewDurationSeconds; }
    public WarehouseEventType getResolvesEvent() { return resolvesEvent; }
    public double getManualTrustReward() { return manualTrustReward; }
    public String getIcon() { return icon; }
}

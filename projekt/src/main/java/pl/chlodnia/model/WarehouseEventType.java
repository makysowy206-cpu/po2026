package pl.chlodnia.model;

/**
 * Typy zdarzeń generowanych przez chłodnię magazynową.
 */
public enum WarehouseEventType {
    TEMPERATURE_OUT_OF_BOUNDS("Przekroczenie temperatury dopuszczalnej", true),
    TEMPERATURE_NORMALIZED("Powrót temperatury do normy", false),
    COOLING_UNIT_FAILURE("Awaria agregatu chłodniczego", true),
    COOLING_UNIT_REPAIRED("Naprawa i wznowienie pracy agregatu", false),
    SENSOR_OFFLINE("Utrata sygnału czujnika IoT", true),
    SENSOR_LOW_BATTERY("Niski poziom baterii czujnika", true),
    SENSOR_CALIBRATED("Pomyślna kalibracja czujnika", false),
    DOOR_OPEN_TOO_LONG("Pozostawienie otwartej śluzy przez zbyt długi czas", true),
    DOOR_SECURED("Zamknięcie i uszczelnienie śluzy", false),
    PRODUCT_QUALITY_DEGRADATION("Pogorszenie jakości partii towarowej", true),
    PRODUCT_SPOILED("Zepsucie i utrata przydatności partii", true),
    PHARMA_CHAIN_BREACH("Naruszenie łańcucha chłodniczego leków (GDP)", true),
    PHARMA_INSPECTED("Zakończenie certyfikacji farmaceutycznej", false),
    PRODUCT_DISPOSED("Utylizacja niezdatnych produktów", false),
    HUMIDITY_CRITICAL("Krytyczny poziom wilgotności komory", true),
    CORE_OVERHEATING("Przegrzanie Rdzenia FrostNet (stres > 75%)", true),
    CORE_SHUTDOWN("Awaryjne wyłączenie Rdzenia FrostNet", true),
    COOLING_UNIT_FROSTED("Oszronienie parownika agregatu", true),
    PIPE_LEAK_REFRIGERANT("Wyciek czynnika chłodniczego z rurociągu", true),
    WINDOW_UNSEALED("Rozszczelnienie okna technicznego", true),
    SENSOR_CALIBRATION_DRIFT("Dryf kalibracji czujnika", true),
    DIRECTIVE_SIGNED("Podpisanie dyrektywy", false),
    BUILDING_CONSTRUCTED("Ukończenie budowy", false),
    DAILY_REPORT("Raport dzienny i przychód z kontraktów", false);

    private final String description;
    private final boolean requiresAttention;

    WarehouseEventType(String description, boolean requiresAttention) {
        this.description = description;
        this.requiresAttention = requiresAttention;
    }

    public String getDescription() { return description; }
    public boolean isRequiresAttention() { return requiresAttention; }
}

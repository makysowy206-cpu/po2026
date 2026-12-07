package pl.chlodnia.model;

/**
 * Rdzeń FrostNet — centralna sprężarkownia zasilająca wszystkie pierścienie chłodni.
 * <p>
 * Gracz ustawia poziom mocy (0–5) i może włączyć tryb Overdrive (+50% mocy chłodzenia),
 * który szybko podnosi stres rdzenia. Przy 75% stresu rdzeń zgłasza ostrzeżenie,
 * przy 100% następuje awaryjne wyłączenie (moc 0, Overdrive OFF) do czasu,
 * aż stres spadnie poniżej progu ponownego rozruchu.
 */
public class FrostCore extends MapObject {

    public static final int MIN_POWER_LEVEL = 0;
    public static final int MAX_POWER_LEVEL = 5;

    public static final double WARNING_STRESS = 75.0;
    public static final double SHUTDOWN_STRESS = 100.0;
    public static final double RESTART_STRESS = 40.0;

    static final double COOLING_KW_PER_LEVEL = 8.0;
    static final double OVERDRIVE_COOLING_MULTIPLIER = 1.5;
    static final double IDLE_CONSUMPTION_KW = 1.0;
    static final double CONSUMPTION_KW_PER_LEVEL = 6.0;
    static final double OVERDRIVE_CONSUMPTION_MULTIPLIER = 1.8;

    static final double OVERDRIVE_STRESS_RATE_PER_LEVEL = 0.35; // %/s na poziom mocy (przy zimnym rdzeniu)
    static final double MAX_LEVEL_STRESS_RATE = 0.15;           // %/s przy mocy 5 bez Overdrive
    static final double STRESS_COOLDOWN_RATE = 0.5;             // %/s gdy rdzeń odpoczywa
    /** Rozgrzany rdzeń przegrzewa się szybciej: tempo × (1 + stres/100), czyli do 2× przy 100%. */
    static final double STRESS_SELF_HEATING = 1.0;

    static final double REFRIGERANT_USE_PER_LEVEL = 0.002;      // %/s na poziom mocy
    static final double LOW_REFRIGERANT_THRESHOLD = 20.0;       // poniżej spada wydajność

    /** Wynik pojedynczego taktu rdzenia — sygnał dla silnika symulacji. */
    public enum CoreAlert {
        NONE,
        OVERHEAT_WARNING,
        SHUTDOWN
    }

    private int powerLevel;
    private boolean overdriveActive;
    private double coreStress;          // 0–100 %
    private double refrigerantPercent;  // 0–100 %
    private double energyConsumptionKw; // chwilowy pobór mocy
    private double energyConsumedKwh;   // licznik energii od startu
    private boolean shutdown;
    private boolean warningRaised;
    private int powerCap = MAX_POWER_LEVEL; // limit mocy (np. dyrektywa racjonowania energii)

    public FrostCore(String id, String name, int x, int y) {
        super(id, name, x, y, 2, 2, ZoneId.CORRIDOR, "✳");
        this.powerLevel = 2;
        this.overdriveActive = false;
        this.coreStress = 0.0;
        this.refrigerantPercent = 100.0;
        this.shutdown = false;
        this.warningRaised = false;
        recalculateConsumption();
    }

    /**
     * Ustawia poziom mocy rdzenia.
     *
     * @return false, jeśli rdzeń jest w stanie awaryjnego wyłączenia i nie może jeszcze ruszyć
     * @throws IllegalArgumentException dla poziomu spoza zakresu 0–5
     */
    public boolean setPowerLevel(int level) {
        if (level < MIN_POWER_LEVEL || level > MAX_POWER_LEVEL) {
            throw new IllegalArgumentException("Poziom mocy rdzenia musi być w zakresie 0–5, podano: " + level);
        }
        if ((shutdown && level > 0) || level > powerCap) {
            return false;
        }
        this.powerLevel = level;
        if (level == 0) {
            overdriveActive = false;
        }
        recalculateConsumption();
        return true;
    }

    /** Przełącza Overdrive. Nie działa przy mocy 0 ani w stanie awaryjnego wyłączenia. */
    public void toggleOverdrive() {
        if (overdriveActive) {
            overdriveActive = false;
        } else if (!shutdown && powerLevel > 0) {
            overdriveActive = true;
        }
        recalculateConsumption();
    }

    /** Uzupełnia czynnik chłodniczy (np. po naprawie wycieku). */
    public void refillRefrigerant(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Ilość czynnika nie może być ujemna");
        }
        refrigerantPercent = Math.min(100.0, refrigerantPercent + amount);
    }

    /** Symuluje wyciek czynnika (zdarzenie PIPE_LEAK_REFRIGERANT). */
    public void leakRefrigerant(double amount) {
        refrigerantPercent = Math.max(0.0, refrigerantPercent - Math.abs(amount));
    }

    /** Moc chłodzenia rozprowadzana do pierścieni [kW]. */
    public double getCoolingOutputKw() {
        if (shutdown || powerLevel == 0) {
            return 0.0;
        }
        double output = COOLING_KW_PER_LEVEL * powerLevel;
        if (overdriveActive) {
            output *= OVERDRIVE_COOLING_MULTIPLIER;
        }
        return output * getRefrigerantEfficiency();
    }

    /** Współczynnik 0–1: przy niskim poziomie czynnika wydajność spada liniowo do zera. */
    public double getRefrigerantEfficiency() {
        return Math.min(1.0, refrigerantPercent / LOW_REFRIGERANT_THRESHOLD);
    }

    /**
     * Jeden takt symulacji rdzenia: stres, zużycie czynnika i energii.
     *
     * @return alarm do obsłużenia przez silnik (ostrzeżenie zgłaszane tylko raz na przekroczenie progu)
     */
    public CoreAlert update(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return CoreAlert.NONE;
        }

        // 1. Stres rdzenia
        double stressRate;
        if (shutdown || powerLevel == 0) {
            stressRate = -STRESS_COOLDOWN_RATE;
        } else if (overdriveActive) {
            stressRate = OVERDRIVE_STRESS_RATE_PER_LEVEL * powerLevel * (1 + STRESS_SELF_HEATING * coreStress / 100.0);
        } else if (powerLevel == MAX_POWER_LEVEL) {
            stressRate = MAX_LEVEL_STRESS_RATE * (1 + STRESS_SELF_HEATING * coreStress / 100.0);
        } else {
            stressRate = -STRESS_COOLDOWN_RATE;
        }
        coreStress = clamp(coreStress + stressRate * deltaSeconds, 0.0, SHUTDOWN_STRESS);

        // 2. Zużycie czynnika i energii
        if (!shutdown && powerLevel > 0) {
            double use = REFRIGERANT_USE_PER_LEVEL * powerLevel * (overdriveActive ? 2.0 : 1.0);
            refrigerantPercent = Math.max(0.0, refrigerantPercent - use * deltaSeconds);
        }
        energyConsumedKwh += energyConsumptionKw * deltaSeconds / 3600.0;

        // 3. Progi alarmowe
        if (!shutdown && coreStress >= SHUTDOWN_STRESS) {
            shutdown = true;
            overdriveActive = false;
            powerLevel = 0;
            recalculateConsumption();
            return CoreAlert.SHUTDOWN;
        }
        if (shutdown && coreStress < RESTART_STRESS) {
            shutdown = false; // gracz może ponownie ustawić moc
        }
        if (coreStress < WARNING_STRESS) {
            warningRaised = false;
        } else if (!shutdown && !warningRaised) {
            warningRaised = true;
            return CoreAlert.OVERHEAT_WARNING;
        }
        return CoreAlert.NONE;
    }

    /** Ustawia maksymalny dozwolony poziom mocy; obniża bieżący poziom, jeśli go przekracza. */
    public void setPowerCap(int cap) {
        if (cap < MIN_POWER_LEVEL || cap > MAX_POWER_LEVEL) {
            throw new IllegalArgumentException("Limit mocy musi być w zakresie 0–5");
        }
        this.powerCap = cap;
        if (powerLevel > cap) {
            powerLevel = cap;
            if (cap == 0) overdriveActive = false;
            recalculateConsumption();
        }
    }

    public int getPowerCap() { return powerCap; }

    private void recalculateConsumption() {
        if (shutdown || powerLevel == 0) {
            energyConsumptionKw = IDLE_CONSUMPTION_KW;
            return;
        }
        double kw = IDLE_CONSUMPTION_KW + CONSUMPTION_KW_PER_LEVEL * powerLevel;
        if (overdriveActive) {
            kw *= OVERDRIVE_CONSUMPTION_MULTIPLIER;
        }
        energyConsumptionKw = kw;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    public int getPowerLevel() { return powerLevel; }
    public boolean isOverdriveActive() { return overdriveActive; }
    public double getCoreStress() { return coreStress; }
    public void setCoreStress(double coreStress) { this.coreStress = clamp(coreStress, 0.0, SHUTDOWN_STRESS); }
    public double getRefrigerantPercent() { return refrigerantPercent; }
    public double getEnergyConsumptionKw() { return energyConsumptionKw; }
    public double getEnergyConsumedKwh() { return energyConsumedKwh; }
    public boolean isShutdown() { return shutdown; }

    @Override
    public String getStatusDescription() {
        if (shutdown) return "AWARYJNE WYŁĄCZENIE ⚡";
        if (coreStress >= WARNING_STRESS) return "PRZEGRZANIE ⚠";
        if (overdriveActive) return "OVERDRIVE 🔥";
        if (powerLevel == 0) return "WSTRZYMANY";
        return "PRACA NOMINALNA ✓";
    }

    @Override
    public String getDetails() {
        return String.format("Rdzeń: %s\nStatus: %s\nPoziom mocy: %d/%d%s\nStres rdzenia: %.1f%%\n"
                        + "Czynnik chłodniczy: %.1f%%\nMoc chłodzenia: %.1f kW\nPobór energii: %.1f kW",
                getName(), getStatusDescription(), powerLevel, MAX_POWER_LEVEL,
                overdriveActive ? " (OVERDRIVE)" : "",
                coreStress, refrigerantPercent, getCoolingOutputKw(), energyConsumptionKw);
    }
}

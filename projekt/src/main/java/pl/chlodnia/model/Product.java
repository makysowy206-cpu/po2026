package pl.chlodnia.model;

/**
 * Model pojedynczego towaru / partii magazynowej.
 * Zawiera rygorystyczne wymagania temperaturowe, monitoring ekspozycji termicznej
 * oraz zróżnicowaną logikę degradacji jakości dla żywności i leków.
 */
public class Product {
    private final String id;
    private final String name;
    private final ProductCategory category;
    private final String batchNumber;
    private int quantity;
    private final String unit;
    private final String intakeDate;
    private final String expiryDate;

    private final double minSafeTemp;
    private final double maxSafeTemp;

    private double quality; // 0.0 - 100.0%
    private ProductStatus status;
    private double badTempExposureSeconds; // Łączny czas przebywania w nieprawidłowej temperaturze

    public Product(String id, String name, ProductCategory category, String batchNumber,
                   int quantity, String unit, String intakeDate, String expiryDate,
                   double minSafeTemp, double maxSafeTemp) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.batchNumber = batchNumber;
        this.quantity = quantity;
        this.unit = unit;
        this.intakeDate = intakeDate;
        this.expiryDate = expiryDate;
        this.minSafeTemp = minSafeTemp;
        this.maxSafeTemp = maxSafeTemp;
        this.quality = 100.0;
        this.badTempExposureSeconds = 0.0;
        this.status = category.isPharmaceutical() ? ProductStatus.SAFE : ProductStatus.GOOD;
    }

    /**
     * Aktualizuje stan produktu na podstawie bieżącej temperatury otoczenia i upływu czasu symulacji.
     *
     * @param currentTemp  aktualna temperatura w strefie składowania
     * @param deltaSeconds liczba symulowanych sekund w bieżącym cyklu
     */
    public void updateCondition(double currentTemp, double deltaSeconds) {
        boolean outOfRange = currentTemp < minSafeTemp || currentTemp > maxSafeTemp;

        if (outOfRange) {
            badTempExposureSeconds += deltaSeconds;
            double tempDeviation = (currentTemp > maxSafeTemp) ? (currentTemp - maxSafeTemp) : (minSafeTemp - currentTemp);

            if (category.isPharmaceutical()) {
                // LEKI: Rygorystyczny reżim GDP – utrata właściwości następuje gwałtownie
                double lossRate = 0.08 * (1.0 + tempDeviation * 0.5);
                quality = Math.max(0.0, quality - lossRate * deltaSeconds);

                if (quality < 30.0 || badTempExposureSeconds > 300) {
                    status = ProductStatus.DISPOSE;
                } else if (quality < 70.0 || badTempExposureSeconds > 120) {
                    status = ProductStatus.COMPROMISED;
                } else {
                    status = ProductStatus.REQUIRES_INSPECTION;
                }
            } else {
                // ŻYWNOŚĆ: Zwykła utrata świeżości zależna od odchyłki
                double lossRate = 0.02 * (1.0 + tempDeviation * 0.25);
                quality = Math.max(0.0, quality - lossRate * deltaSeconds);

                if (quality < 15.0) {
                    status = ProductStatus.SPOILED;
                } else if (quality < 50.0) {
                    status = ProductStatus.CRITICAL;
                } else if (quality < 90.0) {
                    status = ProductStatus.WARNING;
                }
            }
        } else {
            // Temperatura w normie: jakość NIE powraca (utracona świeżość bezpowrotnie przepada)
            if (!category.isPharmaceutical()) {
                if (status == ProductStatus.WARNING && quality >= 80.0) {
                    status = ProductStatus.GOOD;
                }
            } else {
                // W przypadku leków: jeśli raz wystąpiło naruszenie, status NIGDY nie wraca automatycznie do SAFE!
                // Wymaga manualnej certyfikacji jakości (audytu farmaceutycznego).
                if (status == ProductStatus.SAFE && badTempExposureSeconds > 0) {
                    status = ProductStatus.REQUIRES_INSPECTION;
                }
            }
        }
    }

    /**
     * Procedura kontroli jakości / certyfikacji farmaceutycznej (audyt GDP).
     * Umożliwia dopuszczenie partii do obrotu po weryfikacji laboratoryjnej,
     * o ile jakość nie spadła poniżej progu krytycznego.
     */
    public boolean inspectAndCertify(String inspectorId) {
        if (!category.isPharmaceutical()) {
            return true;
        }

        if (status == ProductStatus.DISPOSE || quality < 50.0) {
            this.status = ProductStatus.DISPOSE;
            return false;
        }

        if (quality >= 70.0) {
            this.status = ProductStatus.SAFE;
            this.badTempExposureSeconds = 0.0;
            return true;
        } else {
            this.status = ProductStatus.COMPROMISED;
            return false;
        }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public ProductCategory getCategory() { return category; }
    public String getBatchNumber() { return batchNumber; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getUnit() { return unit; }
    public String getIntakeDate() { return intakeDate; }
    public String getExpiryDate() { return expiryDate; }
    public double getMinSafeTemp() { return minSafeTemp; }
    public double getMaxSafeTemp() { return maxSafeTemp; }
    public double getQuality() { return quality; }
    public ProductStatus getStatus() { return status; }
    public double getBadTempExposureSeconds() { return badTempExposureSeconds; }
    public boolean isPharmaceutical() { return category.isPharmaceutical(); }
}

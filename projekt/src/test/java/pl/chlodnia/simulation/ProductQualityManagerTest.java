package pl.chlodnia.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.chlodnia.model.*;

import static org.junit.jupiter.api.Assertions.*;

public class ProductQualityManagerTest {

    private ProductQualityManager qualityManager;
    private StorageZone foodZone;
    private StorageZone pharmaZone;

    private Product milk;
    private Product vaccine;

    @BeforeEach
    public void setUp() {
        qualityManager = new ProductQualityManager();

        foodZone = new StorageZone(ZoneId.FOOD_COLD, "CHŁODNIA SPOŻYWCZA", 4.0, 4.0, 1.0, 6.0, 1, 12, 16, 9, 20, 80.0);
        pharmaZone = new StorageZone(ZoneId.PHARMA_COLD, "CHŁODNIA LEKÓW", 5.0, 5.0, 2.0, 8.0, 23, 1, 12, 8, 10, 45.0);

        milk = new Product("P_MILK", "Mleko Świeże", ProductCategory.FOOD_FRESH, "LOT-M1", 100, "l", "2026-11-10", "2026-11-20", 1.0, 6.0);
        vaccine = new Product("P_VAX", "Szczepionka mRNA", ProductCategory.PHARMA_VACCINE, "LOT-V1", 500, "fiol", "2026-11-10", "2027-02-10", 2.0, 8.0);

        foodZone.getProducts().add(milk);
        pharmaZone.getProducts().add(vaccine);
    }

    @Test
    @DisplayName("Jakość żywności spada przy zbyt wysokiej temperaturze i zmienia status")
    public void testFoodQualityDegradesInWarmConditions() {
        foodZone.setCurrentTemp(16.0); // Przekroczenie normy (+16°C zamiast max +6°C)

        qualityManager.updateZoneProducts(foodZone, 200.0);

        assertTrue(milk.getQuality() < 100.0, "Jakość mleka powinna spaść po narażeniu na +16°C");
        assertNotEquals(ProductStatus.GOOD, milk.getStatus(), "Status powinien ulec pogorszeniu");
    }

    @Test
    @DisplayName("Po przywróceniu temperatury utracona jakość żywności NIE odrasta")
    public void testFoodQualityDoesNotRecoverWhenCooled() {
        foodZone.setCurrentTemp(18.0);
        qualityManager.updateZoneProducts(foodZone, 150.0);

        double degradedQuality = milk.getQuality();
        assertTrue(degradedQuality < 100.0);

        // Przywrócenie idealnej temperatury +4°C
        foodZone.setCurrentTemp(4.0);
        qualityManager.updateZoneProducts(foodZone, 100.0);

        assertEquals(degradedQuality, milk.getQuality(), 0.001, "Jakość żywności nie może samoczynnie wzrosnąć po schłodzeniu");
    }

    @Test
    @DisplayName("Reżim farmaceutyczny: naruszenie łańcucha chłodniczego NIE przywraca automatycznie statusu SAFE")
    public void testPharmaStrictRegimeRequiresInspection() {
        pharmaZone.setCurrentTemp(14.0); // Przekroczenie normy dla leków (max +8°C)

        qualityManager.updateZoneProducts(pharmaZone, 60.0);

        assertEquals(ProductStatus.REQUIRES_INSPECTION, vaccine.getStatus(), "Lek musi przejść w stan wymagający kontroli");
        assertTrue(vaccine.getBadTempExposureSeconds() > 0);

        // Przywrócenie temperatury do normy (+5°C)
        pharmaZone.setCurrentTemp(5.0);
        qualityManager.updateZoneProducts(pharmaZone, 60.0);

        assertNotEquals(ProductStatus.SAFE, vaccine.getStatus(),
                "Zgodnie z procedurami GDP lek po przegrzaniu NIE może automatycznie stać się bezpieczny bez certyfikacji");
        assertEquals(ProductStatus.REQUIRES_INSPECTION, vaccine.getStatus());
    }

    @Test
    @DisplayName("Certyfikacja farmaceutyczna pozwala dopuścić lek do obrotu po audycie lub skierować do utylizacji")
    public void testPharmaInspectionCertification() {
        pharmaZone.setCurrentTemp(10.0);
        qualityManager.updateZoneProducts(pharmaZone, 30.0);
        assertEquals(ProductStatus.REQUIRES_INSPECTION, vaccine.getStatus());

        // Audyt farmaceuty
        boolean certified = vaccine.inspectAndCertify("INSPEKTOR_01");
        assertTrue(certified, "Lek o wysokiej jakości (>70%) powinien zostać certyfikowany");
        assertEquals(ProductStatus.SAFE, vaccine.getStatus(), "Po pozytywnej kontroli status powinien powrócić do SAFE");
    }
}

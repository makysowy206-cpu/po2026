package pl.chlodnia.simulation;

import pl.chlodnia.model.Product;
import pl.chlodnia.model.StorageZone;

/**
 * Menadżer jakości i świeżości produktów.
 * Odpowiada za ewaluację warunków chłodniczych i degradację partii towarowych w czasie.
 */
public class ProductQualityManager {

    /**
     * Aktualizuje stan wszystkich partii towarowych znajdujących się w danej strefie chłodniczej.
     *
     * @param zone         strefa z produktami
     * @param deltaSeconds krok symulacji w sekundach
     */
    public void updateZoneProducts(StorageZone zone, double deltaSeconds) {
        double currentTemp = zone.getCurrentTemp();

        for (Product product : zone.getProducts()) {
            product.updateCondition(currentTemp, deltaSeconds);
        }
    }
}

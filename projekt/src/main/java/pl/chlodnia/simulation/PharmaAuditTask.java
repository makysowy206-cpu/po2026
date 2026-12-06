package pl.chlodnia.simulation;

import pl.chlodnia.model.Product;
import pl.chlodnia.model.ProductStatus;
import pl.chlodnia.model.TaskType;
import pl.chlodnia.model.ZoneId;

/** Audyt GDP partii leków po naruszeniu łańcucha chłodniczego. */
public class PharmaAuditTask extends MaintenanceTask {
    public static final String INSPECTOR_ID = "FROSTNET-QA";

    private final Product product;
    private boolean certified;

    public PharmaAuditTask(String id, Product product, ZoneId zoneId) {
        super(id, TaskType.PHARMA_AUDIT, zoneId, product.getId());
        this.product = product;
    }

    @Override
    protected void applyFix() { certified = product.inspectAndCertify(INSPECTOR_ID); }

    @Override
    public boolean isProblemPresent() { return product.getStatus() == ProductStatus.REQUIRES_INSPECTION; }

    @Override
    public String getDescription() {
        return String.format("Zweryfikuj zapis temperatur i certyfikuj partię '%s' [%s].", product.getName(), product.getBatchNumber());
    }

    /** Wynik audytu: true = partia dopuszczona, false = do utylizacji / skompromitowana. */
    public boolean isCertified() { return certified; }
    public Product getProduct() { return product; }
}

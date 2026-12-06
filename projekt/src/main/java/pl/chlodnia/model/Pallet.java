package pl.chlodnia.model;

/**
 * Paleta euro ze składowanym towarem na posadzce magazynu.
 */
public class Pallet extends MapObject {
    private Product assignedProduct;

    public Pallet(String id, String name, int x, int y, ZoneId zoneId, Product assignedProduct) {
        super(id, name, x, y, 1, 1, zoneId, "📦");
        this.assignedProduct = assignedProduct;
    }

    public Product getAssignedProduct() {
        return assignedProduct;
    }

    public void setAssignedProduct(Product assignedProduct) {
        this.assignedProduct = assignedProduct;
    }

    @Override
    public String getStatusDescription() {
        if (assignedProduct == null) return "PUSTA PALETA";
        return String.format("%s (Jakość: %.0f%%)", assignedProduct.getName(), assignedProduct.getQuality());
    }

    @Override
    public String getDetails() {
        if (assignedProduct == null) {
            return String.format("Paleta: %s\nStan: PUSTA\nLokalizacja: %s", getName(), getZoneId().getDisplayName());
        }
        return String.format("Paleta: %s\nTowar: %s\nKategoria: %s\nIlość: %d %s\nNr partii: %s\nTermin: %s\nJakość: %.1f%% [%s]\nEkspozycja poza normą: %.0f s",
                getName(),
                assignedProduct.getName(),
                assignedProduct.getCategory().getDisplayName(),
                assignedProduct.getQuantity(),
                assignedProduct.getUnit(),
                assignedProduct.getBatchNumber(),
                assignedProduct.getExpiryDate(),
                assignedProduct.getQuality(),
                assignedProduct.getStatus().getDescription(),
                assignedProduct.getBadTempExposureSeconds()
        );
    }
}

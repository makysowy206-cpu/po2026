package pl.chlodnia.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Regał magazynowy (Shelf) wysokiego składowania.
 * Przechowuje listę konkretnych partii produktów.
 */
public class Shelf extends MapObject {
    private final int capacity;
    private final String shelfCode;
    private final List<Product> products = new ArrayList<>();

    public Shelf(String id, String name, int x, int y, int width, int height, ZoneId zoneId,
                 int capacity, String shelfCode) {
        super(id, name, x, y, width, height, zoneId, "🗄");
        this.capacity = capacity;
        this.shelfCode = shelfCode;
    }

    public void addProduct(Product product) {
        if (products.size() < capacity) {
            products.add(product);
        }
    }

    public List<Product> getProducts() {
        return products;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getOccupied() {
        return products.size();
    }

    public double getOccupancyRatio() {
        return capacity > 0 ? (double) products.size() / capacity : 0.0;
    }

    public double getAverageQuality() {
        if (products.isEmpty()) return 100.0;
        double sum = 0.0;
        for (Product p : products) {
            sum += p.getQuality();
        }
        return sum / products.size();
    }

    @Override
    public String getStatusDescription() {
        if (products.isEmpty()) return "PUSTY";
        return String.format("%d/%d palet (Śr. jakość: %.0f%%)", products.size(), capacity, getAverageQuality());
    }

    @Override
    public String getDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Regał: %s [%s]\nZajętość: %d/%d (%.0f%%)\nŚrednia jakość: %.1f%%\n\nPrzechowywane partie:\n",
                getName(), shelfCode, products.size(), capacity, getOccupancyRatio() * 100.0, getAverageQuality()));

        if (products.isEmpty()) {
            sb.append("(Brak towarów na regale)");
        } else {
            for (Product p : products) {
                sb.append(String.format("• %s [%s]: %.0f%% (%s)\n",
                        p.getName(), p.getBatchNumber(), p.getQuality(), p.getStatus().getDescription()));
            }
        }
        return sb.toString();
    }
}

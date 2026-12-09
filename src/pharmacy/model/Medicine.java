package pharmacy.model;

import java.time.LocalDate;

/** One medicine in the pharmacy. */
public class Medicine implements Identifiable<Integer> {

    /** Stock at or below this number counts as "low". */
    public static final int LOW_STOCK_LIMIT = 20;

    private int id;
    private String name;
    private String company;
    private Category category;
    private String strength;
    private double price;
    private int quantity;
    private LocalDate expiry;

    public Medicine(int id, String name, String company, Category category, String strength,
                    double price, int quantity, LocalDate expiry) {
        this.id = id;
        this.name = name;
        this.company = company;
        this.category = category;
        this.strength = strength;
        this.price = price;
        this.quantity = quantity;
        this.expiry = expiry;
    }

    public StockStatus getStatus() {
        if (!expiry.isAfter(LocalDate.now())) {
            return StockStatus.EXPIRED;
        }
        if (quantity == 0) {
            return StockStatus.OUT;
        }
        if (quantity <= LOW_STOCK_LIMIT) {
            return StockStatus.LOW;
        }
        return StockStatus.OK;
    }

    /** Can this medicine be sold right now? */
    public boolean isSellable() {
        StockStatus s = getStatus();
        return s == StockStatus.OK || s == StockStatus.LOW;
    }

    /** One line in medicines.txt */
    public String toFileLine() {
        return id + "," + name + "," + company + "," + category.name() + "," + strength + ","
                + price + "," + quantity + "," + expiry;
    }

    public static Medicine fromFileLine(String line) {
        String[] p = line.split(",");
        return new Medicine(Integer.parseInt(p[0]), p[1], p[2], Category.valueOf(p[3]), p[4],
                Double.parseDouble(p[5]), Integer.parseInt(p[6]), LocalDate.parse(p[7]));
    }

    @Override
    public Integer getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public String getStrength() { return strength; }
    public void setStrength(String strength) { this.strength = strength; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public LocalDate getExpiry() { return expiry; }
    public void setExpiry(LocalDate expiry) { this.expiry = expiry; }

    @Override
    public String toString() {
        return name + " " + strength;
    }
}

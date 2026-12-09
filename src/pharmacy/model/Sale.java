package pharmacy.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** One completed sale (invoice) with its items. */
public class Sale implements Identifiable<Integer> {

    /** One line of the invoice. Name and price are copied so old receipts never change. */
    public static class Item {
        private final String name;
        private final double price;
        private final int quantity;

        public Item(String name, double price, int quantity) {
            this.name = name;
            this.price = price;
            this.quantity = quantity;
        }

        public String getName() { return name; }
        public double getPrice() { return price; }
        public int getQuantity() { return quantity; }

        public double getTotal() {
            return price * quantity;
        }
    }

    private final int invoiceNo;
    private final LocalDateTime time;
    private final String customer;
    private final String seller;
    private final PaymentMethod payment;
    private final String reference;
    private final List<Item> items = new ArrayList<>();

    public Sale(int invoiceNo, LocalDateTime time, String customer, String seller,
                PaymentMethod payment, String reference) {
        this.invoiceNo = invoiceNo;
        this.time = time;
        this.customer = customer;
        this.seller = seller;
        this.payment = payment;
        this.reference = reference;
    }

    public void addItem(Item item) {
        items.add(item);
    }

    public double getTotal() {
        double sum = 0;
        for (Item i : items) {
            sum += i.getTotal();
        }
        return sum;
    }

    /**
     * One line in sales.txt, e.g.
     * {@code 3,2026-12-08T10:15,Karim,admin,CASH,500|Napa 500 mg:1.2:10|Seclo 20 mg:6.0:2}
     */
    public String toFileLine() {
        StringBuilder sb = new StringBuilder();
        sb.append(invoiceNo).append(',').append(time).append(',').append(customer).append(',')
                .append(seller).append(',').append(payment.name()).append(',').append(reference);
        for (Item i : items) {
            sb.append('|').append(i.getName()).append(':').append(i.getPrice()).append(':').append(i.getQuantity());
        }
        return sb.toString();
    }

    public static Sale fromFileLine(String line) {
        String[] parts = line.split("\\|");
        String[] p = parts[0].split(",", -1);
        Sale s = new Sale(Integer.parseInt(p[0]), LocalDateTime.parse(p[1]), p[2], p[3],
                PaymentMethod.valueOf(p[4]), p[5]);
        for (int k = 1; k < parts.length; k++) {
            String[] f = parts[k].split(":");
            s.addItem(new Item(f[0], Double.parseDouble(f[1]), Integer.parseInt(f[2])));
        }
        return s;
    }

    @Override
    public Integer getId() { return invoiceNo; }
    public int getInvoiceNo() { return invoiceNo; }
    public LocalDateTime getTime() { return time; }
    public String getCustomer() { return customer; }
    public String getSeller() { return seller; }
    public PaymentMethod getPayment() { return payment; }
    public String getReference() { return reference; }
    public List<Item> getItems() { return items; }
}

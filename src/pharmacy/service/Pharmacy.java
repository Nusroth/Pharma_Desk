package pharmacy.service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import pharmacy.data.FileStore;
import pharmacy.model.Category;
import pharmacy.model.Medicine;
import pharmacy.model.PaymentMethod;
import pharmacy.model.Role;
import pharmacy.model.Sale;
import pharmacy.model.StockStatus;
import pharmacy.model.User;

/**
 * All the rules of the pharmacy in one place: login, medicines, selling and receipts.
 * The screens only call methods of this class.
 */
public class Pharmacy {

    private final File dataDir;
    private final FileStore<Medicine, Integer> medicines;
    private final FileStore<User, String> users;
    private final FileStore<Sale, Integer> sales;

    public Pharmacy(File dataDir) {
        this.dataDir = dataDir;
        medicines = new FileStore<>(new File(dataDir, "medicines.txt"), Medicine::fromFileLine, Medicine::toFileLine);
        users = new FileStore<>(new File(dataDir, "users.txt"), User::fromFileLine, User::toFileLine);
        sales = new FileStore<>(new File(dataDir, "sales.txt"), Sale::fromFileLine, Sale::toFileLine);
    }

    /** Loads all files. On the very first run it creates two users and some medicines. */
    public void open() throws IOException {
        medicines.load();
        users.load();
        sales.load();
        if (users.size() == 0) {
            users.add(new User("admin", hash("admin123"), Role.ADMIN));
            users.add(new User("pharmacist", hash("pharma123"), Role.PHARMACIST));
            users.save();
        }
        if (medicines.size() == 0) {
            addSampleMedicines();
            medicines.save();
        }
    }

    public File getDataDir() {
        return dataDir;
    }

    // ------------------------------------------------------------------ login

    public User login(String username, String password) throws PharmacyException {
        if (username.trim().isEmpty() || password.isEmpty()) {
            throw new PharmacyException("Please enter username and password.");
        }
        User u = users.findById(username.trim().toLowerCase());
        if (u == null || !u.getPasswordHash().equals(hash(password))) {
            throw new PharmacyException("Wrong username or password.");
        }
        return u;
    }

    /** SHA-256 hash of a password, as 64 hex characters. */
    public static String hash(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    // -------------------------------------------------------------- medicines

    public List<Medicine> getMedicines() {
        List<Medicine> list = medicines.getAll();
        list.sort(Comparator.comparing(Medicine::getName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public Medicine getMedicine(int id) {
        return medicines.findById(id);
    }

    /** Medicines whose name or company contains the text, in the category (null = all). */
    public List<Medicine> search(String text, Category category) {
        final String t = text.trim().toLowerCase();
        return FileStore.filter(getMedicines(), m ->
                (m.getName().toLowerCase().contains(t) || m.getCompany().toLowerCase().contains(t))
                        && (category == null || m.getCategory() == category));
    }

    /** Only medicines that are in stock and not expired. */
    public List<Medicine> searchSellable(String text, Category category) {
        return FileStore.filter(search(text, category), Medicine::isSellable);
    }

    /** Medicines that are low, out of stock or expired. */
    public List<Medicine> getProblems() {
        return FileStore.filter(getMedicines(), m -> m.getStatus() != StockStatus.OK);
    }

    public synchronized Medicine addMedicine(Medicine m) throws PharmacyException, IOException {
        validate(m);
        int maxId = 0;
        for (Medicine x : medicines.getAll()) {
            maxId = Math.max(maxId, x.getId());
        }
        m.setId(maxId + 1);
        medicines.add(m);
        medicines.save();
        return m;
    }

    public synchronized void updateMedicine(Medicine changed) throws PharmacyException, IOException {
        Medicine m = medicines.findById(changed.getId());
        if (m == null) {
            throw new PharmacyException("This medicine no longer exists.");
        }
        validate(changed);
        m.setName(changed.getName());
        m.setCompany(changed.getCompany());
        m.setCategory(changed.getCategory());
        m.setStrength(changed.getStrength());
        m.setPrice(changed.getPrice());
        m.setQuantity(changed.getQuantity());
        m.setExpiry(changed.getExpiry());
        medicines.save();
    }

    public synchronized void deleteMedicine(int id) throws PharmacyException, IOException {
        if (!medicines.remove(id)) {
            throw new PharmacyException("This medicine no longer exists.");
        }
        medicines.save();
    }

    private void validate(Medicine m) throws PharmacyException {
        checkText(m.getName(), "Name");
        checkText(m.getCompany(), "Company");
        checkText(m.getStrength(), "Strength");
        if (m.getCategory() == null) {
            throw new PharmacyException("Please choose a category.");
        }
        if (m.getPrice() <= 0) {
            throw new PharmacyException("Price must be more than 0.");
        }
        if (m.getQuantity() < 0) {
            throw new PharmacyException("Quantity cannot be negative.");
        }
        if (m.getExpiry() == null) {
            throw new PharmacyException("Please enter the expiry date.");
        }
    }

    /** Text must not be empty and must not contain the characters used to separate fields in the files. */
    private static void checkText(String value, String field) throws PharmacyException {
        if (value == null || value.trim().isEmpty()) {
            throw new PharmacyException(field + " cannot be empty.");
        }
        if (value.contains(",") || value.contains("|") || value.contains(":")) {
            throw new PharmacyException(field + " cannot contain , | or :");
        }
    }

    // ---------------------------------------------------------------- selling

    /**
     * Sells the medicines in the cart. Synchronized, so two sales at the same time can never
     * sell the same last pieces twice.
     *
     * @param cart medicine id mapped to quantity
     */
    public synchronized Sale sell(Map<Integer, Integer> cart, String customer, PaymentMethod payment,
                                  String reference, User seller) throws PharmacyException, IOException {
        if (cart.isEmpty()) {
            throw new PharmacyException("The cart is empty.");
        }
        if (customer.contains(",") || customer.contains("|") || customer.contains(":")) {
            throw new PharmacyException("Customer name cannot contain , | or :");
        }

        // First check everything, then change stock, so a failed sale changes nothing.
        double total = 0;
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
            Medicine m = medicines.findById(e.getKey());
            if (m == null) {
                throw new PharmacyException("A medicine in the cart was deleted.");
            }
            if (!m.isSellable()) {
                throw new PharmacyException(m + " is " + m.getStatus().toString().toLowerCase() + ".");
            }
            if (e.getValue() <= 0) {
                throw new PharmacyException("Quantity must be at least 1.");
            }
            if (e.getValue() > m.getQuantity()) {
                throw new PharmacyException("Only " + m.getQuantity() + " of " + m + " left in stock.");
            }
            total += m.getPrice() * e.getValue();
        }
        String ref = checkPayment(payment, reference, total);

        int invoiceNo = 1;
        for (Sale s : sales.getAll()) {
            invoiceNo = Math.max(invoiceNo, s.getInvoiceNo() + 1);
        }
        Sale sale = new Sale(invoiceNo, LocalDateTime.now().withNano(0),
                customer.trim().isEmpty() ? "Walk-in" : customer.trim(), seller.getUsername(), payment, ref);
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
            Medicine m = medicines.findById(e.getKey());
            m.setQuantity(m.getQuantity() - e.getValue());
            sale.addItem(new Sale.Item(m.toString(), m.getPrice(), e.getValue()));
        }
        sales.add(sale);
        medicines.save();
        sales.save();
        writeReceipt(sale);
        return sale;
    }

    /** Checks the extra payment detail; each method needs something different. */
    public static String checkPayment(PaymentMethod payment, String reference, double total) throws PharmacyException {
        String ref = reference.trim();
        switch (payment) {
            case CASH:
                if (ref.isEmpty()) {
                    return String.format(Locale.US, "%.2f", total); // exact amount
                }
                double cash;
                try {
                    cash = Double.parseDouble(ref);
                } catch (NumberFormatException e) {
                    throw new PharmacyException("Cash received must be a number.");
                }
                if (cash < total) {
                    throw new PharmacyException(String.format(Locale.US, "Cash received is less than the total (Tk %.2f).", total));
                }
                return String.format(Locale.US, "%.2f", cash);
            case BKASH:
            case NAGAD:
                if (!ref.matches("01[3-9][0-9]{8}")) {
                    throw new PharmacyException("Enter an 11-digit mobile number like 01712345678.");
                }
                return ref;
            case CARD:
                if (!ref.matches("[0-9]{4}")) {
                    throw new PharmacyException("Enter the last 4 digits of the card.");
                }
                return ref;
            default:
                throw new PharmacyException("Choose a payment method.");
        }
    }

    /** All sales, newest first. */
    public List<Sale> getSales() {
        List<Sale> list = sales.getAll();
        list.sort(Comparator.comparing(Sale::getInvoiceNo).reversed());
        return list;
    }

    public double getTodayTotal() {
        double sum = 0;
        for (Sale s : sales.getAll()) {
            if (s.getTime().toLocalDate().equals(LocalDate.now())) {
                sum += s.getTotal();
            }
        }
        return sum;
    }

    // --------------------------------------------------------------- receipts

    public File receiptFile(Sale sale) {
        return new File(new File(dataDir, "receipts"), "invoice-" + sale.getInvoiceNo() + ".txt");
    }

    public String receiptText(Sale s) {
        StringBuilder r = new StringBuilder();
        String line = "----------------------------------------\n";
        r.append("               PHARMADESK\n");
        r.append("       Pharmacy Management System\n");
        r.append(line);
        r.append("Invoice : ").append(s.getInvoiceNo()).append('\n');
        r.append("Date    : ").append(s.getTime().format(DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a"))).append('\n');
        r.append("Customer: ").append(s.getCustomer()).append('\n');
        r.append("Seller  : ").append(s.getSeller()).append('\n');
        r.append(line);
        r.append(String.format("%-22s %4s %12s%n", "Item", "Qty", "Amount"));
        for (Sale.Item i : s.getItems()) {
            String name = i.getName().length() > 22 ? i.getName().substring(0, 22) : i.getName();
            r.append(String.format("%-22s %4d %12.2f%n", name, i.getQuantity(), i.getTotal()));
        }
        r.append(line);
        r.append(String.format("%-27s %12.2f%n", "TOTAL (Tk)", s.getTotal()));
        r.append(String.format("%-27s %12s%n", "Paid by", s.getPayment()));
        switch (s.getPayment()) {
            case CASH:
                double cash = Double.parseDouble(s.getReference());
                r.append(String.format("%-27s %12.2f%n", "Cash received", cash));
                r.append(String.format("%-27s %12.2f%n", "Change", cash - s.getTotal()));
                break;
            case BKASH:
            case NAGAD:
                r.append(String.format("%-27s %12s%n", "Number", s.getReference()));
                break;
            case CARD:
                r.append(String.format("%-27s %12s%n", "Card", "**** " + s.getReference()));
                break;
            default:
                break;
        }
        r.append(line);
        r.append("        Thank you. Get well soon!\n");
        return r.toString();
    }

    private void writeReceipt(Sale sale) throws IOException {
        File f = receiptFile(sale);
        f.getParentFile().mkdirs();
        try (PrintWriter out = new PrintWriter(new FileWriter(f))) {
            out.print(receiptText(sale));
        }
    }

    // ------------------------------------------------------------ sample data

    private void addSampleMedicines() {
        LocalDate now = LocalDate.now();
        Object[][] list = {
                {"Ace", "Square", Category.HEADACHE, "500 mg", 1.20, 300, now.plusYears(2)},
                {"Napa Extra", "Beximco", Category.HEADACHE, "500 mg", 2.50, 150, now.plusYears(1)},
                {"Tufnil", "Eskayef", Category.HEADACHE, "200 mg", 6.00, 15, now.plusMonths(10)},
                {"Napa", "Beximco", Category.FEVER, "500 mg", 1.20, 400, now.plusYears(2)},
                {"Fast", "Acme", Category.FEVER, "500 mg", 1.00, 0, now.plusYears(1)},
                {"Alatrol", "Square", Category.ALLERGY, "10 mg", 3.00, 200, now.plusYears(1)},
                {"Fexo", "Square", Category.ALLERGY, "120 mg", 8.00, 90, now.plusMonths(14)},
                {"Seclo", "Square", Category.GASTRIC, "20 mg", 6.00, 250, now.plusYears(2)},
                {"Sergel", "Healthcare", Category.GASTRIC, "20 mg", 7.00, 120, now.plusMonths(18)},
                {"Tusca Plus", "Beximco", Category.COLD_COUGH, "100 ml", 85.00, 12, now.plusMonths(8)},
                {"Comet", "Square", Category.DIABETES, "500 mg", 4.00, 180, now.plusYears(1)},
                {"Bisocor", "Square", Category.HEART, "2.5 mg", 7.00, 100, now.plusYears(1)},
                {"Osartil", "Incepta", Category.HEART, "50 mg", 12.00, 40, now.minusDays(10)},
                {"Zimax", "Square", Category.ANTIBIOTIC, "500 mg", 35.00, 60, now.plusMonths(11)},
                {"Intracef", "Beximco", Category.ANTIBIOTIC, "500 mg", 30.00, 45, now.plusMonths(9)},
                {"D-Rise", "Beximco", Category.VITAMIN, "2000 IU", 9.00, 160, now.plusYears(2)},
        };
        int id = 1;
        for (Object[] r : list) {
            medicines.add(new Medicine(id++, (String) r[0], (String) r[1], (Category) r[2], (String) r[3],
                    (Double) r[4], (Integer) r[5], (LocalDate) r[6]));
        }
    }
}

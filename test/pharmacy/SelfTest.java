package pharmacy;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import pharmacy.data.FileStore;
import pharmacy.model.Category;
import pharmacy.model.Medicine;
import pharmacy.model.PaymentMethod;
import pharmacy.model.Role;
import pharmacy.model.Sale;
import pharmacy.model.StockStatus;
import pharmacy.model.User;
import pharmacy.service.Pharmacy;
import pharmacy.service.PharmacyException;
import pharmacy.service.StockAlertThread;

/**
 * Tests every feature without opening a window.
 * In NetBeans: right-click this file and choose "Run File".
 */
public class SelfTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("pharmacy-test").toFile();
        Pharmacy p = new Pharmacy(dir);
        p.open();

        System.out.println("Login");
        User admin = p.login("admin", "admin123");
        check(admin.getRole() == Role.ADMIN, "admin can log in");
        check(p.login("pharmacist", "pharma123").getRole() == Role.PHARMACIST, "pharmacist can log in");
        check(fails(() -> p.login("admin", "wrong")), "wrong password is refused");
        check(fails(() -> p.login("", "")), "empty login is refused");
        check(!new String(Files.readAllBytes(new File(dir, "users.txt").toPath())).contains("admin123"),
                "password is not saved as plain text");
        check(Role.ADMIN.canEditMedicines() && !Role.PHARMACIST.canEditMedicines(), "only admin can edit medicines");

        System.out.println("Medicines");
        check(p.getMedicines().size() == 16, "16 sample medicines are created");
        check(find(p, "Osartil").getStatus() == StockStatus.EXPIRED, "Osartil is expired");
        check(find(p, "Fast").getStatus() == StockStatus.OUT, "Fast is out of stock");
        check(find(p, "Tufnil").getStatus() == StockStatus.LOW, "Tufnil is low stock");
        check(p.search("square", null).size() == 7, "search by company finds 7 Square medicines");
        check(p.search("", Category.ALLERGY).size() == 2, "category filter works");
        check(p.searchSellable("", Category.HEART).size() == 1, "expired medicine is not for sale");
        check(p.getProblems().size() == 4, "4 medicines need attention");

        LocalDate nextYear = LocalDate.now().plusYears(1);
        Medicine monas = p.addMedicine(new Medicine(0, "Monas", "Acme", Category.ALLERGY, "10 mg", 15, 50, nextYear));
        check(monas.getId() == 17, "new medicine gets the next ID");
        check(fails(() -> p.addMedicine(new Medicine(0, "", "Acme", Category.FEVER, "1 mg", 1, 1, nextYear))),
                "empty name is refused");
        check(fails(() -> p.addMedicine(new Medicine(0, "A,B", "Acme", Category.FEVER, "1 mg", 1, 1, nextYear))),
                "comma in name is refused");
        check(fails(() -> p.addMedicine(new Medicine(0, "X", "Acme", Category.FEVER, "1 mg", 0, 1, nextYear))),
                "price 0 is refused");
        monas.setQuantity(80);
        p.updateMedicine(new Medicine(monas.getId(), "Monas", "Acme", Category.ALLERGY, "10 mg", 16, 80, nextYear));
        check(p.getMedicine(monas.getId()).getPrice() == 16, "update changes the price");
        p.deleteMedicine(monas.getId());
        check(p.getMedicine(monas.getId()) == null, "delete removes the medicine");
        check(fails(() -> p.deleteMedicine(999)), "deleting a missing medicine is refused");

        System.out.println("Selling");
        Medicine napa = find(p, "Napa");
        Medicine seclo = find(p, "Seclo");
        int napaBefore = napa.getQuantity();
        Map<Integer, Integer> cart = new LinkedHashMap<>();
        cart.put(napa.getId(), 10);
        cart.put(seclo.getId(), 2);
        Sale s1 = p.sell(cart, "Karim", PaymentMethod.CASH, "50", admin);
        check(Math.abs(s1.getTotal() - 24.0) < 0.001, "total is 10 x 1.20 + 2 x 6.00 = 24.00");
        check(napa.getQuantity() == napaBefore - 10, "stock goes down after the sale");
        check(s1.getInvoiceNo() == 1, "first invoice number is 1");
        check(p.receiptFile(s1).exists(), "receipt file is saved");
        check(p.receiptText(s1).contains("26.00"), "receipt shows change of 26.00");

        Map<Integer, Integer> one = new LinkedHashMap<>();
        one.put(napa.getId(), 1);
        Sale s2 = p.sell(one, "", PaymentMethod.BKASH, "01812345678", admin);
        check(s2.getInvoiceNo() == 2 && s2.getCustomer().equals("Walk-in"), "second sale, blank customer is Walk-in");
        check(fails(() -> p.sell(one, "", PaymentMethod.BKASH, "12345", admin)), "bad bKash number is refused");
        check(fails(() -> p.sell(one, "", PaymentMethod.CARD, "12a4", admin)), "bad card digits are refused");
        check(fails(() -> p.sell(one, "", PaymentMethod.CASH, "0.5", admin)), "too little cash is refused");
        check(fails(() -> p.sell(new LinkedHashMap<>(), "", PaymentMethod.CASH, "", admin)), "empty cart is refused");
        Map<Integer, Integer> expired = new LinkedHashMap<>();
        expired.put(find(p, "Osartil").getId(), 1);
        check(fails(() -> p.sell(expired, "", PaymentMethod.CASH, "", admin)), "expired medicine cannot be sold");
        Medicine tusca = find(p, "Tusca Plus");
        Map<Integer, Integer> tooMany = new LinkedHashMap<>();
        tooMany.put(napa.getId(), 1);
        tooMany.put(tusca.getId(), 99);
        int napaNow = napa.getQuantity();
        check(fails(() -> p.sell(tooMany, "", PaymentMethod.CASH, "", admin)), "selling more than stock is refused");
        check(napa.getQuantity() == napaNow && tusca.getQuantity() == 12, "a refused sale changes nothing");
        check(PaymentMethod.CARD.referenceLabel().contains("4 digits"), "each payment method has its own label");

        System.out.println("Threads");
        final Medicine zimax = find(p, "Zimax");
        final int stock = zimax.getQuantity(); // 60
        final CountDownLatch start = new CountDownLatch(1);
        final CountDownLatch done = new CountDownLatch(6);
        final AtomicInteger ok = new AtomicInteger();
        for (int i = 0; i < 6; i++) {
            new Thread(() -> {
                try {
                    start.await();
                    Map<Integer, Integer> c = new LinkedHashMap<>();
                    c.put(zimax.getId(), stock / 4);
                    p.sell(c, "", PaymentMethod.CARD, "4242", admin);
                    ok.incrementAndGet();
                } catch (PharmacyException expectedForLateThreads) {
                    // not enough left
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    done.countDown();
                }
            }).start();
        }
        start.countDown();
        done.await();
        check(ok.get() == 4, "6 sales at the same time: exactly 4 succeed (" + ok.get() + ")");
        check(zimax.getQuantity() == 0, "stock never goes below zero");

        final AtomicReference<String> message = new AtomicReference<>();
        final CountDownLatch heard = new CountDownLatch(1);
        StockAlertThread alert = new StockAlertThread(p, m -> {
            message.set(m);
            heard.countDown();
        }, 1000);
        alert.start();
        heard.await();
        alert.interrupt();
        check(message.get().contains("2 out of stock") && message.get().contains("1 expired"),
                "stock alert thread reports: " + message.get());

        System.out.println("Files and generics");
        List<String> words = FileStore.filter(Arrays.asList("Napa", "Ace", "Nexum"), w -> w.startsWith("N"));
        check(words.size() == 2, "generic filter works with Strings too");
        Sale copy = Sale.fromFileLine(s1.toFileLine());
        check(copy.getItems().size() == 2 && Math.abs(copy.getTotal() - 24.0) < 0.001, "sale survives file round trip");

        Pharmacy again = new Pharmacy(dir);
        again.open();
        check(again.getMedicines().size() == 16, "medicines are read back from the file");
        check(find(again, "Napa").getQuantity() == napa.getQuantity(), "stock numbers are saved");
        check(again.getSales().size() == 6, "6 sales are read back (2 + 4)");
        check(again.getSales().get(0).getInvoiceNo() == 6, "newest sale is first");
        check(again.getTodayTotal() > 0, "today's total is counted");

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    private interface Action {
        void run() throws Exception;
    }

    private static boolean fails(Action a) {
        try {
            a.run();
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    private static Medicine find(Pharmacy p, String name) {
        for (Medicine m : p.getMedicines()) {
            if (m.getName().equals(name)) {
                return m;
            }
        }
        throw new IllegalStateException(name);
    }

    private static void check(boolean ok, String what) {
        if (ok) {
            passed++;
            System.out.println("  ok    " + what);
        } else {
            failed++;
            System.out.println("  FAIL  " + what);
        }
    }
}

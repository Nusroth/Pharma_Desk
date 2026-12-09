package pharmacy.service;

import java.util.List;
import java.util.function.Consumer;

import pharmacy.model.Medicine;
import pharmacy.model.StockStatus;

/**
 * Background thread that checks the stock every few seconds and reports how many medicines
 * are low, out of stock or expired. The message is passed to the screen through {@code listener}.
 */
public class StockAlertThread extends Thread {

    private final Pharmacy pharmacy;
    private final Consumer<String> listener;
    private final long intervalMillis;

    public StockAlertThread(Pharmacy pharmacy, Consumer<String> listener, long intervalMillis) {
        super("stock-alert");
        this.pharmacy = pharmacy;
        this.listener = listener;
        this.intervalMillis = intervalMillis;
        setDaemon(true); // stops automatically when the program closes
    }

    @Override
    public void run() {
        while (!isInterrupted()) {
            listener.accept(buildMessage(pharmacy.getProblems()));
            try {
                Thread.sleep(intervalMillis);
            } catch (InterruptedException e) {
                return; // logged out
            }
        }
    }

    /** e.g. "Stock alert: 2 low, 1 out of stock, 1 expired" */
    public static String buildMessage(List<Medicine> problems) {
        int low = 0;
        int out = 0;
        int expired = 0;
        for (Medicine m : problems) {
            StockStatus s = m.getStatus();
            switch (s) {
                case LOW:
                    low++;
                    break;
                case OUT:
                    out++;
                    break;
                case EXPIRED:
                    expired++;
                    break;
                default:
                    break;
            }
        }
        if (low + out + expired == 0) {
            return "All medicines are in stock.";
        }
        return "Stock alert: " + low + " low, " + out + " out of stock, " + expired + " expired";
    }
}

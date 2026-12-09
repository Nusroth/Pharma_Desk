package pharmacy.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

import pharmacy.model.Medicine;
import pharmacy.model.User;
import pharmacy.service.Pharmacy;
import pharmacy.service.StockAlertThread;

/** Main window after login: a header, four tabs and a status bar. */
public class MainFrame extends JFrame {

    // Tab numbers, used with switch when a tab is opened.
    static final int MEDICINES = 0;
    static final int SELL = 1;
    static final int SYMPTOM = 2;
    static final int HISTORY = 3;

    private final Pharmacy pharmacy;
    private final User user;
    private final JTabbedPane tabs = new JTabbedPane();
    private final MedicinePanel medicinePanel;
    private final SellPanel sellPanel;
    private final SymptomPanel symptomPanel;
    private final HistoryPanel historyPanel;
    private final JLabel status = new JLabel(" ");
    private final ClockThread clock;
    private final StockAlertThread stockAlert;

    public MainFrame(Pharmacy pharmacy, User user) {
        super("PharmaDesk - Pharmacy Management System");
        this.pharmacy = pharmacy;
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        medicinePanel = new MedicinePanel(this);
        sellPanel = new SellPanel(this);
        symptomPanel = new SymptomPanel(this);
        historyPanel = new HistoryPanel(this);
        tabs.addTab("  Medicines  ", medicinePanel);
        tabs.addTab("  Sell  ", sellPanel);
        tabs.addTab("  Find by Symptom  ", symptomPanel);
        tabs.addTab("  Sales History  ", historyPanel);
        tabs.setFont(Style.font(Font.BOLD, 13));
        tabs.addChangeListener(e -> refreshTab(tabs.getSelectedIndex()));

        // Header
        JLabel title = new JLabel("PharmaDesk");
        title.setFont(Style.font(Font.BOLD, 20));
        title.setForeground(Style.ACCENT);
        JLabel clockLabel = new JLabel();
        clockLabel.setFont(Style.font(Font.BOLD, 13));
        JLabel who = new JLabel("Logged in as " + user.getUsername() + " (" + user.getRole() + ")");
        who.setForeground(Style.MUTED);
        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> logout());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        right.add(who);
        right.add(clockLabel);
        right.add(logout);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Style.PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Style.BORDER),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        JLabel subtitle = new JLabel("   Pharmacy Management System");
        subtitle.setForeground(Style.MUTED);
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        brand.setOpaque(false);
        brand.add(title);
        brand.add(subtitle);
        header.add(brand, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);

        // Status bar at the bottom, filled in by the stock alert thread
        status.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        status.setOpaque(true);
        status.setBackground(Style.PANEL);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Style.BACKGROUND);
        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Style.BACKGROUND);
        center.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        center.add(tabs, BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(status, BorderLayout.SOUTH);
        setContentPane(root);
        setSize(1150, 720);
        setLocationRelativeTo(null);

        clock = new ClockThread(clockLabel);
        clock.start();
        stockAlert = new StockAlertThread(pharmacy, this::showStatus, 10_000);
        stockAlert.start();
        refreshTab(MEDICINES);
    }

    Pharmacy pharmacy() {
        return pharmacy;
    }

    User user() {
        return user;
    }

    /** Called from the stock alert thread, so it moves to the Swing thread first. */
    private void showStatus(String message) {
        SwingUtilities.invokeLater(() -> {
            status.setText(message);
            boolean ok = message.startsWith("All");
            status.setForeground(ok ? Style.GREEN : Style.ORANGE);
            status.setBackground(ok ? Style.PANEL : Style.WARNING_BG);
        });
    }

    /** Reloads the data of the tab that was just opened. */
    void refreshTab(int index) {
        switch (index) {
            case MEDICINES:
                medicinePanel.refresh();
                break;
            case SELL:
                sellPanel.refresh();
                break;
            case SYMPTOM:
                symptomPanel.refresh();
                break;
            case HISTORY:
                historyPanel.refresh();
                break;
            default:
                break;
        }
        showStatus(StockAlertThread.buildMessage(pharmacy.getProblems()));
    }

    /** Used by the symptom tab: put a medicine in the cart and open the Sell tab. */
    void addToCart(Medicine m, int quantity) {
        sellPanel.addToCart(m, quantity);
        tabs.setSelectedIndex(SELL);
    }

    private void logout() {
        clock.interrupt();
        stockAlert.interrupt();
        dispose();
        new LoginFrame(pharmacy).setVisible(true);
    }
}

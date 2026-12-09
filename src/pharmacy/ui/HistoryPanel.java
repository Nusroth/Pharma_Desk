package pharmacy.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import pharmacy.model.Sale;
import pharmacy.service.Pharmacy;

/** All sales, newest first, with the receipt of any sale. */
public class HistoryPanel extends JPanel {

    private final Pharmacy pharmacy;
    private final DefaultTableModel model = Style.readOnlyModel(
            "Invoice", "Date & Time", "Customer", "Items", "Payment", "Seller", "Total (Tk)");
    private final JTable table = Style.table(model);
    private final JLabel summary = new JLabel();

    public HistoryPanel(MainFrame frame) {
        super(new BorderLayout(0, 8));
        this.pharmacy = frame.pharmacy();
        setBackground(Style.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 4, 4, 4));

        summary.setFont(Style.font(Font.BOLD, 14));
        summary.setForeground(Style.ACCENT);
        JButton view = Style.primaryButton("View Receipt");
        view.addActionListener(e -> viewReceipt());
        JButton reload = new JButton("Refresh");
        reload.addActionListener(e -> refresh());
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(summary, BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(reload);
        buttons.add(view);
        top.add(buttons, BorderLayout.EAST);

        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Style.PANEL);
        card.setBorder(Style.card());
        card.add(top, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    public void refresh() {
        Style.clearRows(table, model);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a");
        for (Sale s : pharmacy.getSales()) {
            model.addRow(new Object[]{s.getInvoiceNo(), s.getTime().format(f), s.getCustomer(), s.getItems().size(),
                    s.getPayment(), s.getSeller(), String.format("%.2f", s.getTotal())});
        }
        summary.setText(String.format("Total sales: %d     Today's sales: Tk %.2f",
                model.getRowCount(), pharmacy.getTodayTotal()));
    }

    private void viewReceipt() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a sale first.");
            return;
        }
        int invoice = (Integer) model.getValueAt(table.convertRowIndexToModel(row), 0);
        for (Sale s : pharmacy.getSales()) {
            if (s.getInvoiceNo() == invoice) {
                SellPanel.showReceipt(this, pharmacy, s);
            }
        }
    }
}

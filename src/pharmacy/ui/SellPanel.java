package pharmacy.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import pharmacy.model.Medicine;
import pharmacy.model.PaymentMethod;
import pharmacy.model.Sale;
import pharmacy.service.Pharmacy;
import pharmacy.service.PharmacyException;

/** Sell medicines: choose them on the left, the cart and payment are on the right. */
public class SellPanel extends JPanel {

    private final MainFrame frame;
    private final Pharmacy pharmacy;

    private final JTextField search = new JTextField(16);
    private final DefaultTableModel stockModel = Style.readOnlyModel("ID", "Medicine", "Price (Tk)", "In stock");
    private final JTable stockTable = Style.table(stockModel);
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));

    /** Medicine id mapped to quantity, in the order they were added. */
    private final Map<Integer, Integer> cart = new LinkedHashMap<>();
    private final DefaultTableModel cartModel = Style.readOnlyModel("ID", "Medicine", "Price", "Qty", "Total");
    private final JTable cartTable = Style.table(cartModel);
    private final JTextField customer = new JTextField();
    private final JComboBox<PaymentMethod> payment = new JComboBox<>(PaymentMethod.values());
    private final JLabel referenceLabel = new JLabel();
    private final JTextField reference = new JTextField();
    private final JLabel total = new JLabel("Total: Tk 0.00");
    private final JLabel warning = new JLabel(" ");

    public SellPanel(MainFrame frame) {
        super(new GridLayout(1, 2, 12, 0));
        this.frame = frame;
        this.pharmacy = frame.pharmacy();
        setBackground(Style.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 4, 4, 4));
        add(buildStockSide());
        add(buildCartSide());
    }

    private JPanel buildStockSide() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(new JLabel("Search medicine:"));
        top.add(search);
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }
        });

        stockTable.getColumnModel().getColumn(0).setPreferredWidth(30);
        stockTable.getColumnModel().getColumn(1).setPreferredWidth(170);

        JButton add = Style.primaryButton("Add to Cart");
        add.addActionListener(e -> addSelected());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bottom.setOpaque(false);
        bottom.add(new JLabel("Quantity:"));
        bottom.add(quantity);
        bottom.add(add);

        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Style.PANEL);
        p.setBorder(Style.card());
        JPanel head = new JPanel(new BorderLayout(0, 8));
        head.setOpaque(false);
        head.add(Style.title("Available Medicines"), BorderLayout.NORTH);
        head.add(top, BorderLayout.SOUTH);
        p.add(head, BorderLayout.NORTH);
        p.add(new JScrollPane(stockTable), BorderLayout.CENTER);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildCartSide() {
        cartTable.getColumnModel().getColumn(0).setPreferredWidth(30);
        cartTable.getColumnModel().getColumn(1).setPreferredWidth(160);
        JButton remove = new JButton("Remove Selected");
        remove.addActionListener(e -> removeSelected());
        JButton clear = new JButton("Clear Cart");
        clear.addActionListener(e -> {
            cart.clear();
            updateCart();
        });
        JPanel cartButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cartButtons.setOpaque(false);
        cartButtons.add(remove);
        cartButtons.add(clear);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.setOpaque(false);
        form.add(new JLabel("Customer name:"));
        form.add(customer);
        form.add(new JLabel("Payment method:"));
        form.add(payment);
        form.add(referenceLabel);
        form.add(reference);
        payment.addActionListener(e -> {
            referenceLabel.setText(((PaymentMethod) payment.getSelectedItem()).referenceLabel());
            reference.setText("");
        });
        referenceLabel.setText(PaymentMethod.CASH.referenceLabel());

        total.setFont(Style.font(Font.BOLD, 18));
        total.setForeground(Style.ACCENT);
        warning.setForeground(Style.ORANGE);
        JButton sell = Style.primaryButton("Complete Sale");
        sell.addActionListener(e -> sell());

        JPanel bottomWrap = new JPanel(new BorderLayout(0, 8));
        bottomWrap.setOpaque(false);
        bottomWrap.add(cartButtons, BorderLayout.NORTH);
        bottomWrap.add(form, BorderLayout.CENTER);
        JPanel last = new JPanel(new GridLayout(0, 1, 0, 6));
        last.setOpaque(false);
        last.add(warning);
        last.add(total);
        last.add(sell);
        bottomWrap.add(last, BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Style.PANEL);
        p.setBorder(Style.card());
        p.add(Style.title("Cart"), BorderLayout.NORTH);
        p.add(new JScrollPane(cartTable), BorderLayout.CENTER);
        p.add(bottomWrap, BorderLayout.SOUTH);
        return p;
    }

    /** Reloads the list of medicines that can be sold. */
    public void refresh() {
        Style.clearRows(stockTable, stockModel);
        for (Medicine m : pharmacy.searchSellable(search.getText(), null)) {
            stockModel.addRow(new Object[]{m.getId(), m.toString(), String.format("%.2f", m.getPrice()), m.getQuantity()});
        }
        updateCart();
    }

    private void addSelected() {
        int row = stockTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a medicine first.");
            return;
        }
        int id = (Integer) stockModel.getValueAt(stockTable.convertRowIndexToModel(row), 0);
        addToCart(pharmacy.getMedicine(id), (Integer) quantity.getValue());
        quantity.setValue(1);
    }

    /** Adds to the cart; if the medicine is already there, the quantity is increased. */
    public void addToCart(Medicine m, int qty) {
        int alreadyInCart = cart.containsKey(m.getId()) ? cart.get(m.getId()) : 0;
        if (alreadyInCart + qty > m.getQuantity()) {
            JOptionPane.showMessageDialog(this, "Only " + m.getQuantity() + " of " + m + " in stock.");
            return;
        }
        cart.put(m.getId(), alreadyInCart + qty);
        updateCart();
    }

    private void removeSelected() {
        int row = cartTable.getSelectedRow();
        if (row >= 0) {
            cart.remove((Integer) cartModel.getValueAt(cartTable.convertRowIndexToModel(row), 0));
            updateCart();
        }
    }

    private void updateCart() {
        Style.clearRows(cartTable, cartModel);
        double sum = 0;
        StringBuilder rx = new StringBuilder();
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
            Medicine m = pharmacy.getMedicine(e.getKey());
            if (m == null) {
                continue;
            }
            double lineTotal = m.getPrice() * e.getValue();
            sum += lineTotal;
            cartModel.addRow(new Object[]{m.getId(), m.toString(), String.format("%.2f", m.getPrice()), e.getValue(),
                    String.format("%.2f", lineTotal)});
            if (m.getCategory().needsPrescription()) {
                rx.append(rx.length() == 0 ? "" : ", ").append(m.getName());
            }
        }
        total.setText(String.format("Total: Tk %.2f", sum));
        warning.setText(rx.length() == 0 ? " " : "Check prescription for: " + rx);
    }

    private void sell() {
        try {
            Sale sale = pharmacy.sell(cart, customer.getText(), (PaymentMethod) payment.getSelectedItem(),
                    reference.getText(), frame.user());
            cart.clear();
            customer.setText("");
            reference.setText("");
            refresh();
            showReceipt(this, pharmacy, sale);
        } catch (PharmacyException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot complete sale", JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Shows a receipt in a pop-up window. Also used by the history tab. */
    static void showReceipt(java.awt.Component parent, Pharmacy pharmacy, Sale sale) {
        JTextArea text = new JTextArea(pharmacy.receiptText(sale));
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        text.setEditable(false);
        text.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.add(new JScrollPane(text), BorderLayout.CENTER);
        p.add(new JLabel("Saved to: " + pharmacy.receiptFile(sale).getPath()), BorderLayout.SOUTH);
        p.setPreferredSize(new java.awt.Dimension(440, 420));
        JOptionPane.showMessageDialog(parent, p, "Receipt - Invoice " + sale.getInvoiceNo(), JOptionPane.PLAIN_MESSAGE);
    }
}

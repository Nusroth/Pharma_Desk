package pharmacy.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

import pharmacy.model.Category;
import pharmacy.model.Medicine;
import pharmacy.service.Pharmacy;

/** Choose the customer's problem (fever, allergy...) and see the medicines for it. */
public class SymptomPanel extends JPanel {

    private final MainFrame frame;
    private final Pharmacy pharmacy;
    private final JLabel heading = Style.title("");
    private final JLabel warning = new JLabel(" ");
    private final DefaultTableModel model = Style.readOnlyModel("ID", "Medicine", "Company", "Price (Tk)", "In stock");
    private final JTable table = Style.table(model);
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
    private Category selected = Category.HEADACHE;

    public SymptomPanel(MainFrame frame) {
        super(new BorderLayout(12, 0));
        this.frame = frame;
        this.pharmacy = frame.pharmacy();
        setBackground(Style.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 4, 4, 4));

        // One button for every category
        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 8));
        buttons.setOpaque(false);
        for (Category c : Category.values()) {
            JButton b = new JButton(c.label());
            b.setFont(Style.font(Font.BOLD, 14));
            b.addActionListener(e -> show(c));
            buttons.add(b);
        }
        JPanel left = new JPanel(new BorderLayout(0, 10));
        left.setBackground(Style.PANEL);
        left.setBorder(Style.card());
        left.add(Style.title("What is the problem?"), BorderLayout.NORTH);
        left.add(buttons, BorderLayout.CENTER);
        left.setPreferredSize(new java.awt.Dimension(240, 10));
        add(left, BorderLayout.WEST);

        table.getColumnModel().getColumn(0).setPreferredWidth(30);
        warning.setForeground(Style.ORANGE);
        JButton add = Style.primaryButton("Add to Cart");
        add.addActionListener(e -> addSelected());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bottom.setOpaque(false);
        bottom.add(new JLabel("Quantity:"));
        bottom.add(quantity);
        bottom.add(add);

        JPanel head = new JPanel(new BorderLayout(0, 4));
        head.setOpaque(false);
        head.add(heading, BorderLayout.NORTH);
        head.add(warning, BorderLayout.SOUTH);
        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.setBackground(Style.PANEL);
        right.setBorder(Style.card());
        right.add(head, BorderLayout.NORTH);
        right.add(new JScrollPane(table), BorderLayout.CENTER);
        right.add(bottom, BorderLayout.SOUTH);
        add(right, BorderLayout.CENTER);
    }

    public void refresh() {
        show(selected);
    }

    private void show(Category c) {
        selected = c;
        Style.clearRows(table, model);
        for (Medicine m : pharmacy.searchSellable("", c)) {
            model.addRow(new Object[]{m.getId(), m.toString(), m.getCompany(), String.format("%.2f", m.getPrice()),
                    m.getQuantity()});
        }
        heading.setText("Medicines for " + c.label() + " (" + model.getRowCount() + " available)");
        warning.setText(c.needsPrescription() ? "Sell only with a doctor's prescription." : " ");
    }

    private void addSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a medicine first.");
            return;
        }
        int id = (Integer) model.getValueAt(table.convertRowIndexToModel(row), 0);
        frame.addToCart(pharmacy.getMedicine(id), (Integer) quantity.getValue());
        quantity.setValue(1);
    }
}

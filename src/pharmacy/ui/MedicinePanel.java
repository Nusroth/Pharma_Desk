package pharmacy.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import pharmacy.model.Category;
import pharmacy.model.Medicine;
import pharmacy.model.StockStatus;
import pharmacy.service.Pharmacy;
import pharmacy.service.PharmacyException;

/** List of medicines with a form to add, update and delete them. */
public class MedicinePanel extends JPanel {

    private final MainFrame frame;
    private final Pharmacy pharmacy;

    private final JTextField search = new JTextField(18);
    private final JComboBox<Object> categoryFilter = new JComboBox<>();
    private final JCheckBox problemsOnly = new JCheckBox("Show only low / out / expired");
    private final DefaultTableModel model = Style.readOnlyModel(
            "ID", "Name", "Strength", "Company", "Category", "Price (Tk)", "Quantity", "Expiry", "Status");
    private final JTable table = Style.table(model);
    private final JLabel count = new JLabel();

    private final JTextField name = new JTextField();
    private final JTextField company = new JTextField();
    private final JComboBox<Category> category = new JComboBox<>(Category.values());
    private final JTextField strength = new JTextField();
    private final JTextField price = new JTextField();
    private final JTextField quantity = new JTextField();
    private final JTextField expiry = new JTextField();
    private int selectedId = -1;

    public MedicinePanel(MainFrame frame) {
        super(new BorderLayout(12, 0));
        this.frame = frame;
        this.pharmacy = frame.pharmacy();
        setBackground(Style.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 4, 4, 4));

        // ---- left: search bar and table
        categoryFilter.addItem("All categories");
        for (Category c : Category.values()) {
            categoryFilter.addItem(c);
        }
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setOpaque(false);
        searchBar.add(new JLabel("Search:"));
        searchBar.add(search);
        searchBar.add(categoryFilter);
        searchBar.add(problemsOnly);
        problemsOnly.setOpaque(false);

        table.getColumnModel().getColumn(0).setPreferredWidth(35);
        table.getColumnModel().getColumn(1).setPreferredWidth(110);
        Style.colourStatusColumn(table, 8);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillForm();
            }
        });

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.add(searchBar, BorderLayout.NORTH);
        left.add(new JScrollPane(table), BorderLayout.CENTER);
        count.setForeground(Style.MUTED);
        left.add(count, BorderLayout.SOUTH);
        add(left, BorderLayout.CENTER);

        // ---- right: the form
        add(buildForm(), BorderLayout.EAST);

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        categoryFilter.addActionListener(e -> refresh());
        problemsOnly.addActionListener(e -> refresh());
    }

    private JPanel buildForm() {
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 4));
        fields.setOpaque(false);
        addField(fields, "Name", name);
        addField(fields, "Company", company);
        addField(fields, "Category", category);
        addField(fields, "Strength (e.g. 500 mg)", strength);
        addField(fields, "Price per unit (Tk)", price);
        addField(fields, "Quantity in stock", quantity);
        addField(fields, "Expiry date (yyyy-mm-dd)", expiry);

        JButton add = Style.primaryButton("Add");
        JButton update = new JButton("Update");
        JButton delete = new JButton("Delete");
        JButton clear = new JButton("Clear");
        add.addActionListener(e -> addMedicine());
        update.addActionListener(e -> updateMedicine());
        delete.addActionListener(e -> deleteMedicine());
        clear.addActionListener(e -> clearForm());
        JPanel buttons = new JPanel(new GridLayout(2, 2, 6, 6));
        buttons.setOpaque(false);
        buttons.add(add);
        buttons.add(update);
        buttons.add(delete);
        buttons.add(clear);

        JPanel form = new JPanel(new BorderLayout(0, 12));
        form.setBackground(Style.PANEL);
        form.setBorder(Style.card());
        form.add(Style.title("Medicine Details"), BorderLayout.NORTH);
        form.add(fields, BorderLayout.CENTER);
        form.add(buttons, BorderLayout.SOUTH);

        // Only the admin may change medicines.
        if (!frame.user().getRole().canEditMedicines()) {
            for (java.awt.Component c : fields.getComponents()) {
                c.setEnabled(false);
            }
            add.setEnabled(false);
            update.setEnabled(false);
            delete.setEnabled(false);
            clear.setEnabled(false);
            JLabel note = new JLabel("<html>Only the admin can change medicines.</html>");
            note.setForeground(Style.ORANGE);
            form.add(note, BorderLayout.NORTH);
        }
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(form, BorderLayout.NORTH);
        wrap.setPreferredSize(new java.awt.Dimension(270, 10));
        return wrap;
    }

    private static void addField(JPanel panel, String label, java.awt.Component field) {
        JLabel l = new JLabel(label);
        l.setForeground(Style.MUTED);
        panel.add(l);
        panel.add(field);
    }

    /** Reloads the table using the search box and filters. */
    public void refresh() {
        Object c = categoryFilter.getSelectedItem();
        List<Medicine> list = pharmacy.search(search.getText(), c instanceof Category ? (Category) c : null);
        Style.clearRows(table, model);
        int shown = 0;
        for (Medicine m : list) {
            if (problemsOnly.isSelected() && m.getStatus() == StockStatus.OK) {
                continue;
            }
            model.addRow(new Object[]{m.getId(), m.getName(), m.getStrength(), m.getCompany(), m.getCategory(),
                    String.format("%.2f", m.getPrice()), m.getQuantity(), m.getExpiry(), m.getStatus()});
            shown++;
        }
        count.setText(shown + " medicines shown");
    }

    private void fillForm() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        int id = (Integer) model.getValueAt(table.convertRowIndexToModel(row), 0);
        Medicine m = pharmacy.getMedicine(id);
        if (m == null) {
            return;
        }
        selectedId = id;
        name.setText(m.getName());
        company.setText(m.getCompany());
        category.setSelectedItem(m.getCategory());
        strength.setText(m.getStrength());
        price.setText(String.valueOf(m.getPrice()));
        quantity.setText(String.valueOf(m.getQuantity()));
        expiry.setText(m.getExpiry().toString());
    }

    private void clearForm() {
        selectedId = -1;
        table.clearSelection();
        name.setText("");
        company.setText("");
        category.setSelectedIndex(0);
        strength.setText("");
        price.setText("");
        quantity.setText("");
        expiry.setText(LocalDate.now().plusYears(1).toString());
    }

    /** Reads the form into a Medicine object. Shows a message and returns null if a number or date is wrong. */
    private Medicine readForm(int id) {
        double p;
        int q;
        LocalDate e;
        try {
            p = Double.parseDouble(price.getText().trim());
            q = Integer.parseInt(quantity.getText().trim());
        } catch (NumberFormatException ex) {
            showError("Price and quantity must be numbers.");
            return null;
        }
        try {
            e = LocalDate.parse(expiry.getText().trim());
        } catch (DateTimeParseException ex) {
            showError("Write the expiry date like 2027-06-30.");
            return null;
        }
        return new Medicine(id, name.getText().trim(), company.getText().trim(),
                (Category) category.getSelectedItem(), strength.getText().trim(), p, q, e);
    }

    private void addMedicine() {
        Medicine m = readForm(0);
        if (m == null) {
            return;
        }
        try {
            pharmacy.addMedicine(m);
            refresh();
            clearForm();
            JOptionPane.showMessageDialog(this, m + " added with ID " + m.getId() + ".");
        } catch (PharmacyException | IOException ex) {
            showError(ex.getMessage());
        }
    }

    private void updateMedicine() {
        if (selectedId < 0) {
            showError("Select a medicine in the table first.");
            return;
        }
        Medicine m = readForm(selectedId);
        if (m == null) {
            return;
        }
        try {
            pharmacy.updateMedicine(m);
            refresh();
            JOptionPane.showMessageDialog(this, m + " updated.");
        } catch (PharmacyException | IOException ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteMedicine() {
        if (selectedId < 0) {
            showError("Select a medicine in the table first.");
            return;
        }
        Medicine m = pharmacy.getMedicine(selectedId);
        int answer = JOptionPane.showConfirmDialog(this, "Delete " + m + "?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            pharmacy.deleteMedicine(selectedId);
            clearForm();
            refresh();
        } catch (PharmacyException | IOException ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}

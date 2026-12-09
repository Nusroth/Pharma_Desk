package pharmacy.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import pharmacy.model.StockStatus;

/** Colours, fonts and small helpers shared by all screens. Light theme only. */
public final class Style {

    public static final Color BACKGROUND = new Color(0xF4F6F9);
    public static final Color PANEL = Color.WHITE;
    public static final Color BORDER = new Color(0xDDE2E8);
    public static final Color TEXT = new Color(0x1F2933);
    public static final Color MUTED = new Color(0x6B7785);
    public static final Color ACCENT = new Color(0x2563EB);
    public static final Color ACCENT_LIGHT = new Color(0xDCE8FD);
    public static final Color GREEN = new Color(0x15803D);
    public static final Color ORANGE = new Color(0xC2410C);
    public static final Color RED = new Color(0xB91C1C);
    public static final Color WARNING_BG = new Color(0xFFF7E6);

    public static final String FONT = pickFont();

    private Style() {
    }

    private static String pickFont() {
        String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String f : new String[]{"Segoe UI", "Helvetica Neue", "Arial"}) {
            if (Arrays.asList(installed).contains(f)) {
                return f;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int style, int size) {
        return new Font(FONT, style, size);
    }

    /** Uses the light Nimbus look with blue selection colours. */
    public static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                }
            }
        } catch (Exception ignored) {
            // keep the default look
        }
        UIManager.put("control", BACKGROUND);
        UIManager.put("nimbusBase", new Color(0x8FA3BF));
        UIManager.put("nimbusFocus", ACCENT);
        UIManager.put("nimbusSelectionBackground", ACCENT);
        UIManager.put("nimbusSelectedText", Color.WHITE);
        UIManager.put("Table.alternateRowColor", new Color(0xF8FAFC));
        UIManager.put("defaultFont", font(Font.PLAIN, 13));
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 16));
        l.setForeground(TEXT);
        return l;
    }

    /** A blue button for the main action on a screen. */
    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setFont(font(Font.BOLD, 13));
        return b;
    }

    /** A table model where the user cannot type into the cells. */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(26);
        t.setFont(font(Font.PLAIN, 13));
        t.getTableHeader().setFont(font(Font.BOLD, 13));
        t.getTableHeader().setReorderingAllowed(false);
        t.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);
        t.setFillsViewportHeight(true);
        return t;
    }

    /** Removes all rows. The selection is reset first so the sorter never points at a removed row. */
    public static void clearRows(JTable table, DefaultTableModel model) {
        table.clearSelection();
        table.getSelectionModel().setAnchorSelectionIndex(-1);
        table.getSelectionModel().setLeadSelectionIndex(-1);
        model.setRowCount(0);
    }

    /** Shows the stock status column in colour: green, orange or red. */
    public static void colourStatusColumn(JTable table, int column) {
        table.getColumnModel().getColumn(column).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                setFont(font(Font.BOLD, 12));
                if (!selected && value instanceof StockStatus) {
                    switch ((StockStatus) value) {
                        case OK:
                            setForeground(GREEN);
                            break;
                        case LOW:
                            setForeground(ORANGE);
                            break;
                        case OUT:
                        case EXPIRED:
                            setForeground(RED);
                            break;
                        default:
                            setForeground(TEXT);
                    }
                }
                return this;
            }
        });
    }

    /** White panel with a thin border and some padding inside. */
    public static javax.swing.border.Border card() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12));
    }
}

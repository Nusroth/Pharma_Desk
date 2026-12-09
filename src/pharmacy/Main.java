package pharmacy;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import pharmacy.service.Pharmacy;
import pharmacy.ui.LoginFrame;
import pharmacy.ui.Style;

/** Starts the program. All data is kept in the "data" folder. */
public class Main {

    public static void main(String[] args) {
        Locale.setDefault(Locale.US); // so numbers always use a dot, e.g. 12.50
        SwingUtilities.invokeLater(() -> {
            Style.install();
            Pharmacy pharmacy = new Pharmacy(new File("data"));
            try {
                pharmacy.open();
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null, "Could not read the data folder: " + e.getMessage());
                return;
            }
            new LoginFrame(pharmacy).setVisible(true);
        });
    }
}

package pharmacy.ui;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import pharmacy.model.User;
import pharmacy.service.Pharmacy;
import pharmacy.service.PharmacyException;

/** The first window: asks for username and password. */
public class LoginFrame extends JFrame {

    private final Pharmacy pharmacy;
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);
    private final JLabel error = new JLabel(" ");

    public LoginFrame(Pharmacy pharmacy) {
        super("PharmaDesk - Login");
        this.pharmacy = pharmacy;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setBackground(Style.PANEL);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Style.BORDER),
                BorderFactory.createEmptyBorder(24, 30, 24, 30)));

        JLabel title = new JLabel("PharmaDesk", SwingConstants.CENTER);
        title.setFont(Style.font(Font.BOLD, 26));
        title.setForeground(Style.ACCENT);
        JLabel subtitle = new JLabel("Pharmacy Management System  -  please log in", SwingConstants.CENTER);
        subtitle.setForeground(Style.MUTED);
        JPanel head = new JPanel(new GridLayout(2, 1, 0, 4));
        head.setOpaque(false);
        head.add(title);
        head.add(subtitle);
        card.add(head, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Username"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(username, c);
        c.gridx = 0;
        c.gridy = 1;
        c.fill = GridBagConstraints.NONE;
        form.add(new JLabel("Password"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(password, c);
        c.gridx = 1;
        c.gridy = 2;
        error.setForeground(Style.RED);
        form.add(error, c);
        card.add(form, BorderLayout.CENTER);

        JButton login = Style.primaryButton("Login");
        login.addActionListener(e -> login());
        password.addActionListener(e -> login()); // pressing Enter in the password box also logs in
        username.addActionListener(e -> password.requestFocus());
        JLabel hint = new JLabel("Demo: admin / admin123   or   pharmacist / pharma123", SwingConstants.CENTER);
        hint.setForeground(Style.MUTED);
        hint.setFont(Style.font(Font.PLAIN, 12));
        JPanel bottom = new JPanel(new BorderLayout(0, 10));
        bottom.setOpaque(false);
        bottom.add(login, BorderLayout.NORTH);
        bottom.add(hint, BorderLayout.SOUTH);
        card.add(bottom, BorderLayout.SOUTH);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(Style.BACKGROUND);
        root.add(card);
        setContentPane(root);
        setSize(560, 400);
        setLocationRelativeTo(null);
    }

    private void login() {
        try {
            User user = pharmacy.login(username.getText(), new String(password.getPassword()));
            dispose();
            new MainFrame(pharmacy, user).setVisible(true);
        } catch (PharmacyException ex) {
            error.setText(ex.getMessage());
            password.setText("");
        }
    }
}

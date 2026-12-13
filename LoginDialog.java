// ===== LoginDialog.java =====
import java.awt.*;
import java.util.Arrays;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * The login window (a modal JDialog). Players can log in or register a new PLAYER account.
 * On the very first start there is no administrator yet, so the same dialog is shown in
 * "create administrator" mode; only an administrator account may add or delete library words.
 *
 * Passwords are read as char[] from a JPasswordField, handed to the Database (which stores
 * only a salted hash) and wiped from memory straight afterwards.
 */
class LoginDialog extends JDialog {

    private final Database database;
    private final boolean adminSetup;
    private final JTextField userField = new JTextField(16);
    private final JPasswordField passField = new JPasswordField(16);
    private final JPasswordField confirmField = new JPasswordField(16);
    private final JLabel message = new JLabel(" ");
    private Account result;

    /** Shows the login window; returns the account that logged in, or null if the window was closed. */
    static Account ask(Database database) {
        LoginDialog dialog = new LoginDialog(database, false);
        dialog.setVisible(true);                  // blocks until the dialog is closed (modal)
        return dialog.result;
    }

    /** First-run setup: returns the new administrator account, or null if it was skipped. */
    static Account createAdmin(Database database) {
        LoginDialog dialog = new LoginDialog(database, true);
        dialog.setVisible(true);
        return dialog.result;
    }

    private LoginDialog(Database database, boolean adminSetup) {
        super((Frame) null, adminSetup ? "Create the administrator account" : "Spelling Game - Log in", true);
        this.database = database;
        this.adminSetup = adminSetup;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel heading = new JLabel(adminSetup
            ? "<html>No administrator exists yet.<br>Create one to manage the word library.</html>"
            : "<html>Welcome! Log in, or register a new player account.</html>");
        heading.setFont(new Font("SansSerif", Font.BOLD, 14));
        content.add(heading, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        addRow(form, 0, "Username:", userField);
        addRow(form, 1, "Password:", passField);
        addRow(form, 2, adminSetup ? "Confirm password:" : "Confirm (register only):", confirmField);
        content.add(form, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        message.setForeground(new Color(0xB3261E));
        south.add(message, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        if (adminSetup) {
            JButton create = Ui.button("Create administrator", e -> createAdminAccount());
            buttons.add(create);
            buttons.add(Ui.button("Skip", e -> dispose()));
            getRootPane().setDefaultButton(create);
        } else {
            JButton login = Ui.button("Log in", e -> doLogin());
            buttons.add(login);
            buttons.add(Ui.button("Register", e -> doRegister()));
            buttons.add(Ui.button("Quit", e -> dispose()));
            getRootPane().setDefaultButton(login);     // Enter = Log in
        }
        south.add(buttons, BorderLayout.SOUTH);
        content.add(south, BorderLayout.SOUTH);

        setContentPane(content);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void addRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
    }

    private void doLogin() {
        char[] password = passField.getPassword();
        try {
            Database.AuthResult r = database.login(userField.getText(), password);
            finish(r);
        } finally {
            Arrays.fill(password, '\0');               // wipe the password from memory
        }
    }

    private void doRegister() {
        register(Role.PLAYER);
    }

    private void createAdminAccount() {
        register(Role.ADMIN);
    }

    private void register(Role role) {
        char[] password = passField.getPassword();
        char[] confirm = confirmField.getPassword();
        try {
            if (!Arrays.equals(password, confirm)) {
                fail("The two passwords do not match.");
                return;
            }
            finish(database.register(userField.getText(), password, role));
        } catch (RuntimeException e) {
            fail("Could not save the account: " + e.getMessage());
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirm, '\0');
        }
    }

    private void finish(Database.AuthResult r) {
        if (r.account != null) {
            result = r.account;
            dispose();
        } else {
            fail(r.error);
        }
    }

    private void fail(String text) {
        message.setText(text);
        passField.setText("");
        confirmField.setText("");
        passField.requestFocusInWindow();
        pack();
    }
}

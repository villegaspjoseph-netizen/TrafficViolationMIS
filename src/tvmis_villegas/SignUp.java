package tvmis_villegas;

import javax.swing.*;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * TVMIS personnel registration screen.
 *
 * The layout mirrors the official portal: the same night-checkpoint chrome as
 * the login screen, a "Register/Sign up" heading, and a "Personnel Information"
 * form with translucent fields, dark combo boxes and a terms checkbox.
 *
 * The form writes to the {@code personnel} and {@code users} tables. The
 * {@code personnel.employee_id}, {@code personnel.email} and
 * {@code personnel.office_branch} columns are created automatically by
 * {@link tvmis_villegas.db.DatabaseConnection} when an older database is used.
 *
 * @author Dell
 */
public class SignUp extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(SignUp.class.getName());

    private static final int W = 900;
    private static final int H = 800;

    private static final Color CREAM = new Color(242, 227, 196);
    private static final Color MUTED = new Color(198, 210, 223);

    private static final Font F_LABEL = new Font("Courier New", Font.BOLD, 14);
    private static final Font F_HEAD = new Font("Arial Black", Font.BOLD, 22);

    private static final int LABEL_X = 10;
    private static final int LABEL_W = 180;
    private static final int FIELD_X = 200;
    private static final int FIELD_W = 270;
    private static final int ROW_H = 27;
    private static final int STEP = 36;

    private javax.swing.JTextField txtFullName;
    private javax.swing.JTextField txtEmployeeId;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtContact;
    private javax.swing.JTextField txtUsername;
    private javax.swing.JPasswordField txtPassword;
    private javax.swing.JPasswordField txtConfirmPassword;
    private javax.swing.JComboBox<String> cmbRole;
    private javax.swing.JComboBox<String> cmbOffice;
    private javax.swing.JCheckBox chkTerms;
    private javax.swing.JButton btnRegister;
    private javax.swing.JButton btnBack;

    /**
     * Creates new form SignUp
     */
    public SignUp() {
        initComponents();
        setLocationRelativeTo(null);
        loadRoles();
        generateEmployeeId();
    }

    private void loadRoles() {
        cmbRole.removeAllItems();
        cmbRole.addItem("");
        try {
            java.util.List<tvmis_villegas.model.Role> roles = tvmis_villegas.service.ServiceFactory.getRoleService().findAll();
            for (tvmis_villegas.model.Role r : roles) {
                cmbRole.addItem(r.getRoleName());
            }
        } catch (Exception e) {
            cmbRole.addItem("Administrator");
            cmbRole.addItem("LTO Field Officer");
            cmbRole.addItem("LTO Enforcer");
            cmbRole.addItem("Police Deputized Agent");
        }
    }

    private void generateEmployeeId() {
        txtEmployeeId.setText("EMP-" + String.format("%04d", (int)(Math.random() * 9999 + 1)));
    }

    private void initComponents() {

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("TVMIS - Personnel Registration");
        setResizable(false);

        // Reuse the login screen's painted night-checkpoint chrome (header band,
        // title band, seals and left-side shading) so both screens match.
        login.LoginBackground background = new login.LoginBackground();
        background.setLayout(null);
        background.setPreferredSize(new Dimension(W, H));
        setContentPane(background);

        // ================= OFFICIAL HEADER =================
        background.add(login.label("Republic of The Philippines",
                new Font("Segoe UI", Font.BOLD, 17), Color.WHITE, 94, 21, 430, 24));
        background.add(login.label("Land Transportation Office",
                new Font("Segoe UI", Font.ITALIC, 14), new Color(224, 232, 240), 94, 45, 430, 22));

        // ================= TITLE BAND =================
        background.add(login.label("Traffic Violation Management Information System",
                new Font("Segoe UI", Font.BOLD, 27), Color.WHITE, 30, 119, 840, 40));

        JLabel subtitle = new JLabel("<html>Authorized portal for traffic law enforcement, citation recording,<br>"
                + "adjudications, and official clearance verification.</html>");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(MUTED);
        subtitle.setBounds(32, 164, 730, 44);
        background.add(subtitle);

        // ================= REGISTER HEADING =================
        background.add(login.label("Register/Sign up", F_HEAD, Color.WHITE, 28, 248, 540, 36));
        background.add(login.label("Create an account to access Traffic Violation Management Information System",
                new Font("Segoe UI", Font.PLAIN, 12), MUTED, 30, 286, 640, 20));
        background.add(login.label("Personnel Information",
                new Font("Arial Black", Font.BOLD, 18), Color.WHITE, 38, 314, 400, 30));

        // ================= FORM =================
        int y = 360;

        txtFullName = textField();
        addRow(background, "Full name :", txtFullName, y);
        y += STEP;

        txtEmployeeId = textField();
        addRow(background, "Employee Id :", txtEmployeeId, y);
        y += STEP;

        cmbRole = new javax.swing.JComboBox<>(new String[]{""});
        login.styleCombo(cmbRole, "Select System User Role");
        addRow(background, "System User Role:", cmbRole, y);
        y += STEP;

        cmbOffice = new javax.swing.JComboBox<>(new String[]{
            "", "LTO Central Office", "LTO Regional Office",
            "LTO District Office", "LTO Extension Office"
        });
        login.styleCombo(cmbOffice, "Select Office / Branch");
        addRow(background, "Office/ Branch :", cmbOffice, y);
        y += STEP;

        txtEmail = textField();
        addRow(background, "Email Address :", txtEmail, y);
        y += STEP;

        txtContact = textField();
        addRow(background, "Contact Number :", txtContact, y);
        y += STEP;

        txtUsername = textField();
        addRow(background, "Username :", txtUsername, y);
        y += STEP;

        txtPassword = passwordField();
        addRow(background, "Password :", txtPassword, y);
        y += STEP;

        txtConfirmPassword = passwordField();
        addRow(background, "Confirm Password :", txtConfirmPassword, y);
        y += STEP;

        // ================= TERMS =================
        chkTerms = new javax.swing.JCheckBox("Terms and Conditions");
        chkTerms.setOpaque(false);
        chkTerms.setForeground(new Color(214, 224, 235));
        chkTerms.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkTerms.setFocusPainted(false);
        chkTerms.setIcon(new CheckBoxIcon(false));
        chkTerms.setSelectedIcon(new CheckBoxIcon(true));
        chkTerms.setBounds(FIELD_X, y + 6, 320, 22);
        background.add(chkTerms);

        // ================= BUTTONS =================
        btnRegister = new login.LoginButton("Register");
        btnRegister.setBounds(FIELD_X, y + 38, FIELD_W, 34);
        btnRegister.addActionListener(this::btnRegisterActionPerformed);
        background.add(btnRegister);

        btnBack = new login.LoginButton("Back to Login");
        btnBack.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnBack.setBounds(735, y + 40, 120, 30);
        btnBack.addActionListener(this::btnBackActionPerformed);
        background.add(btnBack);

        getRootPane().setDefaultButton(btnRegister);
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * A borderless text field whose background is painted by its FieldBox.
     * The Basic UI is required because Nimbus paints its own field background
     * even when the component is non-opaque.
     */
    private static javax.swing.JTextField textField() {
        javax.swing.JTextField field = new javax.swing.JTextField();
        field.setUI(new BasicTextFieldUI());
        return field;
    }

    private static javax.swing.JPasswordField passwordField() {
        javax.swing.JPasswordField field = new javax.swing.JPasswordField();
        field.setUI(new BasicPasswordFieldUI());
        return field;
    }

    private void addRow(java.awt.Container parent, String labelText, javax.swing.JComponent field, int y) {
        JLabel label = new JLabel(labelText);
        label.setFont(F_LABEL);
        label.setForeground(CREAM);
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        label.setBounds(LABEL_X, y, LABEL_W, ROW_H);
        parent.add(label);

        login.FieldBox box = login.wrap(field);
        box.setBounds(FIELD_X, y, FIELD_W, ROW_H);
        parent.add(box);
    }

    private void btnRegisterActionPerformed(ActionEvent evt) {
        String fullName = txtFullName.getText().trim();
        String employeeId = txtEmployeeId.getText().trim();
        String roleName = selectedItem(cmbRole);
        String office = selectedItem(cmbOffice);
        String email = txtEmail.getText().trim();
        String contact = txtContact.getText().trim();
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        String confirm = new String(txtConfirmPassword.getPassword());

        if (fullName.isEmpty() || employeeId.isEmpty() || roleName.isEmpty() || office.isEmpty()
                || email.isEmpty() || contact.isEmpty() || username.isEmpty()
                || password.isEmpty() || confirm.isEmpty()) {
            showMsg("Please fill in all fields.", false);
            return;
        }

        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            showMsg("Please enter a valid email address.", false);
            return;
        }

        if (!password.equals(confirm)) {
            showMsg("Password and confirm password do not match.", false);
            return;
        }

        if (!chkTerms.isSelected()) {
            showMsg("Please accept the Terms and Conditions to continue.", false);
            return;
        }

        if (tvmis_villegas.service.ServiceFactory.getUserService().usernameExists(username)) {
            showMsg("Username already taken. Please choose another.", false);
            return;
        }

        try {
            tvmis_villegas.db.DatabaseConnection.bootstrapDefaultAdmin();
        } catch (Exception e) {
            showMsg("Database not available: " + e.getMessage(), false);
            return;
        }

        if (!tvmis_villegas.service.ServiceFactory.getPersonnelService().save(fullName, contact, "", roleName)) {
            showMsg("Failed to create personnel record.", false);
            return;
        }

        tvmis_villegas.model.Personnel personnel = tvmis_villegas.service.ServiceFactory.getPersonnelService().findAll().stream()
            .filter(p -> p.getFullName().equals(fullName) && p.getContactNumber().equals(contact))
            .findFirst().orElse(null);
        if (personnel == null) {
            showMsg("Failed to retrieve created personnel record.", false);
            return;
        }

        int roleId = tvmis_villegas.service.ServiceFactory.getRoleService().getIdByName(roleName);
        if (roleId < 0) roleId = 2; // fall back to a non-admin role

        if (!tvmis_villegas.service.ServiceFactory.getUserService().createUser(personnel.getPersonnelId(), username, password, roleId)) {
            showMsg("Failed to create user account.", false);
            return;
        }

        tvmis_villegas.service.ServiceFactory.getActivityLogService().log(personnel.getPersonnelId(), "CREATE_PERSONNEL",
                "users", personnel.getPersonnelId(), null, "Registered new personnel: " + fullName);

        showMsg("Account registered successfully! You can now log in.", true);
        clearFields();
    }

    private void btnBackActionPerformed(ActionEvent evt) {
        // If the login screen is already open behind us, reveal it instead of
        // opening a second copy. Only create one when launched standalone.
        for (Window window : Window.getWindows()) {
            if (window instanceof login && window.isVisible()) {
                window.toFront();
                dispose();
                return;
            }
        }
        new login().setVisible(true);
        dispose();
    }

    private static String selectedItem(javax.swing.JComboBox<String> combo) {
        Object value = combo.getSelectedItem();
        return value == null ? "" : value.toString().trim();
    }

    private void showMsg(String msg, boolean success) {
        javax.swing.JOptionPane.showMessageDialog(this, msg,
            success ? "Success" : "Error",
            success ? javax.swing.JOptionPane.INFORMATION_MESSAGE : javax.swing.JOptionPane.ERROR_MESSAGE);
    }

    private void clearFields() {
        txtFullName.setText("");
        txtEmail.setText("");
        txtContact.setText("");
        txtUsername.setText("");
        txtPassword.setText("");
        txtConfirmPassword.setText("");
        cmbRole.setSelectedIndex(0);
        cmbOffice.setSelectedIndex(0);
        chkTerms.setSelected(false);
        generateEmployeeId();
    }

    /**
     * Small square checkbox glyph that matches the dark glass fields.
     */
    private static class CheckBoxIcon implements Icon {

        private final boolean selected;

        CheckBoxIcon(boolean selected) {
            this.selected = selected;
        }

        @Override
        public int getIconWidth() {
            return 14;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(selected ? new Color(37, 99, 235) : new Color(30, 38, 49, 220));
            g2.fillRoundRect(x, y, 14, 14, 3, 3);
            g2.setColor(selected ? new Color(150, 190, 255) : new Color(255, 255, 255, 90));
            g2.drawRoundRect(x, y, 13, 13, 3, 3);
            if (selected) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(x + 3, y + 7, x + 6, y + 10);
                g2.drawLine(x + 6, y + 10, x + 11, y + 4);
            }
            g2.dispose();
        }
    }

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        java.awt.EventQueue.invokeLater(() -> new SignUp().setVisible(true));
    }

    // End of variables declaration
}

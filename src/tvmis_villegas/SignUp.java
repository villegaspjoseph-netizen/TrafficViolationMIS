package tvmis_villegas;

import javax.swing.*;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.region.LtoOffice;
import tvmis_villegas.ui.UiKit;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.util.ErrorReporter;

/**
 * TVMIS registration screen — exclusive to LTO Region XI (Davao Region).
 *
 * <p>Fields, in order: Full Name, Employee ID Number, Position / Designation,
 * Office / Branch, Province, City / Municipality, Email Address, Contact
 * Number, Username, Password, Confirm Password.</p>
 *
 * <p>The office dropdown is loaded from {@code lto_offices}. Province and city
 * are read-only and populated from the selected database row, so the
 * registrant cannot type a different region. The region is never editable: it
 * is resolved from the office's region row and must be Region XI.</p>
 *
 * <p>Registration creates the legacy {@code personnel}/{@code users} records
 * and the new {@code employees}/{@code user_accounts} records in one
 * transaction. The new account starts PENDING and cannot sign in until an
 * administrator approves it.</p>
 *
 * @author Dell
 */
public class SignUp extends javax.swing.JFrame {

    private static final long serialVersionUID = 1L;

    private static final java.util.logging.Logger logger =
            java.util.logging.Logger.getLogger(SignUp.class.getName());

    private static final int W = 1000;
    private static final int H = 820;

    private static final Color CREAM = new Color(242, 227, 196);
    private static final Color MUTED = new Color(198, 210, 223);
    private static final Color READ_ONLY = new Color(200, 214, 230);

    // Typography — Lato via UiKit, matching the rest of the app.
    private static final Font F_LABEL = UiKit.lato(Font.BOLD, 12f);
    private static final Font F_HEAD = UiKit.lato(Font.BOLD, 22f);

    private static final int LEFT_LABEL_X = 26;
    private static final int LEFT_LABEL_W = 196;
    private static final int LEFT_FIELD_X = 228;
    private static final int LEFT_FIELD_W = 266;

    private static final int RIGHT_LABEL_X = 532;
    private static final int RIGHT_LABEL_W = 150;
    private static final int RIGHT_FIELD_X = 688;
    private static final int RIGHT_FIELD_W = 282;

    private static final int ROW_H = 27;
    private static final int STEP = 36;

    private javax.swing.JTextField txtFullName;
    private javax.swing.JTextField txtEmployeeId;
    private javax.swing.JComboBox<String> cmbPosition;
    private javax.swing.JComboBox<String> cmbOffice;
    private javax.swing.JComboBox<String> cmbProvince;
    private javax.swing.JComboBox<String> cmbCityMunicipality;
    private javax.swing.JComboBox<String> cmbBarangay;
    private javax.swing.JTextField txtZipCode;

    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtContact;
    private javax.swing.JTextField txtUsername;
    private javax.swing.JPasswordField txtPassword;
    private javax.swing.JPasswordField txtConfirmPassword;
    private javax.swing.JTextField txtRegion;

    private javax.swing.JButton btnRegister;
    private javax.swing.JButton btnBack;

    private final List<LtoOffice> offices = new ArrayList<>();

    /** Creates new form SignUp. */
    public SignUp() {
        initComponents();
        setLocationRelativeTo(null);
        loadOffices();
    }

    /**
     * Loads the authorized offices and the official region name from the
     * database. Nothing in this list is hardcoded in the UI.
     */
    private void loadOffices() {
        try {
            offices.clear();
            offices.addAll(RegionXiService.listOffices());
            cmbOffice.removeAllItems();
            cmbOffice.addItem("");
            for (LtoOffice office : offices) {
                cmbOffice.addItem(office.getOfficeName());
            }
            txtRegion.setText(RegionXiService.regionName());
            if (offices.isEmpty()) {
                showMsg("No authorized LTO Region XI offices are configured in the database.",
                        false);
            }
        } catch (SQLException e) {
            showMsg("Could not load the authorized LTO Region XI offices.\n" + e.getMessage(),
                    false);
        }
    }

    private void initComponents() {

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("TVMIS - LTO Region XI Registration");
        setResizable(false);

        // Reuse the login screen's painted night-checkpoint chrome so both
        // screens match.
        login.LoginBackground background = new login.LoginBackground();
        background.setLayout(null);
        background.setPreferredSize(new Dimension(W, H));
        setContentPane(background);

        // ================= OFFICIAL HEADER =================
        background.add(login.label("Republic of The Philippines",
                UiKit.lato(Font.BOLD, 17f), Color.WHITE, 94, 21, 430, 24));
        background.add(login.label("Land Transportation Office",
                UiKit.lato(Font.ITALIC, 14f), new Color(224, 232, 240), 94, 45, 430, 22));

        // ================= TITLE BAND =================
        background.add(login.label("Traffic Violation Management Information System",
                UiKit.lato(Font.BOLD, 27f), Color.WHITE, 30, 119, 930, 40));

        JLabel subtitle = new JLabel("<html>Authorized portal for traffic law enforcement, citation recording,<br>"
                + "adjudications, and official clearance verification.</html>");
        subtitle.setFont(UiKit.lato(Font.PLAIN, 13f));
        subtitle.setForeground(MUTED);
        subtitle.setBounds(32, 164, 730, 44);
        background.add(subtitle);
        background.add(login.label("Exclusive access: LTO Region XI \u2013 Davao Region",
                UiKit.lato(Font.BOLD, 12f), new Color(150, 190, 255),
                30, 210, 640, 20));

        // ================= REGISTER HEADING =================
        background.add(login.label("Register / Sign up", F_HEAD, Color.WHITE, 28, 238, 540, 36));
        background.add(login.label("Create an account to access Traffic Violation Management Information System",
                UiKit.lato(Font.PLAIN, 12f), MUTED, 30, 276, 760, 20));
        background.add(login.label("Personnel Information",
                UiKit.lato(Font.BOLD, 17f), Color.WHITE, 34, 302, 400, 28));

        // ================= LEFT COLUMN =================
        int y = 340;

        txtFullName = textField();
        addRow(background, "Full Name :", txtFullName, LEFT_LABEL_X, LEFT_LABEL_W,
                LEFT_FIELD_X, LEFT_FIELD_W, y);
        y += STEP;

        txtEmployeeId = textField();
        addRow(background, "Employee ID Number :", txtEmployeeId, LEFT_LABEL_X, LEFT_LABEL_W,
                LEFT_FIELD_X, LEFT_FIELD_W, y);
        y += STEP;

        cmbPosition = new javax.swing.JComboBox<>(new String[]{"",
                "Administrator", "LTO Field Officer", "LTO Traffic Enforcer"});
        login.styleCombo(cmbPosition, "Select position / designation");
        cmbPosition.setToolTipText("Select your position or designation");
        addRow(background, "Position / Designation :", cmbPosition, LEFT_LABEL_X, LEFT_LABEL_W,
                LEFT_FIELD_X, LEFT_FIELD_W, y);
        y += STEP;

        cmbOffice = new javax.swing.JComboBox<>(new String[]{""});
        login.styleCombo(cmbOffice, "Select authorized office");
        cmbOffice.setToolTipText("Only LTO Region XI offices are available");
        cmbOffice.addActionListener(e -> officeChanged());
        addRow(background, "Office / Branch :", cmbOffice, LEFT_LABEL_X, LEFT_LABEL_W,
                LEFT_FIELD_X, LEFT_FIELD_W, y);
        y += STEP;

        cmbProvince = new javax.swing.JComboBox<>(new String[]{""});
        login.styleCombo(cmbProvince, "Select province");
        cmbProvince.setToolTipText("Select your province");
        cmbProvince.addActionListener(e -> provinceChanged());
        addRow(background, "Province :", cmbProvince, LEFT_LABEL_X, LEFT_LABEL_W,
                LEFT_FIELD_X, LEFT_FIELD_W, y);
        y += STEP;

        cmbCityMunicipality = new javax.swing.JComboBox<>(new String[]{""});
        login.styleCombo(cmbCityMunicipality, "Select city / municipality");
        cmbCityMunicipality.setToolTipText("Select your city / municipality");
        cmbCityMunicipality.addActionListener(e -> municipalityChanged());
        addRow(background, "City / Municipality :", cmbCityMunicipality, LEFT_LABEL_X, LEFT_LABEL_W,
                LEFT_FIELD_X, LEFT_FIELD_W, y);
        y += STEP;

        cmbBarangay = new javax.swing.JComboBox<>(new String[]{""});
        login.styleCombo(cmbBarangay, "Select barangay");
        cmbBarangay.setToolTipText("Select your barangay");
        addRow(background, "Barangay :", cmbBarangay, LEFT_LABEL_X, LEFT_LABEL_W,
                LEFT_FIELD_X, LEFT_FIELD_W, y);
        y += STEP;

        txtZipCode = textField();
        addRow(background, "ZIP Code :", txtZipCode, LEFT_LABEL_X, LEFT_LABEL_W,
                LEFT_FIELD_X, LEFT_FIELD_W, y);
        y += STEP;

        // ================= RIGHT COLUMN =================
        y = 340;

        txtEmail = textField();
        addRow(background, "Email Address :", txtEmail, RIGHT_LABEL_X, RIGHT_LABEL_W,
                RIGHT_FIELD_X, RIGHT_FIELD_W, y);
        y += STEP;

        txtContact = textField();
        addRow(background, "Contact Number :", txtContact, RIGHT_LABEL_X, RIGHT_LABEL_W,
                RIGHT_FIELD_X, RIGHT_FIELD_W, y);
        y += STEP;

        txtUsername = textField();
        addRow(background, "Username :", txtUsername, RIGHT_LABEL_X, RIGHT_LABEL_W,
                RIGHT_FIELD_X, RIGHT_FIELD_W, y);
        y += STEP;

        txtPassword = passwordField();
        addRow(background, "Password :", txtPassword, RIGHT_LABEL_X, RIGHT_LABEL_W,
                RIGHT_FIELD_X, RIGHT_FIELD_W, y);
        y += STEP;

        txtConfirmPassword = passwordField();
        addRow(background, "Confirm Password :", txtConfirmPassword, RIGHT_LABEL_X, RIGHT_LABEL_W,
                RIGHT_FIELD_X, RIGHT_FIELD_W, y);
        y += STEP;

        txtRegion = readOnlyField();
        addRow(background, "Region (auto) :", txtRegion, RIGHT_LABEL_X, RIGHT_LABEL_W,
                RIGHT_FIELD_X, RIGHT_FIELD_W, y);

        // ================= NOTE + BUTTONS =================
        JLabel approvalNote = new JLabel("<html>All registrations are exclusive to <b>LTO Region XI "
                + "\u2013 Davao Region</b> and require administrator approval before sign-in.</html>");
        approvalNote.setFont(UiKit.lato(Font.PLAIN, 12f));
        approvalNote.setForeground(MUTED);
        approvalNote.setBounds(LEFT_FIELD_X, 630, 560, 34);
        background.add(approvalNote);

        btnRegister = new login.LoginButton("Submit Registration");
        btnRegister.setBounds(LEFT_FIELD_X, 674, LEFT_FIELD_W, 36);
        btnRegister.addActionListener(this::btnRegisterActionPerformed);
        background.add(btnRegister);

        btnBack = new login.LoginButton("Back to Login");
        btnBack.setFont(UiKit.lato(Font.PLAIN, 12f));
        btnBack.setBounds(RIGHT_FIELD_X, 674, RIGHT_FIELD_W, 36);
        btnBack.addActionListener(this::btnBackActionPerformed);
        background.add(btnBack);

        getRootPane().setDefaultButton(btnRegister);
        pack();
        setLocationRelativeTo(null);
    }

    /** A borderless text field whose background is painted by its FieldBox. */
    private static javax.swing.JTextField textField() {
        javax.swing.JTextField field = new javax.swing.JTextField();
        field.setUI(new BasicTextFieldUI());
        return field;
    }

    /** A read-only field used for the DB-derived province/city/region. */
    private static javax.swing.JTextField readOnlyField() {
        javax.swing.JTextField field = textField();
        field.setEditable(false);
        field.setFocusable(false);
        field.setForeground(READ_ONLY);
        return field;
    }

    private static javax.swing.JPasswordField passwordField() {
        javax.swing.JPasswordField field = new javax.swing.JPasswordField();
        field.setUI(new BasicPasswordFieldUI());
        return field;
    }

    private void addRow(java.awt.Container parent, String labelText,
            javax.swing.JComponent field, int labelX, int labelW,
            int fieldX, int fieldW, int y) {
        JLabel label = new JLabel(labelText);
        label.setFont(F_LABEL);
        label.setForeground(CREAM);
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        label.setBounds(labelX, y, labelW, ROW_H);
        parent.add(label);

        login.FieldBox box = login.wrap(field);
        box.setBounds(fieldX, y, fieldW, ROW_H);
        parent.add(box);
    }

    /** Pre-selects province/city from the selected DB office row and loads region. */
    private void officeChanged() {
        String name = selectedItem(cmbOffice);
        LtoOffice office = findOffice(name);
        if (office == null) {
            cmbProvince.setSelectedIndex(0);
            cmbCityMunicipality.setSelectedIndex(0);
            cmbBarangay.setSelectedIndex(0);
            txtZipCode.setText("");
            txtRegion.setText("");
            return;
        }
        // Pre-select province in combo
        for (int i = 0; i < cmbProvince.getItemCount(); i++) {
            if (office.getProvince().equalsIgnoreCase((String) cmbProvince.getItemAt(i))) {
                cmbProvince.setSelectedIndex(i);
                break;
            }
        }
        // Load municipalities for the province and pre-select city
        try {
            int provinceId = RegionXiService.provinceIdByName(office.getProvince());
            List<String> municipalities = RegionXiService.listMunicipalities(provinceId);
            cmbCityMunicipality.removeAllItems();
            cmbCityMunicipality.addItem("");
            for (String m : municipalities) cmbCityMunicipality.addItem(m);
            for (int i = 0; i < cmbCityMunicipality.getItemCount(); i++) {
                if (office.getCityMunicipality().equalsIgnoreCase((String) cmbCityMunicipality.getItemAt(i))) {
                    cmbCityMunicipality.setSelectedIndex(i);
                    break;
                }
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("officeChanged municipalities", ex);
        }
        cmbBarangay.setSelectedIndex(0);
        txtZipCode.setText("");
        txtRegion.setText(office.getRegionName());
    }

    /** Loads municipalities when a province is selected. */
    private void provinceChanged() {
        String province = selectedItem(cmbProvince);
        if (province.isEmpty()) {
            cmbCityMunicipality.removeAllItems();
            cmbCityMunicipality.addItem("");
            cmbBarangay.removeAllItems();
            cmbBarangay.addItem("");
            txtZipCode.setText("");
            return;
        }
        try {
            int provinceId = RegionXiService.provinceIdByName(province);
            List<String> municipalities = RegionXiService.listMunicipalities(provinceId);
            cmbCityMunicipality.removeAllItems();
            cmbCityMunicipality.addItem("");
            for (String m : municipalities) cmbCityMunicipality.addItem(m);
            cmbBarangay.removeAllItems();
            cmbBarangay.addItem("");
            txtZipCode.setText("");
        } catch (SQLException ex) {
            ErrorReporter.unexpected("provinceChanged", ex);
        }
    }

    /** Loads barangays when a municipality is selected. */
    private void municipalityChanged() {
        String province = selectedItem(cmbProvince);
        String municipality = selectedItem(cmbCityMunicipality);
        if (province.isEmpty() || municipality.isEmpty()) {
            cmbBarangay.removeAllItems();
            cmbBarangay.addItem("");
            txtZipCode.setText("");
            return;
        }
        try {
            int provinceId = RegionXiService.provinceIdByName(province);
            int municipalityId = RegionXiService.municipalityIdByName(provinceId, municipality);
            List<String> barangays = RegionXiService.listBarangays(municipalityId);
            cmbBarangay.removeAllItems();
            cmbBarangay.addItem("");
            for (String b : barangays) cmbBarangay.addItem(b);
            txtZipCode.setText("");
        } catch (SQLException ex) {
            ErrorReporter.unexpected("municipalityChanged", ex);
        }
    }

    private LtoOffice findOffice(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        for (LtoOffice office : offices) {
            if (office.getOfficeName().equalsIgnoreCase(name.trim())) {
                return office;
            }
        }
        return null;
    }

    private void btnRegisterActionPerformed(ActionEvent evt) {
        String fullName = txtFullName.getText().trim();
        String employeeId = txtEmployeeId.getText().trim();
        String position = (String) cmbPosition.getSelectedItem();
        if (position == null || position.trim().isEmpty()) {
            showMsg("Please select a Position / Designation.", false);
            return;
        }
        LtoOffice office = findOffice(selectedItem(cmbOffice));
        String email = txtEmail.getText().trim();
        String contact = txtContact.getText().trim();
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        String confirm = new String(txtConfirmPassword.getPassword());

        if (office == null) {
            showMsg("Please select an authorized LTO Region XI Office / Branch.", false);
            return;
        }
        String province = selectedItem(cmbProvince);
        String cityMunicipality = selectedItem(cmbCityMunicipality);
        String barangay = selectedItem(cmbBarangay);
        String zipCode = txtZipCode.getText().trim();
        if (province.isEmpty() || cityMunicipality.isEmpty() || barangay.isEmpty()) {
            showMsg("Please select Province, City / Municipality, and Barangay.", false);
            return;
        }
        if (!password.equals(confirm)) {
            showMsg("Password and Confirm Password do not match.", false);
            return;
        }

        int provinceId, municipalityId, barangayId;
        try {
            provinceId = RegionXiService.provinceIdByName(province);
            municipalityId = RegionXiService.municipalityIdByName(provinceId, cityMunicipality);
            barangayId = RegionXiService.barangayIdByName(municipalityId, barangay);
        } catch (SQLException ex) {
            ErrorReporter.unexpected("SignUp address lookup", ex);
            showMsg("Failed to resolve address IDs from database.", false);
            return;
        }

        RegistrationResult result = RegionXiService.register(fullName, employeeId, position,
                office.getOfficeId(), email, contact, username, password, confirm,
                provinceId, municipalityId, barangayId, zipCode);
        if (!result.isSuccess()) {
            showMsg(result.getMessage(), false);
            return;
        }

        showMsg(result.getMessage(), true);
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
            success ? javax.swing.JOptionPane.INFORMATION_MESSAGE
                    : javax.swing.JOptionPane.ERROR_MESSAGE);
    }

    private void clearFields() {
        txtFullName.setText("");
        txtEmployeeId.setText("");
        cmbPosition.setSelectedIndex(0);
        cmbProvince.setSelectedIndex(0);
        cmbCityMunicipality.setSelectedIndex(0);
        cmbBarangay.setSelectedIndex(0);
        txtZipCode.setText("");
        txtEmail.setText("");
        txtContact.setText("");
        txtUsername.setText("");
        txtPassword.setText("");
        txtConfirmPassword.setText("");
        if (cmbOffice.getItemCount() > 0) {
            cmbOffice.setSelectedIndex(0);
        }
        try {
            txtRegion.setText(RegionXiService.regionName());
        } catch (SQLException e) {
            ErrorReporter.unexpected("regionName()", e);
            txtRegion.setText("");
        }
    }

    /** @param args the command line arguments */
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
}

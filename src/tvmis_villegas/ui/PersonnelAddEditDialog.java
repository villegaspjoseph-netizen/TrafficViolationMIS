package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Office;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.service.PersonnelService;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.util.ErrorReporter;
import tvmis_villegas.util.InputValidator;
import tvmis_villegas.util.UiNotify;

/**
 * Modal dialog for adding or editing an LTO Region XI personnel record.
 *
 * <p>In {@link Mode#ADD} the dialog collects full registration details and
 * submits them through {@link RegionXiService#register}, which creates the
 * personnel, employee, user, and user_accounts rows in a single transaction
 * with {@code PENDING} status. The account must be approved by an
 * administrator before it becomes active — this preserves the existing
 * admin approval workflow.</p>
 *
 * <p>In {@link Mode#EDIT} the dialog loads an existing personnel record and
 * allows updating editable fields (name, employee number, position, office,
 * email, contact number). Account status changes (activate/deactivate) are
 * handled separately from the Personnel Management panel's action buttons.</p>
 */
public class PersonnelAddEditDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    /** Dialog mode. */
    public enum Mode { ADD, EDIT }

    private final Mode mode;
    private final PersonnelService personnelService = ServiceFactory.getPersonnelService();
    private final int editingPersonnelId;

    // Fields
    private JTextField txtFullName;
    private JTextField txtEmployeeNumber;
    private JTextField txtPosition;
    private JComboBox<OfficeComboItem> cmbOffice;
    private JComboBox<String> cmbDistrict;
    private JTextField txtRegion;          // read-only display
    private JTextField txtEmail;
    private JTextField txtContactNumber;
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JPasswordField txtConfirmPassword;

    private boolean saved = false;

    /**
     * Creates an Add dialog.
     */
    public PersonnelAddEditDialog(java.awt.Window owner) {
        this(owner, Mode.ADD, 0);
    }

    /**
     * Creates an Edit dialog for the given personnel id.
     */
    public PersonnelAddEditDialog(java.awt.Window owner, int personnelId) {
        this(owner, Mode.EDIT, personnelId);
    }

    private PersonnelAddEditDialog(java.awt.Window owner, Mode mode, int personnelId) {
        super(owner, mode == Mode.ADD ? "Add Personnel — LTO Region XI" : "Edit Personnel — LTO Region XI",
              java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        this.mode = mode;
        this.editingPersonnelId = personnelId;
        setSize(720, 620);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(12, 12));
        getRootPane().setBorder(new EmptyBorder(14, 14, 14, 14));
        buildForm();
        if (mode == Mode.EDIT) {
            loadPersonnel(personnelId);
        }
    }

    /* ================= Form Construction ================= */

    private void buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(7, 7, 7, 7);

        int row = 0;

        // Full Name
        txtFullName = new JTextField();
        txtFullName.setFont(UiKit.F_FIELD);
        addFormRow(form, gbc, row++, UiKit.label("Full Name *", true), txtFullName);

        // Employee Number
        txtEmployeeNumber = new JTextField();
        txtEmployeeNumber.setFont(UiKit.F_FIELD);
        addFormRow(form, gbc, row++, UiKit.label("Employee ID Number *", true), txtEmployeeNumber);

        // Position / Designation
        txtPosition = new JTextField();
        txtPosition.setFont(UiKit.F_FIELD);
        addFormRow(form, gbc, row++, UiKit.label("Position / Designation *", true), txtPosition);

        // Office (dropdown loaded from database)
        cmbOffice = new JComboBox<>();
        cmbOffice.setFont(UiKit.F_FIELD);
        cmbOffice.setPreferredSize(new Dimension(0, 36));
        addFormRow(form, gbc, row++, UiKit.label("Assigned LTO Office *", true), cmbOffice);

        // District (dropdown)
        cmbDistrict = new JComboBox<>();
        cmbDistrict.setFont(UiKit.F_FIELD);
        cmbDistrict.setPreferredSize(new Dimension(0, 36));
        addFormRow(form, gbc, row++, UiKit.label("District *", true), cmbDistrict);

        // Region (read-only display)
        txtRegion = new JTextField("REGION XI – DAVAO REGION");
        txtRegion.setFont(UiKit.F_FIELD);
        txtRegion.setEditable(false);
        txtRegion.setBackground(UiKit.SLATE_50);
        addFormRow(form, gbc, row++, UiKit.label("Region", false), txtRegion);

        // Email
        txtEmail = new JTextField();
        txtEmail.setFont(UiKit.F_FIELD);
        addFormRow(form, gbc, row++, UiKit.label("Email Address *", true), txtEmail);

        // Contact Number
        txtContactNumber = new JTextField();
        txtContactNumber.setFont(UiKit.F_FIELD);
        addFormRow(form, gbc, row++, UiKit.label("Contact Number *", true), txtContactNumber);

        // Username (add only; shown but disabled for edit to avoid breaking login)
        txtUsername = new JTextField();
        txtUsername.setFont(UiKit.F_FIELD);
        if (mode == Mode.EDIT) {
            txtUsername.setEditable(false);
            txtUsername.setBackground(UiKit.SLATE_50);
        }
        addFormRow(form, gbc, row++, UiKit.label("Username *" + (mode == Mode.EDIT ? " (read-only)" : ""), true), txtUsername);

        // Password
        txtPassword = new JPasswordField();
        txtPassword.setFont(UiKit.F_FIELD);
        addFormRow(form, gbc, row++, UiKit.label("Password *" + (mode == Mode.EDIT ? " (leave blank to keep current)" : ""), true), txtPassword);

        // Confirm Password
        txtConfirmPassword = new JPasswordField();
        txtConfirmPassword.setFont(UiKit.F_FIELD);
        addFormRow(form, gbc, row++, UiKit.label("Confirm Password *" + (mode == Mode.EDIT ? " (leave blank to keep current)" : ""), true), txtConfirmPassword);

        // Load reference data
        loadOffices();
        loadDistricts();

        // Wire district filter when office changes
        cmbOffice.addActionListener(e -> filterDistrictsByOffice());

        add(form, BorderLayout.CENTER);

        // Action buttons
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnCancel = UiKit.ghostButton("Cancel");
        JButton btnSave = UiKit.primaryButton(mode == Mode.ADD ? "Register Personnel" : "Update Personnel");
        actions.add(btnCancel);
        actions.add(btnSave);
        add(actions, BorderLayout.SOUTH);

        btnCancel.addActionListener(e -> dispose());
        btnSave.addActionListener(e -> save());
    }

    private void addFormRow(JPanel form, GridBagConstraints gbc, int row, JLabel label, java.awt.Component field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.35;
        form.add(label, gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.65;
        form.add(field, gbc);
    }

    /* ================= Reference Data ================= */

    private void loadOffices() {
        cmbOffice.removeAllItems();
        try {
            java.util.List<tvmis_villegas.region.LtoOffice> offices =
                RegionXiService.listOffices();
            for (tvmis_villegas.region.LtoOffice office : offices) {
                cmbOffice.addItem(new OfficeComboItem(office.getOfficeId(), office.getOfficeName()));
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("PersonnelAddEditDialog", ex);
            UiNotify.error(this, "Failed to load LTO offices: " + ex.getMessage(), "Load Error");
        }
    }

    private void loadDistricts() {
        cmbDistrict.removeAllItems();
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT DISTINCT district FROM lto_offices WHERE is_active = 1 ORDER BY district")) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cmbDistrict.addItem(rs.getString("district"));
                }
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("PersonnelAddEditDialog", ex);
        }
    }

    private void filterDistrictsByOffice() {
        OfficeComboItem selected = (OfficeComboItem) cmbOffice.getSelectedItem();
        if (selected == null) return;
        String officeName = selected.name;
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT DISTINCT district FROM lto_offices WHERE office_name = ? AND is_active = 1")) {
            ps.setString(1, officeName);
            try (ResultSet rs = ps.executeQuery()) {
                String current = (String) cmbDistrict.getSelectedItem();
                cmbDistrict.removeAllItems();
                boolean found = false;
                while (rs.next()) {
                    String d = rs.getString("district");
                    cmbDistrict.addItem(d);
                    if (d != null && d.equals(current)) found = true;
                }
                if (!found && cmbDistrict.getItemCount() > 0) {
                    cmbDistrict.setSelectedIndex(0);
                }
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("PersonnelAddEditDialog", ex);
        }
    }

    /* ================= Edit Mode: Load Existing ================= */

    private void loadPersonnel(int personnelId) {
        try {
            tvmis_villegas.model.Personnel p =
                personnelService.findById(personnelId);
            if (p == null) {
                UiNotify.error(this, "Personnel record not found.", "Error");
                dispose();
                return;
            }
            txtFullName.setText(p.getFullName());
            txtEmployeeNumber.setText(p.getEmployeeNumber());
            txtPosition.setText(p.getPosition());
            txtEmail.setText(p.getEmail());
            txtContactNumber.setText(p.getContactNumber());
            txtRegion.setText(p.getRegion());

            // Select office by name
            for (int i = 0; i < cmbOffice.getItemCount(); i++) {
                OfficeComboItem item = cmbOffice.getItemAt(i);
                if (item.name != null && item.name.equals(p.getOfficeName())) {
                    cmbOffice.setSelectedIndex(i);
                    break;
                }
            }

            // Select district
            if (p.getDistrict() != null && !p.getDistrict().isEmpty()) {
                for (int i = 0; i < cmbDistrict.getItemCount(); i++) {
                    if (cmbDistrict.getItemAt(i).equals(p.getDistrict())) {
                        cmbDistrict.setSelectedIndex(i);
                        break;
                    }
                }
            }

            // Load username from users table
            try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                     "SELECT username FROM users WHERE personnel_id = ? LIMIT 1")) {
                ps.setInt(1, personnelId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        txtUsername.setText(rs.getString("username"));
                    }
                }
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("PersonnelAddEditDialog", ex);
            UiNotify.error(this, "Failed to load personnel: " + ex.getMessage(), "Load Error");
        }
    }

    /* ================= Save ================= */

    private void save() {
        List<String> errors = validateInput();
        if (!errors.isEmpty()) {
            UiNotify.validationErrors(this, errors);
            return;
        }

        String fullName = txtFullName.getText().trim();
        String employeeNumber = txtEmployeeNumber.getText().trim();
        String position = txtPosition.getText().trim();
        OfficeComboItem officeItem = (OfficeComboItem) cmbOffice.getSelectedItem();
        String district = (String) cmbDistrict.getSelectedItem();
        String region = txtRegion.getText().trim();
        String email = txtEmail.getText().trim();
        String contact = txtContactNumber.getText().trim();
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        String confirmPassword = new String(txtConfirmPassword.getPassword());

        if (mode == Mode.ADD) {
            // Registration goes through the admin approval workflow (PENDING)
            RegistrationResult result = RegionXiService.register(
                fullName, employeeNumber, position, officeItem.id, email, contact,
                username, password, confirmPassword, "", "", "", "");
            if (result.isSuccess()) {
                UiNotify.success(this, result.getMessage(), "Personnel Registered");
                saved = true;
                dispose();
            } else {
                UiNotify.error(this, result.getMessage(), "Registration Failed");
            }
        } else {
            // Edit: update personnel + employees row
            tvmis_villegas.model.Personnel p = new tvmis_villegas.model.Personnel();
            p.setPersonnelId(editingPersonnelId);
            p.setFullName(fullName);
            p.setContactNumber(contact);
            p.setAddress(region + ", " + district);
            p.setPosition(position);
            p.setOfficeName(officeItem.name);
            p.setEmployeeNumber(employeeNumber);
            p.setEmail(email);

            boolean ok = personnelService.update(p);
            if (ok) {
                // Update office/district in employees table if linked
                updateEmployeeRow(employeeNumber, fullName, position, officeItem.id, email, contact);
                UiNotify.success(this, "Personnel updated successfully.", "Updated");
                saved = true;
                dispose();
            } else {
                UiNotify.error(this, "Failed to update personnel.", "Update Failed");
            }
        }
    }

    private void updateEmployeeRow(String employeeNumber, String fullName, String position,
                                   int officeId, String email, String contact) {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "UPDATE employees SET employee_number = ?, full_name = ?, position = ?, " +
                 "office_id = ?, email = ?, contact_number = ? " +
                 "WHERE personnel_id = ?")) {
            ps.setString(1, employeeNumber);
            ps.setString(2, fullName);
            ps.setString(3, position);
            ps.setInt(4, officeId);
            ps.setString(5, email);
            ps.setString(6, contact);
            ps.setInt(7, editingPersonnelId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            ErrorReporter.unexpected("PersonnelAddEditDialog", ex);
        }
    }

    private List<String> validateInput() {
        List<String> errors = new ArrayList<>();

        String fullName = InputValidator.safe(txtFullName.getText());
        String employeeNumber = InputValidator.safe(txtEmployeeNumber.getText());
        String position = InputValidator.safe(txtPosition.getText());
        String email = InputValidator.safe(txtEmail.getText());
        String contact = InputValidator.safe(txtContactNumber.getText());
        String username = InputValidator.safe(txtUsername.getText());
        String password = new String(txtPassword.getPassword());
        String confirmPassword = new String(txtConfirmPassword.getPassword());

        if (fullName.isEmpty()) errors.add("Full Name is required.");
        if (fullName.length() < 3) errors.add("Please enter the complete Full Name.");
        if (employeeNumber.isEmpty()) errors.add("Employee ID Number is required.");
        if (!employeeNumber.matches("^[A-Za-z0-9._-]{3,30}$")) {
            errors.add("Employee ID Number may contain letters, numbers, dots, dashes and underscores only (3-30 chars).");
        }
        if (position.isEmpty()) errors.add("Position / Designation is required.");
        OfficeComboItem officeItem = (OfficeComboItem) cmbOffice.getSelectedItem();
        if (officeItem == null || officeItem.id <= 0) {
            errors.add("Please select an authorized LTO Region XI Office.");
        }
        String district = (String) cmbDistrict.getSelectedItem();
        if (district == null || district.isEmpty()) {
            errors.add("Please select a District.");
        }
        if (email.isEmpty()) errors.add("Email Address is required.");
        if (!email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            errors.add("Please enter a valid email address.");
        }
        if (contact.isEmpty()) errors.add("Contact Number is required.");
        if (!contact.matches("^[0-9+()\\-\\s]{7,20}$")) {
            errors.add("Please enter a valid contact number.");
        }
        if (username.isEmpty()) errors.add("Username is required.");
        if (!username.matches("^[A-Za-z0-9._-]{4,30}$")) {
            errors.add("Username must be 4-30 characters (letters, numbers, dots, dashes, underscores).");
        }
        if (mode == Mode.ADD) {
            if (password.isEmpty()) errors.add("Password is required.");
            if (password.length() < 8) errors.add("Password must be at least 8 characters.");
            if (!password.equals(confirmPassword)) {
                errors.add("Password and Confirm Password do not match.");
            }
        } else {
            // Edit: if one password field is filled, both must match
            boolean hasPassword = !password.isEmpty() || !confirmPassword.isEmpty();
            if (hasPassword) {
                if (password.length() < 8) errors.add("Password must be at least 8 characters.");
                if (!password.equals(confirmPassword)) {
                    errors.add("Password and Confirm Password do not match.");
                }
            }
        }

        return errors;
    }

    public boolean isSaved() {
        return saved;
    }

    /* ================= Helper Classes ================= */

    private static class OfficeComboItem {
        final int id;
        final String name;
        OfficeComboItem(int id, String name) {
            this.id = id;
            this.name = name;
        }
        @Override
        public String toString() {
            return name;
        }
    }
}

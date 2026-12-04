package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.PersonnelService;
import tvmis_villegas.service.UserService;

/**
 * Personnel Management — Administrator-only panel for managing LTO Region XI
 * personnel accounts.
 *
 * <p>Displays a searchable table of all registered personnel with columns:
 * Personnel ID, Full Name, Employee Number, Position/Rank, Assigned LTO Office,
 * District, Region, Username, Account Status, Registration Date.</p>
 *
 * <p>Functions: Add Personnel, Update Personnel, View Personnel, Activate
 * Account, Deactivate Account, Reset Password, Delete Account (soft deletion
 * only — accounts linked to historical records are never permanently removed).</p>
 *
 * <p>Agents cannot access this panel (enforced in MainApp.isAllowed()).</p>
 */
import tvmis_villegas.util.ErrorReporter;
public class PersonnelManagementPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final PersonnelService personnelDao = ServiceFactory.getPersonnelService();
    private final UserService userDao = ServiceFactory.getUserService();

    private final boolean isAdmin = Session.getInstance().isAdministrator();

    private JTable table;
    private DefaultTableModel model;
    private JTextField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private JButton btnRefresh;
    private JLabel lblEmpty;

    private final String[] COLUMNS = {
        "Personnel ID", "Full Name", "Employee Number", "Position / Rank",
        "Assigned LTO Office", "District", "Region", "Username",
        "Account Status", "Registration Date", "Last Login"
    };

    public PersonnelManagementPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Header with section styling
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setOpaque(false);
        header.add(UiKit.sectionHeader("Personnel Management — LTO Region XI",
            "Manage all authorized LTO personnel accounts for Region XI – Davao Region"), BorderLayout.WEST);
        lblEmpty = new JLabel("");
        lblEmpty.setFont(UiKit.F_LABEL);
        lblEmpty.setForeground(UiKit.TEXT_MUTED);
        header.add(lblEmpty, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        txtSearch = new PlaceholderTextField("Search personnel by name, employee number, username...");
        txtSearch.setPreferredSize(new Dimension(360, 36));
        UiKit.setFieldHeight(txtSearch);

        cmbStatusFilter = new JComboBox<>(new String[]{"All Status", "ACTIVE", "INACTIVE", "PENDING", "REJECTED"});
        cmbStatusFilter.setPreferredSize(new Dimension(140, 36));
        UiKit.setFieldHeight(cmbStatusFilter);

        JButton btnAdd = UiKit.primaryButton("Add Personnel");
        JButton btnUpdate = UiKit.primaryButton("Update Personnel");
        JButton btnActivate = UiKit.successButton("Activate Account");
        JButton btnDeactivate = UiKit.dangerButton("Deactivate Account");
        JButton btnSuspend = UiKit.dangerButton("Suspend Account");
        JButton btnReactivate = UiKit.successButton("Reactivate Account");
        JButton btnReset = UiKit.ghostButton("Reset Password");
        JButton btnDelete = UiKit.dangerButton("Delete (Soft)");
        btnRefresh = UiKit.ghostButton("Refresh");

        toolbar.add(txtSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(btnAdd);
        toolbar.add(btnUpdate);
        toolbar.add(btnActivate);
        toolbar.add(btnDeactivate);
        toolbar.add(btnSuspend);
        toolbar.add(btnReactivate);
        toolbar.add(btnReset);
        toolbar.add(btnDelete);
        toolbar.add(btnRefresh);

        // Agent / non-admin: hide admin-only actions
        if (!isAdmin) {
            btnAdd.setVisible(false);
            btnUpdate.setVisible(false);
            btnActivate.setVisible(false);
            btnDeactivate.setVisible(false);
            btnReset.setVisible(false);
            btnDelete.setVisible(false);
            btnSuspend.setVisible(false);
            btnReactivate.setVisible(false);
            cmbStatusFilter.setVisible(false);
        }

        add(toolbar, BorderLayout.NORTH);

        // Table
        model = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        add(scroll, BorderLayout.CENTER);

        // Bottom action bar
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(6, 0, 4, 0));
        add(bottom, BorderLayout.SOUTH);

        // Button actions
        btnAdd.addActionListener(e -> openPersonnelDialog(-1));
        btnUpdate.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int id = (Integer) model.getValueAt(row, 0);
            openPersonnelDialog(id);
        });
        btnActivate.addActionListener(e -> toggleAccount(true));
        btnDeactivate.addActionListener(e -> toggleAccount(false));
        btnSuspend.addActionListener(e -> suspendAccount());
        btnReactivate.addActionListener(e -> reactivateAccount());
        btnReset.addActionListener(e -> resetPassword());
        btnDelete.addActionListener(e -> softDelete());
        btnRefresh.addActionListener(e -> loadTable());
        cmbStatusFilter.addActionListener(e -> loadTable());
        txtSearch.addActionListener(e -> loadTable());
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
        });

        loadTable();
    }

    /* ================= Table Loading ================= */

    private void loadTable() {
        model.setRowCount(0);
        try {
            String keyword = txtSearch.getText().trim();
            String status = (String) cmbStatusFilter.getSelectedItem();
            if ("All Status".equals(status)) status = null;

            List<Personnel> list = (keyword.isEmpty() && status == null)
                ? personnelDao.findAll()
                : personnelDao.search(keyword != null ? keyword : "");

            int shown = 0;
            for (Personnel p : list) {
                int pid = p.getPersonnelId();
                boolean isActive = userDao.isActiveByPersonnel(pid);
                String statusText = isActive ? "ACTIVE" : "INACTIVE";
                if (status != null && !status.equals(statusText)) continue;

                model.addRow(new Object[]{
                    pid,
                    p.getFullName(),
                    "", // employee number — enriched below
                    p.getPosition(),
                    "", // office branch — enriched below
                    "", // district — enriched below
                    "REGION XI – DAVAO REGION",
                    "", // username — enriched below
                    statusText,
                    "",  // registration date — enriched below
                    "" // last login — enriched below
                });
                shown++;
            }

            enrichRows();

            lblEmpty.setText(shown == 0 ? "No personnel records found." : "");
            table.setVisible(model.getRowCount() > 0);
            lblEmpty.setVisible(model.getRowCount() == 0);
        } catch (Exception ex) {
            lblEmpty.setText("Error loading personnel: " + ex.getMessage());
            lblEmpty.setVisible(true);
            ErrorReporter.unexpected("UI", ex);
        }
    }

    /** Enrich already-added rows with employee_number, office, username from DB. */
    private void enrichRows() {
        try (java.sql.Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.Statement s = c.createStatement();
             java.sql.ResultSet rs = s.executeQuery(
                 "SELECT p.personnel_id, e.employee_number, o.office_name, o.province, " +
                 "o.city_municipality, u.username, u.is_active, p.last_login " +
                 "FROM personnel p " +
                 "LEFT JOIN employees e ON e.personnel_id = p.personnel_id " +
                 "LEFT JOIN lto_offices o ON o.office_id = e.office_id " +
                 "LEFT JOIN users u ON u.personnel_id = p.personnel_id")) {
            while (rs.next()) {
                int pid = rs.getInt("personnel_id");
                for (int r = 0; r < model.getRowCount(); r++) {
                    if (model.getValueAt(r, 0).equals(pid)) {
                        model.setValueAt(rs.getString("employee_number") == null ? "—" : rs.getString("employee_number"), r, 2);
                        model.setValueAt(rs.getString("office_name") == null ? "—" : rs.getString("office_name"), r, 4);
                        String prov = rs.getString("province");
                        String city = rs.getString("city_municipality");
                        model.setValueAt((prov == null ? "—" : prov) + " / " + (city == null ? "—" : city), r, 5);
                        model.setValueAt(rs.getString("username") == null ? "—" : rs.getString("username"), r, 7);
                        model.setValueAt(rs.getBoolean("is_active") ? "ACTIVE" : "INACTIVE", r, 8);
                        java.sql.Timestamp ll = rs.getTimestamp("last_login");
                        model.setValueAt(ll == null ? "Never" : ll.toLocalDateTime().toString(), r, 10);
                        break;
                    }
                }
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }
    }

    /* ================= Dialogs ================= */

    private void openPersonnelDialog(int personnelId) {
        JDialog d = new JDialog();
        d.setTitle(personnelId < 0 ? "Add Personnel" : "Update Personnel");
        d.setSize(560, 480);
        d.setLocationRelativeTo(this);
        d.setModal(true);
        d.setLayout(new BorderLayout(12, 12));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        // Header
        d.add(UiKit.sectionHeader(personnelId < 0 ? "Add New Personnel" : "Update Personnel Record",
            personnelId < 0
                ? "Create a new LTO Region XI personnel account (starts as PENDING)"
                : "Update existing personnel information"), BorderLayout.NORTH);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(0, 0, 8, 0));

        PlaceholderTextField txtName = new PlaceholderTextField("Full Name");
        PlaceholderTextField txtEmployeeNo = new PlaceholderTextField("Employee Number");
        JComboBox<String> cmbPosition = new JComboBox<>(new String[]{"",
            "Administrator", "LTO Field Officer", "LTO Traffic Enforcer", "LTO REGIONAL PERSONNEL"});
        PlaceholderTextField txtOffice = new PlaceholderTextField("Assigned LTO Office");
        PlaceholderTextField txtDistrict = new PlaceholderTextField("District");
        PlaceholderTextField txtContact = new PlaceholderTextField("Contact Number");
        PlaceholderTextField txtUsername = new PlaceholderTextField("Username");
        PlaceholderTextField txtPassword = new PlaceholderTextField("Password (for new accounts)");
        PlaceholderTextField txtConfirm = new PlaceholderTextField("Confirm Password");

        UiKit.setFieldHeight(txtName);
        UiKit.setFieldHeight(txtEmployeeNo);
        UiKit.setFieldHeight(cmbPosition);
        UiKit.setFieldHeight(txtOffice);
        UiKit.setFieldHeight(txtDistrict);
        UiKit.setFieldHeight(txtContact);
        UiKit.setFieldHeight(txtUsername);
        UiKit.setFieldHeight(txtPassword);
        UiKit.setFieldHeight(txtConfirm);

        form.add(UiKit.formGroup("Full Name *", txtName));
        form.add(UiKit.formGroup("Employee Number *", txtEmployeeNo));
        form.add(UiKit.formGroup("Position / Rank *", cmbPosition));
        form.add(UiKit.formGroup("Assigned LTO Office", txtOffice));
        form.add(UiKit.formGroup("District", txtDistrict));
        form.add(UiKit.formGroup("Contact Number", txtContact));
        form.add(UiKit.formGroup("Username *", txtUsername));
        form.add(UiKit.formGroup("Password", txtPassword));
        form.add(UiKit.formGroup("Confirm Password", txtConfirm));

        if (personnelId >= 0) {
            // Load existing data
            try {
                java.sql.Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
                java.sql.PreparedStatement ps = c.prepareStatement(
                    "SELECT p.full_name, e.employee_number, p.position, o.office_name, " +
                    "o.province, o.city_municipality, p.contact_number, u.username " +
                    "FROM personnel p " +
                    "LEFT JOIN employees e ON e.personnel_id = p.personnel_id " +
                    "LEFT JOIN lto_offices o ON o.office_id = e.office_id " +
                    "LEFT JOIN users u ON u.personnel_id = p.personnel_id " +
                    "WHERE p.personnel_id = ?");
                ps.setInt(1, personnelId);
                java.sql.ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    txtName.setText(rs.getString("full_name"));
                    txtEmployeeNo.setText(rs.getString("employee_number") == null ? "" : rs.getString("employee_number"));
                    String pos = rs.getString("position");
                    for (int i = 0; i < cmbPosition.getItemCount(); i++) {
                        if (pos != null && pos.equals(cmbPosition.getItemAt(i))) {
                            cmbPosition.setSelectedIndex(i);
                            break;
                        }
                    }
                    txtOffice.setText(rs.getString("office_name") == null ? "" : rs.getString("office_name"));
                    String prov = rs.getString("province");
                    String city = rs.getString("city_municipality");
                    txtDistrict.setText(((prov == null ? "" : prov) + (city == null ? "" : " / " + city)));
                    txtContact.setText(rs.getString("contact_number") == null ? "" : rs.getString("contact_number"));
                    txtUsername.setText(rs.getString("username") == null ? "" : rs.getString("username"));
                }
                rs.close();
                ps.close();
                c.close();
            } catch (SQLException ex) {
                ErrorReporter.unexpected("UI", ex);
            }
            txtPassword.setVisible(false);
            txtConfirm.setVisible(false);
        }

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnSave = UiKit.primaryButton(personnelId < 0 ? "Create Account" : "Save Changes");
        JButton btnCancel = UiKit.ghostButton("Cancel");
        actions.add(btnCancel);
        actions.add(btnSave);

        btnCancel.addActionListener(e -> d.dispose());
        btnSave.addActionListener(e -> {
            String name = txtName.getText().trim();
            String employeeNo = txtEmployeeNo.getText().trim();
            String position = (String) cmbPosition.getSelectedItem();
            String office = txtOffice.getText().trim();
            String district = txtDistrict.getText().trim();
            String contact = txtContact.getText().trim();
            String username = txtUsername.getText().trim();
            String password = txtPassword.getText().trim();

            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Full Name is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (employeeNo.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Employee Number is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (position == null || position.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Position / Rank is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (username.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Username is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                boolean ok;
                if (personnelId < 0) {
                    if (password.isEmpty()) {
                        JOptionPane.showMessageDialog(d, "Password is required for new accounts.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    if (!password.equals(txtConfirm.getText().trim())) {
                        JOptionPane.showMessageDialog(d, "Passwords do not match.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    ok = personnelDao.save(name, contact, "", position);
                    if (!ok) {
                        JOptionPane.showMessageDialog(d, "Failed to create personnel record.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    int newPid = -1;
                    try (java.sql.Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
                         java.sql.PreparedStatement ps = c.prepareStatement(
                             "SELECT personnel_id FROM personnel WHERE full_name = ? ORDER BY personnel_id DESC LIMIT 1")) {
                        ps.setString(1, name);
                        java.sql.ResultSet rs = ps.executeQuery();
                        if (rs.next()) newPid = rs.getInt("personnel_id");
                    }
                    if (newPid < 0) {
                        JOptionPane.showMessageDialog(d, "Could not retrieve new personnel ID.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    int roleId = getRoleId(position);
                    ok = userDao.createUser(newPid, username, password, roleId);
                    if (!ok) {
                        JOptionPane.showMessageDialog(d, "Failed to create user account.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    JOptionPane.showMessageDialog(d, "Personnel account created successfully. Status: PENDING (awaits administrator approval).",
                        "Created", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    ok = personnelDao.update(personnelId, name, contact, "", position);
                    if (!ok) {
                        JOptionPane.showMessageDialog(d, "Failed to update personnel record.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    JOptionPane.showMessageDialog(d, "Personnel record updated successfully.", "Updated", JOptionPane.INFORMATION_MESSAGE);
                }
                loadTable();
                d.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(d, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                ErrorReporter.unexpected("UI", ex);
            }
        });

        d.add(form, BorderLayout.CENTER);
        d.add(actions, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    /* ================= Account Actions ================= */

    private void toggleAccount(boolean activate) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int pid = (Integer) model.getValueAt(row, 0);
        String name = String.valueOf(model.getValueAt(row, 1));
        int uid = userDao.getUserIdByPersonnel(pid);
        if (uid <= 0) {
            JOptionPane.showMessageDialog(this, "No user account linked to this personnel.", "No Account", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String action = activate ? "activate" : "deactivate";
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to " + action + " the account for \"" + name + "\"?",
            "Confirm " + capitalize(action), JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        boolean ok = userDao.setActive(uid, activate);
        if (ok) {
            JOptionPane.showMessageDialog(this, "Account " + action + "d successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadTable();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to " + action + " account.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void suspendAccount() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int pid = (Integer) model.getValueAt(row, 0);
        String name = String.valueOf(model.getValueAt(row, 1));
        String status = String.valueOf(model.getValueAt(row, 8));
        if ("SUSPENDED".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "This account is already suspended.", "Already Suspended", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
            "Suspend the account for \"" + name + "\"?\n\nThe personnel will not be able to sign in to TVMIS.",
            "Confirm Suspend", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int uid = userDao.getUserIdByPersonnel(pid);
        if (uid <= 0) {
            JOptionPane.showMessageDialog(this, "No user account linked to this personnel.", "No Account", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Need account_id from user_accounts. Get it via username.
        String username = String.valueOf(model.getValueAt(row, 7));
        int accountId = getAccountIdByUsername(username);
        if (accountId < 0) {
            JOptionPane.showMessageDialog(this, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int adminId = Session.getInstance().getPersonnelId();
        tvmis_villegas.region.RegistrationResult result = tvmis_villegas.region.RegionXiService.suspend(accountId, adminId);
        if (result.isSuccess()) {
            tvmis_villegas.service.ServiceFactory.getActivityLogService().log(adminId, "SUSPEND_ACCOUNT", "user_accounts", accountId, null, "ACTIVE → SUSPENDED for " + name);
            JOptionPane.showMessageDialog(this, result.getMessage(), "Suspended", JOptionPane.INFORMATION_MESSAGE);
            loadTable();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Suspend Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void reactivateAccount() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int pid = (Integer) model.getValueAt(row, 0);
        String name = String.valueOf(model.getValueAt(row, 1));
        String status = String.valueOf(model.getValueAt(row, 8));
        if (!"SUSPENDED".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Only suspended accounts can be reactivated.", "Not Suspended", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
            "Reactivate the account for \"" + name + "\"?\n\nThe personnel will be able to sign in to TVMIS again.",
            "Confirm Reactivate", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int uid = userDao.getUserIdByPersonnel(pid);
        if (uid <= 0) {
            JOptionPane.showMessageDialog(this, "No user account linked to this personnel.", "No Account", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String username = String.valueOf(model.getValueAt(row, 7));
        int accountId = getAccountIdByUsername(username);
        if (accountId < 0) {
            JOptionPane.showMessageDialog(this, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int adminId = Session.getInstance().getPersonnelId();
        tvmis_villegas.region.RegistrationResult result = tvmis_villegas.region.RegionXiService.reactivate(accountId, adminId);
        if (result.isSuccess()) {
            tvmis_villegas.service.ServiceFactory.getActivityLogService().log(adminId, "REACTIVATE_ACCOUNT", "user_accounts", accountId, null, "SUSPENDED → ACTIVE for " + name);
            JOptionPane.showMessageDialog(this, result.getMessage(), "Reactivated", JOptionPane.INFORMATION_MESSAGE);
            loadTable();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Reactivate Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private int getAccountIdByUsername(String username) {
        try (java.sql.Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = c.prepareStatement(
                 "SELECT ua.account_id FROM user_accounts ua JOIN users u ON ua.user_id = u.user_id WHERE u.username = ?")) {
            ps.setString(1, username);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException ex) {
            tvmis_villegas.util.ErrorReporter.unexpected("UI", ex);
        }
        return -1;
    }

    private void resetPassword() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int pid = (Integer) model.getValueAt(row, 0);
        String name = String.valueOf(model.getValueAt(row, 1));
        int uid = userDao.getUserIdByPersonnel(pid);
        if (uid <= 0) {
            JOptionPane.showMessageDialog(this, "No user account linked to this personnel.", "No Account", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String newPass = JOptionPane.showInputDialog(this, "Enter new password for \"" + name + "\":",
            "Reset Password", JOptionPane.PLAIN_MESSAGE);
        if (newPass == null || newPass.trim().isEmpty()) return;
        boolean ok = userDao.updatePassword(uid, newPass.trim());
        if (ok) {
            JOptionPane.showMessageDialog(this, "Password reset successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Failed to reset password.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void softDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int pid = (Integer) model.getValueAt(row, 0);
        String name = String.valueOf(model.getValueAt(row, 1));
        int confirm = JOptionPane.showConfirmDialog(this,
            "Soft-delete will deactivate the account and mark it as inactive. "
            + "Records linked to this personnel will be preserved.\n\nProceed?",
            "Confirm Soft Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int uid = userDao.getUserIdByPersonnel(pid);
        boolean ok = uid > 0 && userDao.setActive(uid, false);
        if (ok) {
            JOptionPane.showMessageDialog(this, "Account soft-deleted (deactivated).", "Deleted", JOptionPane.INFORMATION_MESSAGE);
            loadTable();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to soft-delete account.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /* ================= Helpers ================= */

    private int getRoleId(String position) {
        switch (position) {
            case "Administrator": return 1;
            case "LTO Field Officer": return 2;
            case "LTO Traffic Enforcer": return 3;
            case "LTO REGIONAL PERSONNEL": return 4;
            default: return 2;
        }
    }

    private String capitalize(String s) {
        return s == null ? "" : s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}

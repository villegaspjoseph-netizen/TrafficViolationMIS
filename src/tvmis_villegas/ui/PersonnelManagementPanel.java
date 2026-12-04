package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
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
import javax.swing.table.TableRowSorter;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.PersonnelService;
import tvmis_villegas.service.UserService;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.ErrorReporter;

/**
 * Personnel Management — Administrator-only panel for managing LTO Region XI
 * personnel accounts with database-driven statistics, full CRUD operations,
 * and account approval workflow.
 *
 * <p>Features:</p>
 * <ul>
 *   <li>Stat cards: Total Personnel, Approved, Pending Approval, Inactive</li>
 *   <li>Toolbar: Search, Status Filter, Refresh, View Details, Approve, Reject, Activate/Deactivate</li>
 *   <li>Table: All personnel columns with status badges</li>
 *   <li>View Details dialog with approve/reject/deactivate actions</li>
 *   <li>All operations update MySQL and record audit logs</li>
 * </ul>
 *
 * <p>Agents cannot access this panel (enforced in MainApp.isAllowed()).</p>
 */
public class PersonnelManagementPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final PersonnelService personnelDao = ServiceFactory.getPersonnelService();
    private final UserService userDao = ServiceFactory.getUserService();
    private final boolean isAdmin = Session.getInstance().isAdministrator();

    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField txtSearch;
    private JComboBox<String> cmbStatusFilter;

    // Stat card value labels
    private JLabel statTotalVal;
    private JLabel statApprovedVal;
    private JLabel statPendingVal;
    private JLabel statInactiveVal;

    private final String[] COLUMNS = {
        "Personnel ID", "Full Name", "Employee Number", "Position / Rank",
        "Assigned LTO Office", "District", "Region", "Username",
        "Account Status", "Registration Date", "Last Login"
    };

    public PersonnelManagementPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ================= HEADER =================
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        header.add(UiKit.sectionHeader("Personnel Management",
            "Manage authorized LTO Region XI personnel and account access."), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        // ================= STAT CARDS =================
        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.setBorder(new EmptyBorder(0, 0, 10, 0));

        Object[] c1 = UiKit.statCardWithValue("Total Personnel", "0", UiKit.NAVY);
        statTotalVal = (JLabel) c1[1];
        Object[] c2 = UiKit.statCardWithValue("Approved Personnel", "0", UiKit.EMERALD_700);
        statApprovedVal = (JLabel) c2[1];
        Object[] c3 = UiKit.statCardWithValue("Pending Approval", "0", UiKit.AMBER_800);
        statPendingVal = (JLabel) c3[1];
        Object[] c4 = UiKit.statCardWithValue("Inactive Personnel", "0", UiKit.SLATE_500);
        statInactiveVal = (JLabel) c4[1];

        stats.add((JPanel) c1[0]);
        stats.add((JPanel) c2[0]);
        stats.add((JPanel) c3[0]);
        stats.add((JPanel) c4[0]);
        add(stats, BorderLayout.NORTH);

        // ================= TOOLBAR =================
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        txtSearch = new PlaceholderTextField("Search personnel by name, employee number, username...");
        txtSearch.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(txtSearch);

        cmbStatusFilter = new JComboBox<>(new String[]{"All Status", "ACTIVE", "INACTIVE", "PENDING", "REJECTED", "SUSPENDED"});
        cmbStatusFilter.setPreferredSize(new Dimension(150, 36));
        UiKit.setFieldHeight(cmbStatusFilter);

        JButton btnRefresh = UiKit.ghostButton("Refresh", Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));
        JButton btnViewDetails = UiKit.primaryButton("View Details", Icons.get(Icons.Kind.ID_CARD, 16, UiKit.WHITE));
        JButton btnApprove = UiKit.successButton("Approve", Icons.get(Icons.Kind.SUCCESS, 16, UiKit.WHITE));
        JButton btnReject = UiKit.dangerButton("Reject", Icons.get(Icons.Kind.WARNING, 16, UiKit.WHITE));
        JButton btnActivate = UiKit.successButton("Activate", Icons.get(Icons.Kind.SUCCESS, 16, UiKit.WHITE));
        JButton btnDeactivate = UiKit.dangerButton("Deactivate", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));

        toolbar.add(txtSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(btnRefresh);
        toolbar.add(btnViewDetails);
        toolbar.add(btnApprove);
        toolbar.add(btnReject);
        toolbar.add(btnActivate);
        toolbar.add(btnDeactivate);

        add(toolbar, BorderLayout.NORTH);

        // ================= TABLE =================
        model = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        table.getColumnModel().getColumn(0).setPreferredWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(130);
        table.getColumnModel().getColumn(5).setPreferredWidth(100);
        table.getColumnModel().getColumn(6).setPreferredWidth(120);
        table.getColumnModel().getColumn(7).setPreferredWidth(100);
        table.getColumnModel().getColumn(8).setPreferredWidth(100);
        table.getColumnModel().getColumn(9).setPreferredWidth(130);
        table.getColumnModel().getColumn(10).setPreferredWidth(130);

        table.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        add(scroll, BorderLayout.CENTER);

        // ================= BUTTON ACTIONS =================
        btnRefresh.addActionListener(e -> { loadStatistics(); loadTable(); });
        btnViewDetails.addActionListener(e -> viewDetails());
        btnApprove.addActionListener(e -> approveSelected());
        btnReject.addActionListener(e -> rejectSelected());
        btnActivate.addActionListener(e -> toggleAccount(true));
        btnDeactivate.addActionListener(e -> toggleAccount(false));
        txtSearch.addActionListener(e -> loadTable());
        cmbStatusFilter.addActionListener(e -> loadTable());
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
        });

        loadStatistics();
        loadTable();
    }

    /* ================= Statistics ================= */

    private void loadStatistics() {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection()) {
            statTotalVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM personnel")));
            statApprovedVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM personnel p JOIN employees e ON e.personnel_id = p.personnel_id "
                + "JOIN user_accounts ua ON ua.employee_id = e.employee_id WHERE ua.account_status = 'ACTIVE'")));
            statPendingVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM personnel p JOIN employees e ON e.personnel_id = p.personnel_id "
                + "JOIN user_accounts ua ON ua.employee_id = e.employee_id WHERE ua.account_status = 'PENDING'")));
            statInactiveVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM personnel p JOIN employees e ON e.personnel_id = p.personnel_id "
                + "JOIN user_accounts ua ON ua.employee_id = e.employee_id WHERE ua.account_status IN ('INACTIVE','SUSPENDED','REJECTED')")));
        } catch (SQLException ex) {
            statTotalVal.setText("—");
            statApprovedVal.setText("—");
            statPendingVal.setText("—");
            statInactiveVal.setText("—");
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private static int count(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }

    /* ================= Table Loading ================= */

    private void loadTable() {
        model.setRowCount(0);
        try {
            String raw = txtSearch.getText().trim();
            String keyword = raw.equals(((PlaceholderTextField) txtSearch).getPlaceholder()) ? "" : raw;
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

                int uid = userDao.getUserIdByPersonnel(pid);
                String username = uid > 0 ? getUsernameByUserId(uid) : "-";
                String regDate = uid > 0 ? getRegistrationDate(uid) : "—";
                String lastLogin = uid > 0 ? getLastLogin(pid) : "—";

                model.addRow(new Object[]{
                    pid,
                    p.getFullName(),
                    p.getEmployeeNumber().isEmpty() ? "—" : p.getEmployeeNumber(),
                    p.getPosition().isEmpty() ? "—" : p.getPosition(),
                    p.getOfficeName().isEmpty() ? "—" : p.getOfficeName(),
                    p.getDistrict().isEmpty() ? "—" : p.getDistrict(),
                    p.getRegion().isEmpty() ? "REGION XI – DAVAO REGION" : p.getRegion(),
                    username,
                    statusText,
                    regDate,
                    lastLogin
                });
                shown++;
            }

            table.setVisible(model.getRowCount() > 0);
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private String getUsernameByUserId(int userId) {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT username FROM users WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("username");
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "-";
    }

    private String getRegistrationDate(int userId) {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT ua.created_at FROM user_accounts ua JOIN users u ON ua.user_id = u.user_id WHERE u.user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getTimestamp("created_at") != null) {
                    return rs.getTimestamp("created_at").toLocalDateTime().toString();
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    private String getLastLogin(int personnelId) {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT p.last_login FROM personnel p WHERE p.personnel_id = ?")) {
            ps.setInt(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getTimestamp("last_login") != null) {
                    return rs.getTimestamp("last_login").toLocalDateTime().toString();
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    /* ================= View Details ================= */

    private void viewDetails() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        int pid = (Integer) model.getValueAt(modelRow, 0);
        String name = String.valueOf(model.getValueAt(modelRow, 1));
        String empNo = String.valueOf(model.getValueAt(modelRow, 2));
        String position = String.valueOf(model.getValueAt(modelRow, 3));
        String office = String.valueOf(model.getValueAt(modelRow, 4));
        String district = String.valueOf(model.getValueAt(modelRow, 5));
        String region = String.valueOf(model.getValueAt(modelRow, 6));
        String username = String.valueOf(model.getValueAt(modelRow, 7));
        String status = String.valueOf(model.getValueAt(modelRow, 8));
        String regDate = String.valueOf(model.getValueAt(modelRow, 9));
        String lastLogin = String.valueOf(model.getValueAt(modelRow, 10));

        JDialog d = new JDialog();
        d.setTitle("Personnel Details — " + name);
        d.setSize(560, 480);
        d.setLocationRelativeTo(this);
        d.setModal(true);
        d.setLayout(new BorderLayout(12, 12));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(0, 0, 8, 0));

        addDetailRow(form, "Personnel ID", String.valueOf(pid));
        addDetailRow(form, "Full Name", name);
        addDetailRow(form, "Employee Number", empNo);
        addDetailRow(form, "Position / Rank", position);
        addDetailRow(form, "Assigned LTO Office", office);
        addDetailRow(form, "District", district);
        addDetailRow(form, "Region", region);
        addDetailRow(form, "Username", username);
        addDetailRow(form, "Account Status", status);
        addDetailRow(form, "Registration Date", regDate);
        addDetailRow(form, "Last Login", lastLogin);

        d.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnClose = UiKit.ghostButton("Close");
        JButton btnApprove = UiKit.successButton("Approve");
        JButton btnReject = UiKit.dangerButton("Reject");
        JButton btnDeactivate = UiKit.dangerButton("Deactivate");

        btnClose.addActionListener(e -> d.dispose());
        btnApprove.addActionListener(e -> {
            if (!"PENDING".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(d, "Only pending accounts can be approved.", "Invalid Action",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int adminId = Session.getInstance().getPersonnelId();
            int accountId = getAccountIdByPersonnel(pid);
            if (accountId < 0) {
                JOptionPane.showMessageDialog(d, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            RegistrationResult result = RegionXiService.approve(accountId, adminId);
            if (result.isSuccess()) {
                tvmis_villegas.service.ServiceFactory.getActivityLogService().log(adminId, "APPROVE_PERSONNEL",
                    "user_accounts", accountId, null, "PENDING → ACTIVE for " + name);
                JOptionPane.showMessageDialog(d, result.getMessage(), "Approved", JOptionPane.INFORMATION_MESSAGE);
                d.dispose();
                loadStatistics();
                loadTable();
            } else {
                JOptionPane.showMessageDialog(d, result.getMessage(), "Approval Failed", JOptionPane.ERROR_MESSAGE);
            }
        });
        btnReject.addActionListener(e -> {
            if (!"PENDING".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(d, "Only pending accounts can be rejected.", "Invalid Action",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            String reason = JOptionPane.showInputDialog(d, "Enter rejection reason:", "Reject Account",
                JOptionPane.QUESTION_MESSAGE);
            if (reason == null || reason.trim().isEmpty()) {
                JOptionPane.showMessageDialog(d, "A rejection reason is required.", "Validation Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            int adminId = Session.getInstance().getPersonnelId();
            int accountId = getAccountIdByPersonnel(pid);
            if (accountId < 0) {
                JOptionPane.showMessageDialog(d, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            RegistrationResult result = RegionXiService.reject(accountId, adminId, reason.trim());
            if (result.isSuccess()) {
                tvmis_villegas.service.ServiceFactory.getActivityLogService().log(adminId, "REJECT_PERSONNEL",
                    "user_accounts", accountId, null, "PENDING → REJECTED for " + name + ". Reason: " + reason);
                JOptionPane.showMessageDialog(d, result.getMessage(), "Rejected", JOptionPane.INFORMATION_MESSAGE);
                d.dispose();
                loadStatistics();
                loadTable();
            } else {
                JOptionPane.showMessageDialog(d, result.getMessage(), "Rejection Failed", JOptionPane.ERROR_MESSAGE);
            }
        });
        btnDeactivate.addActionListener(e -> {
            if (!"ACTIVE".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(d, "Only active accounts can be deactivated.", "Invalid Action",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(d,
                "Deactivate account for \"" + name + "\"?", "Confirm Deactivate",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;
            int adminId = Session.getInstance().getPersonnelId();
            int accountId = getAccountIdByPersonnel(pid);
            if (accountId < 0) {
                JOptionPane.showMessageDialog(d, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            RegistrationResult result = RegionXiService.suspend(accountId, adminId);
            if (result.isSuccess()) {
                tvmis_villegas.service.ServiceFactory.getActivityLogService().log(adminId, "DEACTIVATE_PERSONNEL",
                    "user_accounts", accountId, null, "ACTIVE → SUSPENDED for " + name);
                JOptionPane.showMessageDialog(d, result.getMessage(), "Deactivated", JOptionPane.INFORMATION_MESSAGE);
                d.dispose();
                loadStatistics();
                loadTable();
            } else {
                JOptionPane.showMessageDialog(d, result.getMessage(), "Deactivation Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Enable/disable admin buttons based on status
        btnApprove.setEnabled("PENDING".equalsIgnoreCase(status) && isAdmin);
        btnReject.setEnabled("PENDING".equalsIgnoreCase(status) && isAdmin);
        btnDeactivate.setEnabled("ACTIVE".equalsIgnoreCase(status) && isAdmin);

        actions.add(btnClose);
        if (isAdmin) {
            actions.add(btnApprove);
            actions.add(btnReject);
            actions.add(btnDeactivate);
        }
        d.add(actions, BorderLayout.SOUTH);

        d.setVisible(true);
    }

    private void addDetailRow(JPanel form, String label, String value) {
        JLabel lab = new JLabel(label);
        lab.setFont(UiKit.lato(Font.BOLD, 11f));
        lab.setForeground(UiKit.SLATE_500);
        form.add(lab);
        JLabel val = new JLabel(value);
        val.setFont(UiKit.F_MONO);
        val.setForeground(UiKit.SLATE_900);
        form.add(val);
    }

    private int getAccountIdByPersonnel(int personnelId) {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT ua.account_id FROM user_accounts ua JOIN employees e ON ua.employee_id = e.employee_id "
                 + "WHERE e.personnel_id = ?")) {
            ps.setInt(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return -1;
    }

    /* ================= Account Actions ================= */

    private void approveSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        int pid = (Integer) model.getValueAt(modelRow, 0);
        String name = String.valueOf(model.getValueAt(modelRow, 1));
        String status = String.valueOf(model.getValueAt(modelRow, 8));

        if (!"PENDING".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Only pending accounts can be approved.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "Approve account for \"" + name + "\"?\nThe personnel will be able to sign in to TVMIS.",
            "Confirm Approve", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        int accountId = getAccountIdByPersonnel(pid);
        if (accountId < 0) {
            JOptionPane.showMessageDialog(this, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        RegistrationResult result = RegionXiService.approve(accountId, adminId);
        if (result.isSuccess()) {
            tvmis_villegas.service.ServiceFactory.getActivityLogService().log(adminId, "APPROVE_PERSONNEL",
                "user_accounts", accountId, null, "PENDING → ACTIVE for " + name);
            JOptionPane.showMessageDialog(this, result.getMessage(), "Approved", JOptionPane.INFORMATION_MESSAGE);
            loadStatistics();
            loadTable();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Approval Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void rejectSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        int pid = (Integer) model.getValueAt(modelRow, 0);
        String name = String.valueOf(model.getValueAt(modelRow, 1));
        String status = String.valueOf(model.getValueAt(modelRow, 8));

        if (!"PENDING".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Only pending accounts can be rejected.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        String reason = JOptionPane.showInputDialog(this, "Enter rejection reason for \"" + name + "\":",
            "Reject Account", JOptionPane.QUESTION_MESSAGE);
        if (reason == null || reason.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "A rejection reason is required.", "Validation Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        int adminId = Session.getInstance().getPersonnelId();
        int accountId = getAccountIdByPersonnel(pid);
        if (accountId < 0) {
            JOptionPane.showMessageDialog(this, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        RegistrationResult result = RegionXiService.reject(accountId, adminId, reason.trim());
        if (result.isSuccess()) {
            tvmis_villegas.service.ServiceFactory.getActivityLogService().log(adminId, "REJECT_PERSONNEL",
                "user_accounts", accountId, null, "PENDING → REJECTED for " + name + ". Reason: " + reason);
            JOptionPane.showMessageDialog(this, result.getMessage(), "Rejected", JOptionPane.INFORMATION_MESSAGE);
            loadStatistics();
            loadTable();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Rejection Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void toggleAccount(boolean activate) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        int pid = (Integer) model.getValueAt(modelRow, 0);
        String name = String.valueOf(model.getValueAt(modelRow, 1));
        String status = String.valueOf(model.getValueAt(modelRow, 8));

        String action = activate ? "activate" : "deactivate";
        if (activate && !"INACTIVE".equalsIgnoreCase(status) && !"SUSPENDED".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Only inactive or suspended accounts can be activated.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!activate && !"ACTIVE".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Only active accounts can be deactivated.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            action + " account for \"" + name + "\"?",
            "Confirm " + capitalize(action), JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        int accountId = getAccountIdByPersonnel(pid);
        if (accountId < 0) {
            JOptionPane.showMessageDialog(this, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        RegistrationResult result;
        if (activate) {
            result = RegionXiService.reactivate(accountId, adminId);
        } else {
            result = RegionXiService.suspend(accountId, adminId);
        }

        if (result.isSuccess()) {
            tvmis_villegas.service.ServiceFactory.getActivityLogService().log(adminId,
                activate ? "ACTIVATE_PERSONNEL" : "DEACTIVATE_PERSONNEL",
                "user_accounts", accountId, null, status + " → " + (activate ? "ACTIVE" : "SUSPENDED") + " for " + name);
            JOptionPane.showMessageDialog(this, result.getMessage(), capitalize(action) + "d",
                JOptionPane.INFORMATION_MESSAGE);
            loadStatistics();
            loadTable();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), capitalize(action) + " Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String capitalize(String s) {
        return s == null ? "" : s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    /* ================= Status Badge Renderer ================= */

    private static class StatusBadgeRenderer extends javax.swing.table.DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            String s = value == null ? "" : value.toString().toUpperCase();
            JLabel badge = UiKit.statusBadge(s);
            badge.setHorizontalAlignment(JLabel.CENTER);
            if (selected) {
                badge.setBackground(new Color(235, 245, 255));
                badge.setOpaque(true);
            } else {
                badge.setOpaque(true);
            }
            badge.setBorder(new EmptyBorder(4, 10, 4, 10));
            return badge;
        }
    }
}

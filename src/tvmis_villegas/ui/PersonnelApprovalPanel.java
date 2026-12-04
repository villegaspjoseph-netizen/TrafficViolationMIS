package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.JComboBox;
import javax.swing.Box;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.PendingAccount;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.util.ErrorReporter;

/**
 * Personnel Approval — Administrator-only dashboard for reviewing and deciding
 * on newly submitted LTO Region XI personnel registration requests.
 *
 * <p>Every new account is created as PENDING and cannot sign in until an
 * administrator approves it from this panel. Approve turns the account ACTIVE;
 * Reject turns it REJECTED and preserves the request for audit review.</p>
 *
 * <p>Agents cannot access this panel (enforced in {@code MainApp.isAllowed()}).</p>
 */
public class PersonnelApprovalPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private JTextField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private JTable table;
    private DefaultTableModel model;
    private JLabel lblPending;
    private JLabel lblApproved;
    private JLabel lblRejected;
    private JLabel lblTotal;

    // Details read-only fields
    private JTextField txtDetailAccountId;
    private JTextField txtDetailEmployeeId;
    private JTextField txtDetailFullName;
    private JTextField txtDetailPosition;
    private JTextField txtDetailOffice;
    private JTextField txtDetailEmail;
    private JTextField txtDetailContact;
    private JTextField txtDetailUsername;
    private JTextField txtDetailStatus;
    private JTextField txtDetailRegisteredAt;
    private JTextArea txtDetailRejectionReason;

    private int selectedAccountId = -1;
    private int selectedEmployeeId = -1;

    private static final String[] COLUMNS = {
        "Request ID", "Employee ID", "Full Name", "Position",
        "LTO Office", "Official Email", "Username", "Registration Date", "Account Status"
    };

    public PersonnelApprovalPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        if (!Session.getInstance().isAdministrator()) {
            add(accessDeniedView());
            return;
        }

        // ================= HEADER =================
        JPanel header = new JPanel(new BorderLayout(0, 2));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel title = new JLabel("Personnel Approval — LTO Region XI");
        title.setFont(UiKit.F_SECTION);
        title.setForeground(UiKit.SECTION_BG);
        JLabel subtitle = new JLabel("Review and approve or reject new personnel registration requests "
            + "before they can sign in to TVMIS.");
        subtitle.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 11f));
        subtitle.setForeground(UiKit.SLATE_500);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // ================= SUMMARY CARDS =================
        JPanel stats = new JPanel(new GridLayout(1, 4, 10, 0));
        stats.setOpaque(false);
        stats.setBorder(new EmptyBorder(0, 0, 10, 0));

        Object[] pendingCard = UiKit.statCardWithValue("Total Pending Requests", "0", UiKit.AMBER);
        lblPending = (JLabel) pendingCard[1];

        Object[] approvedCard = UiKit.statCardWithValue("Approved Accounts", "0", UiKit.EMERALD_700);
        lblApproved = (JLabel) approvedCard[1];

        Object[] rejectedCard = UiKit.statCardWithValue("Rejected Requests", "0", UiKit.RED_800);
        lblRejected = (JLabel) rejectedCard[1];

        Object[] totalCard = UiKit.statCardWithValue("Total Registered Personnel", "0", UiKit.LTO_BLUE);
        lblTotal = (JLabel) totalCard[1];

        stats.add((JPanel) pendingCard[0]);
        stats.add((JPanel) approvedCard[0]);
        stats.add((JPanel) rejectedCard[0]);
        stats.add((JPanel) totalCard[0]);
        add(stats, BorderLayout.NORTH);

        // ================= TOOLBAR =================
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        txtSearch = new PlaceholderTextField("Search by employee ID, name, username or office...");
        txtSearch.setPreferredSize(new Dimension(300, 36));
        UiKit.setFieldHeight(txtSearch);

        cmbStatusFilter = new JComboBox<>(new String[]{"All Status", "PENDING", "APPROVED", "REJECTED", "SUSPENDED"});
        cmbStatusFilter.setPreferredSize(new Dimension(140, 36));
        UiKit.setFieldHeight(cmbStatusFilter);

        JButton btnRefresh = UiKit.ghostButton("Refresh", Icons.get(Icons.Kind.REFRESH, 16, UiKit.SLATE_700));
        JButton btnViewDetails = UiKit.primaryButton("View Details", Icons.get(Icons.Kind.ID_CARD, 16, UiKit.WHITE));
        JButton btnApprove = UiKit.successButton("Approve", Icons.get(Icons.Kind.SUCCESS, 16, UiKit.WHITE));
        JButton btnReject = UiKit.dangerButton("Reject", Icons.get(Icons.Kind.WARNING, 16, UiKit.WHITE));

        toolbar.add(txtSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(btnRefresh);
        toolbar.add(btnViewDetails);
        toolbar.add(btnApprove);
        toolbar.add(btnReject);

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
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    selectedAccountId = (Integer) model.getValueAt(row, 0);
                    selectedEmployeeId = (Integer) model.getValueAt(row, 1);
                    showDetails(row);
                }
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        scroll.setPreferredSize(new Dimension(0, 260));
        add(scroll, BorderLayout.CENTER);

        // ================= DETAILS + ACTIONS =================
        JPanel bottom = new JPanel(new BorderLayout(12, 12));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(8, 0, 0, 0));

        // Details panel
        JPanel details = UiKit.sectionPanel("Selected Registration Details",
            Icons.get(Icons.Kind.ID_CARD, 18, UiKit.SLATE_500));
        JPanel body = UiKit.sectionBodyOf(details);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(12, 0, 0, 0));

        txtDetailAccountId = displayField("");
        txtDetailEmployeeId = displayField("");
        txtDetailFullName = displayField("");
        txtDetailPosition = displayField("");
        txtDetailOffice = displayField("");
        txtDetailEmail = displayField("");
        txtDetailContact = displayField("");
        txtDetailUsername = displayField("");
        txtDetailStatus = displayField("");
        txtDetailRegisteredAt = displayField("");
        txtDetailRejectionReason = new JTextArea(3, 30);
        txtDetailRejectionReason.setEditable(false);
        txtDetailRejectionReason.setLineWrap(true);
        txtDetailRejectionReason.setWrapStyleWord(true);
        txtDetailRejectionReason.setBackground(UiKit.SLATE_50);
        txtDetailRejectionReason.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(8, 12, 8, 12)));
        txtDetailRejectionReason.setFont(UiKit.F_FIELD);

        body.add(formRow("Request ID", txtDetailAccountId));
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(formRow("Employee ID", txtDetailEmployeeId));
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(formRow("Full Name", txtDetailFullName));
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(formRow("Position", txtDetailPosition));
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(formRow("LTO Office", txtDetailOffice));
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(formRow("Official Email", txtDetailEmail));
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(formRow("Contact Number", txtDetailContact));
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(formRow("Username", txtDetailUsername));
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(formRow("Account Status", txtDetailStatus));
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(formRow("Registered At", txtDetailRegisteredAt));
        body.add(Box.createRigidArea(new Dimension(0, 6)));

        JPanel reasonRow = new JPanel(new BorderLayout(4, 4));
        reasonRow.setOpaque(false);
        reasonRow.add(new JLabel("Rejection Reason"), BorderLayout.NORTH);
        reasonRow.add(txtDetailRejectionReason, BorderLayout.CENTER);
        body.add(reasonRow);

        bottom.add(details, BorderLayout.CENTER);

        // Action buttons panel (right side)
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(0, 0, 4, 0));
        JButton btnClear = UiKit.ghostButton("Clear Selection");
        btnClear.addActionListener(e -> clearSelection());
        actions.add(btnClear);
        bottom.add(actions, BorderLayout.SOUTH);

        add(bottom, BorderLayout.SOUTH);

        // ================= BUTTON ACTIONS =================
        btnRefresh.addActionListener(e -> loadAll());
        btnViewDetails.addActionListener(e -> {
            if (selectedAccountId < 0) {
                JOptionPane.showMessageDialog(this,
                    "Select a pending registration from the table first.", "No Selection",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int row = table.getSelectedRow();
            if (row >= 0) showDetails(row);
        });
        btnApprove.addActionListener(e -> approveSelected());
        btnReject.addActionListener(e -> rejectSelected());
        txtSearch.addActionListener(e -> loadTable());
        cmbStatusFilter.addActionListener(e -> loadTable());

        loadAll();
    }

    /* ================= Access denied view ================= */

    private JPanel accessDeniedView() {
        JPanel p = new JPanel(new BorderLayout(0, 0));
        p.setBackground(UiKit.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.MatteBorder(1, 1, 1, 1, UiKit.SLATE_200),
            new EmptyBorder(30, 30, 30, 30)));
        JLabel msg = new JLabel("Access Denied — Administrator Only");
        msg.setFont(UiKit.F_TITLE);
        msg.setForeground(UiKit.SLATE_900);
        msg.setHorizontalAlignment(JLabel.CENTER);
        JLabel sub = new JLabel("Only the Administrator can approve or reject personnel registrations.");
        sub.setFont(UiKit.F_LABEL);
        sub.setForeground(UiKit.SLATE_500);
        sub.setHorizontalAlignment(JLabel.CENTER);
        sub.setBorder(new EmptyBorder(6, 0, 0, 0));
        p.add(msg, BorderLayout.NORTH);
        p.add(sub, BorderLayout.CENTER);
        return p;
    }

    /* ================= Load ================= */

    private void loadAll() {
        loadStats();
        loadTable();
    }

    private void loadStats() {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection()) {
            lblPending.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM user_accounts ua JOIN employees e ON e.employee_id = ua.employee_id "
                + "JOIN lto_offices o ON o.office_id = e.office_id JOIN regions r ON r.region_id = o.region_id "
                + "WHERE ua.account_status = 'PENDING' AND r.region_code = 'XI'")));
            lblApproved.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM user_accounts ua JOIN employees e ON e.employee_id = ua.employee_id "
                + "JOIN lto_offices o ON o.office_id = e.office_id JOIN regions r ON r.region_id = o.region_id "
                + "WHERE ua.account_status = 'ACTIVE' AND r.region_code = 'XI'")));
            lblRejected.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM user_accounts ua JOIN employees e ON e.employee_id = ua.employee_id "
                + "JOIN lto_offices o ON o.office_id = e.office_id JOIN regions r ON r.region_id = o.region_id "
                + "WHERE ua.account_status = 'REJECTED' AND r.region_code = 'XI'")));
            lblTotal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM personnel p "
                + "JOIN employees e ON e.personnel_id = p.personnel_id "
                + "JOIN lto_offices o ON o.office_id = e.office_id "
                + "JOIN regions r ON r.region_id = o.region_id "
                + "WHERE r.region_code = 'XI'")));
        } catch (SQLException ex) {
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

    private void loadTable() {
        model.setRowCount(0);
        try {
            List<PendingAccount> list = RegionXiService.listPendingAccounts();
            String kw = txtSearch.getText().trim().toLowerCase();
            String statusFilter = (String) cmbStatusFilter.getSelectedItem();
            if ("All Status".equals(statusFilter)) statusFilter = null;
            int shown = 0;
            for (PendingAccount a : list) {
                if (!kw.isEmpty()
                    && !String.valueOf(a.getEmployeeId()).toLowerCase().contains(kw)
                    && !a.getFullName().toLowerCase().contains(kw)
                    && !a.getUsername().toLowerCase().contains(kw)
                    && !a.getOfficeName().toLowerCase().contains(kw)) {
                    continue;
                }
                if (statusFilter != null && !statusFilter.equalsIgnoreCase(a.getStatus())) {
                    continue;
                }
                model.addRow(new Object[]{
                    a.getAccountId(),
                    a.getEmployeeId(),
                    a.getFullName(),
                    a.getPosition(),
                    a.getOfficeName(),
                    a.getEmail(),
                    a.getUsername(),
                    formatDate(a.getCreatedAt()),
                    a.getStatus()
                });
                shown++;
            }
            table.setVisible(shown > 0);
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
            JOptionPane.showMessageDialog(this,
                "Failed to load pending registrations: " + ex.getMessage(), "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String formatDate(Timestamp ts) {
        if (ts == null) return "—";
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(ts);
    }

    /* ================= Details ================= */

    private void showDetails(int row) {
        txtDetailAccountId.setText(String.valueOf(model.getValueAt(row, 0)));
        txtDetailEmployeeId.setText(String.valueOf(model.getValueAt(row, 1)));
        txtDetailFullName.setText(String.valueOf(model.getValueAt(row, 2)));
        txtDetailPosition.setText(String.valueOf(model.getValueAt(row, 3)));
        txtDetailOffice.setText(String.valueOf(model.getValueAt(row, 4)));
        txtDetailEmail.setText(String.valueOf(model.getValueAt(row, 5)));
        txtDetailUsername.setText(String.valueOf(model.getValueAt(row, 6)));
        txtDetailRegisteredAt.setText(String.valueOf(model.getValueAt(row, 7)));
        String status = String.valueOf(model.getValueAt(row, 8));
        txtDetailStatus.setText(status);

        // Apply status badge color
        txtDetailStatus.setBackground(statusBadgeColor(status));
        txtDetailStatus.setForeground(statusBadgeTextColor(status));
        txtDetailStatus.setOpaque(true);

        // Load rejection reason if REJECTED
        if ("REJECTED".equalsIgnoreCase(status)) {
            loadRejectionReason(selectedEmployeeId);
        } else {
            txtDetailRejectionReason.setText("");
        }
    }

    private void loadRejectionReason(int employeeId) {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT rejection_reason FROM employees WHERE employee_id = ?")) {
            ps.setInt(1, employeeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String reason = rs.getString("rejection_reason");
                    txtDetailRejectionReason.setText(reason == null || reason.isEmpty()
                        ? "(no reason recorded)" : reason);
                } else {
                    txtDetailRejectionReason.setText("(no reason recorded)");
                }
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
            txtDetailRejectionReason.setText("(unable to load reason)");
        }
    }

    private void clearSelection() {
        table.clearSelection();
        selectedAccountId = -1;
        selectedEmployeeId = -1;
        txtDetailAccountId.setText("");
        txtDetailEmployeeId.setText("");
        txtDetailFullName.setText("");
        txtDetailPosition.setText("");
        txtDetailOffice.setText("");
        txtDetailEmail.setText("");
        txtDetailContact.setText("");
        txtDetailUsername.setText("");
        txtDetailStatus.setText("");
        txtDetailRegisteredAt.setText("");
        txtDetailRejectionReason.setText("");
        txtDetailStatus.setOpaque(false);
    }

    /* ================= Approve / Reject ================= */

    private void approveSelected() {
        if (selectedAccountId < 0) {
            JOptionPane.showMessageDialog(this,
                "Select a pending registration from the table first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = String.valueOf(model.getValueAt(table.getSelectedRow(), 2));
        int confirm = JOptionPane.showConfirmDialog(this,
            "Approve the registration for \"" + name + "\"?\n\n"
            + "The account will be activated and the personnel can sign in to TVMIS.",
            "Confirm Approve", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = RegionXiService.approve(selectedAccountId, adminId);
        if (result.isSuccess()) {
            ServiceFactory.getActivityLogService().log(adminId, "APPROVE_REGISTRATION",
                "user_accounts", selectedAccountId, null,
                "PENDING → ACTIVE for personnel " + name);
            JOptionPane.showMessageDialog(this,
                "Personnel registration successfully approved. The account is now authorized to access TVMIS.",
                "Approved", JOptionPane.INFORMATION_MESSAGE);
            loadAll();
            clearSelection();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Approval Failed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void rejectSelected() {
        if (selectedAccountId < 0) {
            JOptionPane.showMessageDialog(this,
                "Select a pending registration from the table first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = String.valueOf(model.getValueAt(table.getSelectedRow(), 2));

        // Require rejection reason
        String reason = JOptionPane.showInputDialog(this,
            "Enter a rejection reason for \"" + name + "\":",
            "Confirm Reject", JOptionPane.QUESTION_MESSAGE);
        if (reason == null) return; // user cancelled
        if (reason.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "A rejection reason is required.", "Validation Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "Reject the registration for \"" + name + "\"?\n\n"
            + "Reason: " + reason.trim() + "\n\n"
            + "The account will be disabled and cannot sign in.",
            "Confirm Reject", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = RegionXiService.reject(selectedAccountId, adminId, reason.trim());
        if (result.isSuccess()) {
            ServiceFactory.getActivityLogService().log(adminId, "REJECT_REGISTRATION",
                "user_accounts", selectedAccountId, null,
                "PENDING → REJECTED for personnel " + name + ". Reason: " + reason.trim());
            JOptionPane.showMessageDialog(this,
                "Registration request has been rejected.", "Rejected",
                JOptionPane.INFORMATION_MESSAGE);
            loadAll();
            clearSelection();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Rejection Failed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    /* ================= Helpers ================= */

    private static JPanel formRow(String label, Component field) {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(UiKit.F_LABEL);
        l.setForeground(UiKit.SLATE_700);
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private static PlaceholderTextField displayField(String value) {
        PlaceholderTextField f = new PlaceholderTextField(value);
        f.setFont(UiKit.F_MONO);
        f.setEditable(false);
        f.setPreferredSize(new Dimension(0, 32));
        f.setMinimumSize(new Dimension(100, 32));
        f.setBackground(UiKit.SLATE_50);
        f.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(6, 10, 6, 10)));
        f.setForeground(UiKit.SLATE_900);
        return f;
    }

    private static Color statusBadgeColor(String status) {
        if (status == null) return UiKit.SLATE_50;
        switch (status.toUpperCase()) {
            case "PENDING":  return UiKit.AMBER_100;
            case "APPROVED": return UiKit.EMERALD_100;
            case "REJECTED": return UiKit.RED_100;
            default:         return UiKit.SLATE_50;
        }
    }

    private static Color statusBadgeTextColor(String status) {
        if (status == null) return UiKit.SLATE_500;
        switch (status.toUpperCase()) {
            case "PENDING":  return UiKit.AMBER_800;
            case "APPROVED": return UiKit.EMERALD_700;
            case "REJECTED": return UiKit.RED_800;
            default:         return UiKit.SLATE_500;
        }
    }
}
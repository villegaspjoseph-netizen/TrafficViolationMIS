package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.Rectangle;
import javax.swing.table.TableRowSorter;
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
 * Reject turns it REJECTED and preserves the request for audit review.
 * Approved accounts can be deactivated; rejected requests can be deleted.</p>
 *
 * <p>Agents cannot access this panel (enforced in {@code MainApp.isAllowed()}).</p>
 */
public class PersonnelApprovalPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    // ---- Spec color palette ----
    private static final Color NAVY       = new Color(11, 31, 51);    // #0B1F33
    private static final Color PRIMARY    = new Color(21, 84, 165);   // #1554A5
    private static final Color LIGHT_BG   = new Color(243, 246, 250); // #F3F6FA
    private static final Color WHITE      = Color.WHITE;              // #FFFFFF
    private static final Color GREEN      = new Color(22, 134, 83);   // #168653
    private static final Color YELLOW     = new Color(217, 154, 25);  // #D99A19
    private static final Color RED        = new Color(214, 69, 69);   // #D64545
    private static final Color BORDER     = new Color(226, 232, 240); // #E2E8F0

    private PlaceholderTextField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;
    private JLabel lblPending;
    private JLabel lblApproved;
    private JLabel lblRejected;
    private JLabel lblTotal;

    // Details read-only fields
    private JTextField txtDetailRequestId;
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
    private JLabel lblDetailApprovalDate;
    private JLabel lblDetailApprovedBy;

    private int selectedAccountId = -1;
    private int selectedEmployeeId = -1;
    private String selectedStatus = "";

    private static final String[] COLUMNS = {
        "Request ID", "Employee ID", "Full Name", "Position",
        "LTO Office", "Official Email", "Username", "Registration Date",
        "Account Status", "Actions"
    };

    public PersonnelApprovalPanel() {
        setBackground(LIGHT_BG);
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
        title.setFont(UiKit.lato(Font.BOLD, 18f));
        title.setForeground(NAVY);
        JLabel subtitle = new JLabel("Review and approve or reject new personnel registration requests "
            + "before they can sign in to TVMIS.");
        subtitle.setFont(UiKit.lato(Font.PLAIN, 12f));
        subtitle.setForeground(UiKit.SLATE_500);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // ================= SUMMARY CARDS =================
        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.setBorder(new EmptyBorder(0, 0, 12, 0));

        Object[] pendingCard = statCard("Pending Requests", "0", YELLOW);
        lblPending = (JLabel) pendingCard[1];

        Object[] approvedCard = statCard("Approved Accounts", "0", GREEN);
        lblApproved = (JLabel) approvedCard[1];

        Object[] rejectedCard = statCard("Rejected Requests", "0", RED);
        lblRejected = (JLabel) rejectedCard[1];

        Object[] totalCard = statCard("Total Registered Personnel", "0", PRIMARY);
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

        cmbStatusFilter = new JComboBox<>(new String[]{"Pending", "All Status", "Approved", "Rejected", "Deactivated"});
        cmbStatusFilter.setPreferredSize(new Dimension(150, 36));
        UiKit.setFieldHeight(cmbStatusFilter);

        JButton refreshBtn = UiKit.ghostButton("Refresh", Icons.get(Icons.Kind.REFRESH, 16, UiKit.SLATE_700));
        JButton btnViewDetails = UiKit.primaryButton("View Details", Icons.get(Icons.Kind.ID_CARD, 16, UiKit.WHITE));
        approveBtn = UiKit.successButton("Approve", Icons.get(Icons.Kind.SUCCESS, 16, UiKit.WHITE));
        rejectBtn = new JButton("Reject", Icons.get(Icons.Kind.WARNING, 16, UiKit.WHITE));
        styleDangerButton(rejectBtn);

        toolbar.add(txtSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(refreshBtn);
        toolbar.add(btnViewDetails);
        toolbar.add(approveBtn);
        toolbar.add(rejectBtn);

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
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(80);
        table.getColumnModel().getColumn(2).setPreferredWidth(150);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(120);
        table.getColumnModel().getColumn(5).setPreferredWidth(150);
        table.getColumnModel().getColumn(6).setPreferredWidth(100);
        table.getColumnModel().getColumn(7).setPreferredWidth(120);
        table.getColumnModel().getColumn(8).setPreferredWidth(100);
        table.getColumnModel().getColumn(9).setPreferredWidth(200);

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        List<RowSorter.SortKey> sortKeys = List.of(
            new RowSorter.SortKey(7, SortOrder.DESCENDING));
        sorter.setSortKeys(sortKeys);

        // Status cell renderer — colored badge
        table.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());

        // Actions column — clickable action text
        table.getColumnModel().getColumn(9).setCellRenderer(new ActionsRenderer());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                if (col < 0 || col != 9) return;
                int row = table.rowAtPoint(e.getPoint());
                if (row < 0) return;
                row = table.convertRowIndexToModel(row);
                handleActionClick(row, e.getX(), e.getY());
            }
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    row = table.convertRowIndexToModel(row);
                    selectedAccountId = (Integer) model.getValueAt(row, 0);
                    selectedEmployeeId = (Integer) model.getValueAt(row, 1);
                    selectedStatus = String.valueOf(model.getValueAt(row, 8));
                    showDetails(row);
                    refreshActionButtons();
                } else {
                    clearSelection();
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

        // Details panel (left)
        JPanel details = UiKit.sectionPanel("Selected Registration Details",
            Icons.get(Icons.Kind.ID_CARD, 18, UiKit.SLATE_500));
        JPanel body = UiKit.sectionBodyOf(details);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(12, 0, 0, 0));

        txtDetailRequestId = displayField("");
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

        lblDetailApprovalDate = new JLabel("—");
        lblDetailApprovalDate.setFont(UiKit.F_MONO);
        lblDetailApprovalDate.setForeground(UiKit.SLATE_700);
        lblDetailApprovedBy = new JLabel("—");
        lblDetailApprovedBy.setFont(UiKit.F_MONO);
        lblDetailApprovedBy.setForeground(UiKit.SLATE_700);

        body.add(formRow("Request ID", txtDetailRequestId));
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

        body.add(Box.createRigidArea(new Dimension(0, 10)));

        JPanel metaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 0));
        metaRow.setOpaque(false);
        metaRow.add(labeledValue("Approval Date", lblDetailApprovalDate));
        metaRow.add(labeledValue("Approved By", lblDetailApprovedBy));
        body.add(metaRow);

        bottom.add(details, BorderLayout.CENTER);

        // Action buttons panel (right)
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(0, 0, 4, 0));
        JButton btnClear = UiKit.ghostButton("Clear Selection");
        btnClear.addActionListener(e -> clearSelection());
        actions.add(btnClear);
        bottom.add(actions, BorderLayout.SOUTH);

        add(bottom, BorderLayout.SOUTH);

        // ================= BUTTON ACTIONS =================
        refreshBtn.addActionListener(e -> loadAll());
        btnViewDetails.addActionListener(e -> {
            if (selectedAccountId < 0) {
                JOptionPane.showMessageDialog(this,
                    "Select a registration from the table first.", "No Selection",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int row = table.getSelectedRow();
            if (row >= 0) showDetails(table.convertRowIndexToModel(row));
        });
        approveBtn.addActionListener(e -> approveSelected());
        rejectBtn.addActionListener(e -> rejectSelected());
        txtSearch.addActionListener(e -> loadTable());
        cmbStatusFilter.addActionListener(e -> loadTable());

        loadAll();
    }

    /* ================= Access denied view ================= */

    private JPanel accessDeniedView() {
        JPanel p = new JPanel(new BorderLayout(0, 0));
        p.setBackground(WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.MatteBorder(1, 1, 1, 1, BORDER),
            new EmptyBorder(30, 30, 30, 30)));
        JLabel msg = new JLabel("Access Denied — Administrator Only");
        msg.setFont(UiKit.lato(Font.BOLD, 16f));
        msg.setForeground(NAVY);
        msg.setHorizontalAlignment(JLabel.CENTER);
        JLabel sub = new JLabel("Only the Administrator can approve or reject personnel registrations.");
        sub.setFont(UiKit.lato(Font.PLAIN, 12f));
        sub.setForeground(UiKit.SLATE_500);
        sub.setHorizontalAlignment(JLabel.CENTER);
        sub.setBorder(new EmptyBorder(6, 0, 0, 0));
        p.add(msg, BorderLayout.NORTH);
        p.add(sub, BorderLayout.CENTER);
        return p;
    }

    /* ================= Stat card ================= */

    private Object[] statCard(String labelText, String value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.MatteBorder(1, 1, 1, 1, BORDER),
            new EmptyBorder(16, 18, 16, 18)));

        JPanel strip = new JPanel();
        strip.setBackground(accent);
        strip.setPreferredSize(new Dimension(4, 0));

        JPanel top = new JPanel(new BorderLayout(0, 0));
        top.setBackground(WHITE);
        JLabel lab = new JLabel(labelText.toUpperCase());
        lab.setFont(UiKit.lato(Font.BOLD, 10f));
        lab.setForeground(UiKit.SLATE_500);
        top.add(lab, BorderLayout.WEST);

        JLabel val = new JLabel(value);
        val.setFont(UiKit.lato(Font.BOLD, 26f));
        val.setForeground(NAVY);
        val.setBorder(new EmptyBorder(2, 0, 0, 0));

        card.add(strip, BorderLayout.WEST);
        card.add(top, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);
        return new Object[]{card, val};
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
            else if ("Pending".equalsIgnoreCase(statusFilter)) statusFilter = "PENDING";
            else if ("Approved".equalsIgnoreCase(statusFilter)) statusFilter = "APPROVED";
            else if ("Rejected".equalsIgnoreCase(statusFilter)) statusFilter = "REJECTED";
            else if ("Deactivated".equalsIgnoreCase(statusFilter)) statusFilter = "SUSPENDED";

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

                String status = a.getStatus();
                String actions = switch (status.toUpperCase()) {
                    case "PENDING" -> "View  |  Approve  |  Reject";
                    case "APPROVED" -> "View  |  Deactivate";
                    case "REJECTED" -> "View  |  Review Reason  |  Delete";
                    case "SUSPENDED" -> "View  |  Reactivate";
                    default -> "View";
                };

                model.addRow(new Object[]{
                    a.getAccountId(),
                    a.getEmployeeId(),
                    a.getFullName(),
                    a.getPosition(),
                    a.getOfficeName(),
                    a.getEmail(),
                    a.getUsername(),
                    formatDate(a.getCreatedAt()),
                    status,
                    actions
                });
                shown++;
            }
            table.setVisible(shown > 0);
            if (shown == 0) {
                showEmptyState();
            } else {
                hideEmptyState();
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
            JOptionPane.showMessageDialog(this,
                "Failed to load registrations: " + ex.getMessage(), "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showEmptyState() {
        // Remove existing empty state if any
        for (Component c : getComponents()) {
            if (c instanceof JPanel p && "emptyState".equals(p.getName())) {
                remove(p);
                break;
            }
        }
        JPanel empty = new JPanel(new java.awt.BorderLayout(0, 12));
        empty.setName("emptyState");
        empty.setBackground(WHITE);
        empty.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.MatteBorder(1, 1, 1, 1, BORDER),
            new EmptyBorder(30, 30, 30, 30)));
        empty.setLayout(new java.awt.BorderLayout(0, 16));

        JLabel icon = new JLabel(Icons.get(Icons.Kind.DOCUMENT, 48, UiKit.SLATE_500));
        icon.setHorizontalAlignment(JLabel.CENTER);
        empty.add(icon, BorderLayout.NORTH);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel t = new JLabel("No registration requests found");
        t.setFont(UiKit.lato(Font.BOLD, 14f));
        t.setForeground(NAVY);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.add(t);
        JLabel s = new JLabel("There are no personnel registration requests matching your filter.");
        s.setFont(UiKit.lato(Font.PLAIN, 11f));
        s.setForeground(UiKit.SLATE_500);
        s.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.add(s);
        empty.add(text, BorderLayout.CENTER);

        // Insert above the bottom panel (index = component count - 1)
        add(empty, BorderLayout.CENTER, getComponentCount() - 1);
        revalidate();
        repaint();
    }

    private void hideEmptyState() {
        for (Component c : getComponents()) {
            if (c instanceof JPanel p && "emptyState".equals(p.getName())) {
                remove(p);
                revalidate();
                repaint();
                break;
            }
        }
    }

    private static String formatDate(Timestamp ts) {
        if (ts == null) return "—";
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(ts);
    }

    /* ================= Details ================= */

    private void showDetails(int row) {
        txtDetailRequestId.setText(String.valueOf(model.getValueAt(row, 0)));
        txtDetailEmployeeId.setText(String.valueOf(model.getValueAt(row, 1)));
        txtDetailFullName.setText(String.valueOf(model.getValueAt(row, 2)));
        txtDetailPosition.setText(String.valueOf(model.getValueAt(row, 3)));
        txtDetailOffice.setText(String.valueOf(model.getValueAt(row, 4)));
        txtDetailEmail.setText(String.valueOf(model.getValueAt(row, 5)));
        txtDetailUsername.setText(String.valueOf(model.getValueAt(row, 6)));
        txtDetailRegisteredAt.setText(String.valueOf(model.getValueAt(row, 7)));
        String status = String.valueOf(model.getValueAt(row, 8));
        txtDetailStatus.setText(status);
        selectedStatus = status;

        txtDetailStatus.setBackground(statusBadgeColor(status));
        txtDetailStatus.setForeground(statusBadgeTextColor(status));
        txtDetailStatus.setOpaque(true);

        if ("REJECTED".equalsIgnoreCase(status)) {
            loadRejectionReason(selectedEmployeeId);
        } else {
            txtDetailRejectionReason.setText("");
        }

        // Load approval date and approver for APPROVED/SUSPENDED
        loadApprovalMeta(selectedEmployeeId);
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

    private void loadApprovalMeta(int employeeId) {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT e.approved_at, e.approved_by, p.full_name "
                 + "FROM employees e LEFT JOIN personnel p ON p.personnel_id = e.personnel_id "
                 + "WHERE e.employee_id = ?")) {
            ps.setInt(1, employeeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp ts = rs.getTimestamp("approved_at");
                    lblDetailApprovalDate.setText(ts != null
                        ? new SimpleDateFormat("yyyy-MM-dd HH:mm").format(ts) : "—");
                    String byName = rs.getString("full_name");
                    lblDetailApprovedBy.setText(byName != null && !byName.isEmpty() ? byName : "—");
                } else {
                    lblDetailApprovalDate.setText("—");
                    lblDetailApprovedBy.setText("—");
                }
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
            lblDetailApprovalDate.setText("—");
            lblDetailApprovedBy.setText("—");
        }
    }

    private void clearSelection() {
        table.clearSelection();
        selectedAccountId = -1;
        selectedEmployeeId = -1;
        selectedStatus = "";
        txtDetailRequestId.setText("");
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
        lblDetailApprovalDate.setText("—");
        lblDetailApprovedBy.setText("—");
        txtDetailStatus.setOpaque(false);
        refreshActionButtons();
    }

    /* ================= Action buttons ================= */

    private void refreshActionButtons() {
        // The action buttons in the toolbar reflect the selected status
        approveBtnSetEnabled("PENDING".equalsIgnoreCase(selectedStatus));
        rejectBtnSetEnabled("PENDING".equalsIgnoreCase(selectedStatus));
    }

    // References to toolbar buttons for enabling/disabling
    private JButton approveBtn;
    private JButton rejectBtn;

    private void approveBtnSetEnabled(boolean enabled) {
        if (approveBtn != null) approveBtn.setEnabled(enabled);
    }

    private void rejectBtnSetEnabled(boolean enabled) {
        if (rejectBtn != null) rejectBtn.setEnabled(enabled);
    }

    /* ================= Actions column click handler ================= */

    private void handleActionClick(int modelRow, int clickX, int clickY) {
        // The Actions column contains text like "View  |  Approve  |  Reject"
        // Determine which action was clicked based on x-position within the cell
        int colIndex = 9;
        Rectangle cellRect = table.getCellRect(
            table.convertRowIndexToView(modelRow), colIndex, true);
        int xInCell = clickX - cellRect.x;
        String actions = String.valueOf(model.getValueAt(modelRow, 9));

        String[] parts = actions.split("\\|");
        if (parts.length == 0) return;

        // Roughly divide the cell width among actions
        int cellWidth = cellRect.width;
        int segmentWidth = cellWidth / parts.length;
        int segmentIndex = Math.min(xInCell / segmentWidth, parts.length - 1);
        String action = parts[segmentIndex].trim();

        switch (action) {
            case "View" -> {
                table.setRowSelectionInterval(
                    table.convertRowIndexToView(modelRow),
                    table.convertRowIndexToView(modelRow));
                showDetails(modelRow);
            }
            case "Approve" -> approveSelected();
            case "Reject" -> rejectSelected();
            case "Deactivate" -> deactivateSelected();
            case "Reactivate" -> reactivateSelected();
            case "Review Reason" -> {
                table.setRowSelectionInterval(
                    table.convertRowIndexToView(modelRow),
                    table.convertRowIndexToView(modelRow));
                showDetails(modelRow);
            }
            case "Delete" -> deleteSelected();
        }
    }

    /* ================= Approve / Reject / Deactivate / Reactivate / Delete ================= */

    private void approveSelected() {
        if (selectedAccountId < 0) {
            JOptionPane.showMessageDialog(this,
                "Select a pending registration from the table first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"PENDING".equalsIgnoreCase(selectedStatus)) {
            JOptionPane.showMessageDialog(this,
                "Only pending registrations can be approved.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = String.valueOf(model.getValueAt(
            table.convertRowIndexToView(table.getSelectedRow()), 2));
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to approve this personnel registration?\n\n"
            + "Name: " + name + "\n"
            + "The account will be activated and the personnel can sign in to TVMIS.",
            "Confirm Approve", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = RegionXiService.approve(selectedAccountId, adminId);
        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "APPROVE_REGISTRATION",
                    "user_accounts", selectedAccountId, null,
                    "PENDING → ACTIVE for personnel " + name);
            } catch (Exception ignored) {}
            JOptionPane.showMessageDialog(this,
                "Personnel account successfully approved.", "Approved",
                JOptionPane.INFORMATION_MESSAGE);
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
        if (!"PENDING".equalsIgnoreCase(selectedStatus)) {
            JOptionPane.showMessageDialog(this,
                "Only pending registrations can be rejected.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = String.valueOf(model.getValueAt(
            table.convertRowIndexToView(table.getSelectedRow()), 2));

        // Rejection dialog with reason
        RejectionDialog dialog = new RejectionDialog(
            (java.awt.Frame) javax.swing.SwingUtilities.getWindowAncestor(this), name);
        dialog.setVisible(true);
        if (!dialog.isConfirmed()) return;

        String reason = dialog.getReason();
        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = RegionXiService.reject(selectedAccountId, adminId, reason);
        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "REJECT_REGISTRATION",
                    "user_accounts", selectedAccountId, null,
                    "PENDING → REJECTED for personnel " + name + ". Reason: " + reason);
            } catch (Exception ignored) {}
            JOptionPane.showMessageDialog(this,
                "Personnel registration request has been rejected.", "Rejected",
                JOptionPane.INFORMATION_MESSAGE);
            loadAll();
            clearSelection();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Rejection Failed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deactivateSelected() {
        if (selectedAccountId < 0) {
            JOptionPane.showMessageDialog(this,
                "Select an account from the table first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"APPROVED".equalsIgnoreCase(selectedStatus)) {
            JOptionPane.showMessageDialog(this,
                "Only approved accounts can be deactivated.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = String.valueOf(model.getValueAt(
            table.convertRowIndexToView(table.getSelectedRow()), 2));
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to deactivate this account?\n\n"
            + "Name: " + name + "\n"
            + "The personnel will no longer be able to sign in.",
            "Confirm Deactivate", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = RegionXiService.suspend(selectedAccountId, adminId);
        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "DEACTIVATE_ACCOUNT",
                    "user_accounts", selectedAccountId, null,
                    "APPROVED → SUSPENDED for personnel " + name);
            } catch (Exception ignored) {}
            JOptionPane.showMessageDialog(this,
                "Account has been deactivated.", "Deactivated",
                JOptionPane.INFORMATION_MESSAGE);
            loadAll();
            clearSelection();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Deactivation Failed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void reactivateSelected() {
        if (selectedAccountId < 0) {
            JOptionPane.showMessageDialog(this,
                "Select an account from the table first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"SUSPENDED".equalsIgnoreCase(selectedStatus)) {
            JOptionPane.showMessageDialog(this,
                "Only deactivated accounts can be reactivated.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = String.valueOf(model.getValueAt(
            table.convertRowIndexToView(table.getSelectedRow()), 2));
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to reactivate this account?\n\n"
            + "Name: " + name + "\n"
            + "The personnel will be able to sign in again.",
            "Confirm Reactivate", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = RegionXiService.reactivate(selectedAccountId, adminId);
        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "REACTIVATE_ACCOUNT",
                    "user_accounts", selectedAccountId, null,
                    "SUSPENDED → ACTIVE for personnel " + name);
            } catch (Exception ignored) {}
            JOptionPane.showMessageDialog(this,
                "Account has been reactivated.", "Reactivated",
                JOptionPane.INFORMATION_MESSAGE);
            loadAll();
            clearSelection();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Reactivate Failed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelected() {
        if (selectedAccountId < 0) {
            JOptionPane.showMessageDialog(this,
                "Select a rejected request from the table first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"REJECTED".equalsIgnoreCase(selectedStatus)) {
            JOptionPane.showMessageDialog(this,
                "Only rejected requests can be deleted.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = String.valueOf(model.getValueAt(
            table.convertRowIndexToView(table.getSelectedRow()), 2));
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete this rejected request?\n\n"
            + "Name: " + name + "\n"
            + "This action cannot be undone.",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = RegionXiService.deleteRejected(selectedAccountId, adminId);
        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "DELETE_REGISTRATION",
                    "user_accounts", selectedAccountId, null,
                    "Deleted REJECTED registration for personnel " + name);
            } catch (Exception ignored) {}
            JOptionPane.showMessageDialog(this,
                "Rejected request has been deleted.", "Deleted",
                JOptionPane.INFORMATION_MESSAGE);
            loadAll();
            clearSelection();
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Delete Failed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    /* ================= Helpers ================= */

    private static JPanel formRow(String label, Component field) {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(UiKit.lato(Font.BOLD, 11f));
        l.setForeground(UiKit.SLATE_700);
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private static JPanel labeledValue(String label, Component value) {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(UiKit.lato(Font.BOLD, 10f));
        l.setForeground(UiKit.SLATE_500);
        p.add(l, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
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
            case "PENDING":  return new Color(254, 243, 199); // AMBER_100
            case "APPROVED": return new Color(209, 250, 229); // EMERALD_100
            case "REJECTED": return new Color(254, 226, 226); // RED_100
            case "SUSPENDED": return UiKit.SLATE_50;
            default:         return UiKit.SLATE_50;
        }
    }

    private static Color statusBadgeTextColor(String status) {
        if (status == null) return UiKit.SLATE_500;
        switch (status.toUpperCase()) {
            case "PENDING":  return new Color(180, 83, 9);    // AMBER_800
            case "APPROVED": return new Color(4, 120, 87);    // EMERALD_700
            case "REJECTED": return new Color(185, 28, 28);   // RED_800
            case "SUSPENDED": return UiKit.SLATE_500;
            default:         return UiKit.SLATE_500;
        }
    }

    private static void styleDangerButton(JButton b) {
        b.setBackground(new Color(254, 226, 226)); // RED_100
        b.setForeground(RED);
        b.setFont(UiKit.F_BTN);
        b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        b.setBorder(new javax.swing.border.LineBorder(BORDER, 1));
        b.setMargin(new java.awt.Insets(10, 20, 10, 20));
        b.setPreferredSize(new Dimension(0, UiKit.BTN_HEIGHT));
        b.setMinimumSize(new Dimension(90, UiKit.BTN_HEIGHT));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, UiKit.BTN_HEIGHT));
        b.setFocusPainted(false);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(RED); b.setForeground(WHITE); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(new Color(254, 226, 226)); b.setForeground(RED); }
        });
    }

    /* ================= Custom renderers ================= */

    private static class StatusBadgeRenderer extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);
            String status = value == null ? "" : String.valueOf(value);
            l.setHorizontalAlignment(JLabel.CENTER);
            l.setFont(UiKit.lato(Font.BOLD, 11f));
            l.setOpaque(true);
            if (isSelected) {
                l.setBackground(new Color(235, 245, 255));
            } else {
                l.setBackground(statusBadgeColor(status));
            }
            l.setForeground(statusBadgeTextColor(status));
            l.setBorder(new EmptyBorder(2, 8, 2, 8));
            return l;
        }
    }

    private static class ActionsRenderer extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);
            l.setHorizontalAlignment(JLabel.CENTER);
            l.setFont(UiKit.lato(Font.PLAIN, 11f));
            l.setForeground(PRIMARY);
            l.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            l.setBorder(new EmptyBorder(2, 4, 2, 4));
            return l;
        }
    }

    /* ================= PlaceholderTextField ================= */

    private static class PlaceholderTextField extends JTextField {
        private static final long serialVersionUID = 1L;
        private final String placeholder;
        PlaceholderTextField(String placeholder) {
            this.placeholder = placeholder;
            setText(placeholder);
            setForeground(UiKit.SLATE_500);
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent e) {
                    if (getText().equals(placeholder)) { setText(""); setForeground(UiKit.SLATE_900); }
                }
                @Override public void focusLost(java.awt.event.FocusEvent e) {
                    if (getText().isEmpty()) { setText(placeholder); setForeground(UiKit.SLATE_500); }
                }
            });
        }
    }

    /* ================= Rejection dialog ================= */

    private static class RejectionDialog extends JDialog {
        private static final long serialVersionUID = 1L;
        private boolean confirmed = false;
        private String reason = "";

        RejectionDialog(java.awt.Frame owner, String personnelName) {
            super(owner, "Reject Registration", true);
            setSize(480, 320);
            setLocationRelativeTo(owner);
            getContentPane().setBackground(WHITE);

            JPanel root = new JPanel(new BorderLayout(0, 0));
            root.setBackground(WHITE);
            root.setBorder(new EmptyBorder(0, 0, 0, 0));

            // Header
            JPanel header = new JPanel(new BorderLayout(0, 0));
            header.setBackground(RED);
            header.setBorder(new EmptyBorder(16, 20, 16, 20));
            JLabel hTitle = new JLabel("Reject Registration");
            hTitle.setFont(UiKit.lato(Font.BOLD, 14f));
            hTitle.setForeground(WHITE);
            JLabel hSub = new JLabel("Personnel: " + personnelName);
            hSub.setFont(UiKit.lato(Font.PLAIN, 11f));
            hSub.setForeground(new Color(254, 226, 226));
            JPanel left = new JPanel();
            left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
            left.setOpaque(false);
            left.add(hTitle);
            left.add(Box.createRigidArea(new Dimension(0, 2)));
            left.add(hSub);
            header.add(left, BorderLayout.WEST);
            root.add(header, BorderLayout.NORTH);

            // Body
            JPanel body = new JPanel(new BorderLayout(0, 0));
            body.setBackground(WHITE);
            body.setBorder(new EmptyBorder(20, 20, 20, 20));
            JLabel prompt = new JLabel("Enter a rejection reason:");
            prompt.setFont(UiKit.lato(Font.BOLD, 12f));
            prompt.setForeground(NAVY);
            body.add(prompt, BorderLayout.NORTH);
            JTextArea reasonArea = new JTextArea(5, 30);
            reasonArea.setFont(UiKit.F_FIELD);
            reasonArea.setBorder(BorderFactory.createCompoundBorder(
                new javax.swing.border.LineBorder(UiKit.SLATE_200, 1),
                new EmptyBorder(8, 12, 8, 12)));
            JScrollPane scroll = new JScrollPane(reasonArea);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            body.add(scroll, BorderLayout.CENTER);
            root.add(body, BorderLayout.CENTER);

            // Footer
            JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            foot.setBackground(new Color(248, 250, 252));
            foot.setBorder(new EmptyBorder(12, 20, 12, 20));
            JButton btnCancel = UiKit.ghostButton("Cancel");
            btnCancel.addActionListener(e -> dispose());
            JButton btnConfirm = new JButton("Reject");
            styleDangerButton(btnConfirm);
            btnConfirm.addActionListener(e -> {
                String r = reasonArea.getText().trim();
                if (r.isEmpty()) {
                    JOptionPane.showMessageDialog(RejectionDialog.this,
                        "A rejection reason is required.", "Validation Error",
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
                confirmed = true;
                reason = r;
                dispose();
            });
            foot.add(btnCancel);
            foot.add(btnConfirm);
            root.add(foot, BorderLayout.SOUTH);

            setContentPane(root);
        }

        boolean isConfirmed() { return confirmed; }
        String getReason() { return reason; }
    }
}

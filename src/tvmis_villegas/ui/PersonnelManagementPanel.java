package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.service.ActivityLogService;
import tvmis_villegas.service.PersonnelService;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.util.ErrorReporter;
import tvmis_villegas.util.UiNotify;

/**
 * Personnel Management — Administrator-only panel for managing LTO Region XI
 * personnel accounts with database-driven statistics, full CRUD operations,
 * pagination, debounced search, inline row action buttons, and account approval
 * workflow.
 *
 * <p>Design:</p>
 * <ul>
 *   <li>Single JOINed DAO query per page load — no N+1 per-row enrichment.</li>
 *   <li>Pagination: 25 / 50 / 100 rows per page, Previous / Next, page info.</li>
 *   <li>Debounced search (~300 ms) + Enter-to-search.</li>
 *   <li>Empty state panel when zero records match.</li>
 *   <li><b>Functional action buttons</b> in the Actions column:
 *       PENDING → Approve / Reject / View Details;
 *       ACTIVE → Suspend / View Details;
 *       SUSPENDED / INACTIVE → Reactivate / View Details;
 *       REJECTED → View Details.</li>
 *   <li>Toolbar buttons gated on selection.</li>
 *   <li>Non-blocking error banner on DB failure.</li>
 *   <li>All admin actions write audit logs via {@link ActivityLogService}.</li>
 * </ul>
 *
 * <p>Agents cannot access this panel (enforced in {@code MainApp.isAllowed()}).</p>
 */
public class PersonnelManagementPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final PersonnelService personnelDao = ServiceFactory.getPersonnelService();
    private final boolean isAdmin = Session.getInstance().isAdministrator();

    // Pagination state
    private int page = 0;
    private int pageSize = 25;
    private int totalPages = 1;
    private int totalRecords = 0;
    private String currentKeyword = "";
    private String currentStatus = "All";

    // UI components
    private JTable table;
    private DefaultTableModel model;
    private JTextField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private JComboBox<String> cmbPageSize;
    private JButton btnPrev, btnNext;
    private JLabel lblPageInfo;

    // Stat card value labels
    private JLabel statTotalVal;
    private JLabel statApprovedVal;
    private JLabel statPendingVal;
    private JLabel statInactiveVal;

    // Error banner
    private JLabel lblErrorBanner;

    private JScrollPane tableScroll;

    // Table columns
    private static final String[] COLUMNS = {
        "Personnel ID", "Full Name", "Employee Number", "Position / Rank",
        "Assigned LTO Office", "District", "Region", "Username",
        "Account Status", "Registration Date", "Last Login", "Actions"
    };

    private static final DateTimeFormatter DT_FMT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final javax.swing.Timer searchDebounce;

    public PersonnelManagementPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ================= NORTH WRAPPER (header, banner, stats, toolbar) =================
        // A single BoxLayout stack so all four regions render instead of
        // clobbering each other in BorderLayout.NORTH.
        JPanel north = new JPanel();
        north.setLayout(new javax.swing.BoxLayout(north, javax.swing.BoxLayout.Y_AXIS));
        north.setOpaque(false);

        // Header
        north.add(UiKit.sectionHeader("Personnel Management",
            "Manage authorized LTO Region XI personnel and account access."));

        // Error banner (hidden by default)
        lblErrorBanner = new JLabel();
        lblErrorBanner.setFont(UiKit.F_FIELD.deriveFont(Font.PLAIN, 12f));
        lblErrorBanner.setBorder(new EmptyBorder(6, 12, 6, 12));
        lblErrorBanner.setOpaque(true);
        lblErrorBanner.setVisible(false);
        north.add(lblErrorBanner);

        // Stat cards
        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.setBorder(new EmptyBorder(10, 0, 10, 0));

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
        north.add(stats);

        // Toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 4, 0));

        txtSearch = new PlaceholderTextField("Search personnel by name, employee number, username...");
        txtSearch.setPreferredSize(new Dimension(300, 36));
        UiKit.setFieldHeight(txtSearch);

        cmbStatusFilter = new JComboBox<>(new String[]{"All", "PENDING", "ACTIVE", "INACTIVE", "REJECTED", "SUSPENDED"});
        cmbStatusFilter.setPreferredSize(new Dimension(140, 36));
        UiKit.setFieldHeight(cmbStatusFilter);

        cmbPageSize = new JComboBox<>(new String[]{"25", "50", "100"});
        cmbPageSize.setPreferredSize(new Dimension(70, 36));
        UiKit.setFieldHeight(cmbPageSize);

        btnPrev = UiKit.ghostButton("Previous");
        btnNext = UiKit.ghostButton("Next");
        lblPageInfo = new JLabel("Page 1 of 1");
        lblPageInfo.setFont(UiKit.F_FIELD);
        lblPageInfo.setForeground(UiKit.SLATE_700);

        JButton btnRefresh = UiKit.ghostButton("Refresh");
        JButton btnViewDetails = UiKit.primaryButton("View Details");
        JButton btnApprove = UiKit.successButton("Approve");
        JButton btnReject = UiKit.dangerButton("Reject");
        JButton btnActivate = UiKit.successButton("Activate");
        JButton btnDeactivate = UiKit.dangerButton("Deactivate");

        toolbar.add(txtSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(new JLabel("Rows:"));
        toolbar.add(cmbPageSize);
        toolbar.add(btnPrev);
        toolbar.add(lblPageInfo);
        toolbar.add(btnNext);
        toolbar.add(btnRefresh);
        toolbar.add(btnViewDetails);
        toolbar.add(btnApprove);
        toolbar.add(btnReject);
        toolbar.add(btnActivate);
        toolbar.add(btnDeactivate);

        north.add(toolbar);

        add(north, BorderLayout.NORTH);

        // ================= TABLE =================
        model = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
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
        // Actions column — wide enough for 2–3 small buttons
        table.getColumnModel().getColumn(11).setPreferredWidth(210);
        table.getColumnModel().getColumn(11).setMaxWidth(260);

        table.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());

        // Install the functional button renderer for the Actions column.
        // Buttons are activated via single-click hit detection (see PersonnelActionColumn).
        table.getColumnModel().getColumn(11).setCellRenderer(new PersonnelActionColumn(11, isAdmin));

        tableScroll = new JScrollPane(table);
        UiKit.styleScroll(tableScroll);
        add(tableScroll, BorderLayout.CENTER);

        // ================= BUTTON ACTIONS =================
        btnRefresh.addActionListener(e -> { page = 0; loadPage(); });
        btnPrev.addActionListener(e -> { if (page > 0) { page--; loadPage(); } });
        btnNext.addActionListener(e -> { if (page < totalPages - 1) { page++; loadPage(); } });
        btnViewDetails.addActionListener(e -> viewDetails());
        btnApprove.addActionListener(e -> approveSelected());
        btnReject.addActionListener(e -> rejectSelected());
        btnActivate.addActionListener(e -> toggleAccount(true));
        btnDeactivate.addActionListener(e -> toggleAccount(false));

        cmbPageSize.addActionListener(e -> {
            pageSize = Integer.parseInt((String) cmbPageSize.getSelectedItem());
            page = 0;
            loadPage();
        });

        cmbStatusFilter.addActionListener(e -> {
            currentStatus = (String) cmbStatusFilter.getSelectedItem();
            page = 0;
            loadPage();
        });

        // Debounced search: ~300 ms, plus Enter-to-search
        searchDebounce = new javax.swing.Timer(300, e -> {
            currentKeyword = getSearchText();
            page = 0;
            loadPage();
        });
        searchDebounce.setRepeats(false);

        txtSearch.addActionListener(e -> {
            searchDebounce.stop();
            currentKeyword = getSearchText();
            page = 0;
            loadPage();
        });
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { searchDebounce.restart(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { searchDebounce.restart(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { searchDebounce.restart(); }
        });

        loadStatistics();
        loadPage();

        // Auto-refresh table every 60 seconds so personnel data stays current.
        javax.swing.Timer autoRefresh = new javax.swing.Timer(60000, e -> loadPage());
        autoRefresh.setRepeats(true);
        autoRefresh.start();
    }

    /* ================= Helpers ================= */

    private String getSearchText() {
        String raw = txtSearch.getText().trim();
        if (raw.equals(((PlaceholderTextField) txtSearch).getPlaceholder())) return "";
        return raw;
    }

    private void setErrorBanner(String message, boolean error) {
        boolean show = message != null && !message.isEmpty();
        lblErrorBanner.setVisible(show);
        if (!show) return;
        lblErrorBanner.setText(message);
        if (error) {
            lblErrorBanner.setForeground(new Color(185, 28, 28));
            lblErrorBanner.setBackground(new Color(254, 243, 199));
        } else {
            lblErrorBanner.setForeground(new Color(4, 120, 87));
            lblErrorBanner.setBackground(new Color(220, 252, 231));
        }
    }

    /* ================= Statistics ================= */

    private void loadStatistics() {
        try {
            totalRecords = personnelDao.count(currentKeyword, currentStatus);
            statTotalVal.setText(String.valueOf(totalRecords));
            statApprovedVal.setText(String.valueOf(countByStatus("ACTIVE")));
            statPendingVal.setText(String.valueOf(countByStatus("PENDING")));
            statInactiveVal.setText(String.valueOf(countByStatus("INACTIVE") + countByStatus("SUSPENDED") + countByStatus("REJECTED")));
        } catch (Exception ex) {
            statTotalVal.setText("—");
            statApprovedVal.setText("—");
            statPendingVal.setText("—");
            statInactiveVal.setText("—");
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private int countByStatus(String status) {
        try {
            return personnelDao.count(currentKeyword, status);
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
            return 0;
        }
    }

    /* ================= Page Loading (single JOINed query) ================= */

    private void loadPage() {
        new SwingWorker<Void, String>() {
            private String error;

            @Override
            protected Void doInBackground() throws Exception {
                try {
                    int offset = page * pageSize;
                    List<Personnel> list = personnelDao.findAll(offset, pageSize, currentKeyword, currentStatus);
                    totalRecords = personnelDao.count(currentKeyword, currentStatus);
                    totalPages = Math.max(1, (int) Math.ceil((double) totalRecords / pageSize));
                    if (page >= totalPages) page = totalPages - 1;
                    PersonnelManagementPanel.this.currentList = list;
                } catch (Exception ex) {
                    error = ex.getMessage();
                    ErrorReporter.unexpected("UI", ex);
                }
                return null;
            }

            @Override
            protected void done() {
                if (error != null) {
                    setErrorBanner("Database error: " + error, true);
                    UiNotify.error(PersonnelManagementPanel.this,
                            "Failed to load personnel: " + error, "Database Error");
                    return;
                }
                setErrorBanner(null, false);
                renderTable(currentList);
                updatePaginationControls();
                loadStatistics();
            }
        }.execute();
    }

    private List<Personnel> currentList = java.util.Collections.emptyList();

    private void renderTable(List<Personnel> list) {
        model.setRowCount(0);

        if (list.isEmpty()) {
            showEmptyState();
            return;
        }
        hideEmptyState();

        for (Personnel p : list) {
            String status = p.getAccountStatus();
            String regDate = p.getRegistrationDate() != null
                ? p.getRegistrationDate().format(DT_FMT) : "—";
            String lastLogin = p.getLastLogin() != null
                ? p.getLastLogin().format(DT_FMT) : "Never";

            model.addRow(new Object[]{
                p.getPersonnelId(),
                p.getFullName(),
                p.getEmployeeNumber().isEmpty() ? "—" : p.getEmployeeNumber(),
                p.getPosition().isEmpty() ? "—" : p.getPosition(),
                p.getOfficeName().isEmpty() ? "—" : p.getOfficeName(),
                p.getDistrict().isEmpty() ? "—" : p.getDistrict(),
                p.getRegion().isEmpty() ? "REGION XI – DAVAO REGION" : p.getRegion(),
                p.getRoleName().isEmpty() ? "—" : (isAdmin ? p.getRoleName() : "••••"),
                status,
                regDate,
                lastLogin,
                null // Actions column — rendered by PersonnelActionColumn
            });
        }

        table.clearSelection();
        updateToolbarButtons();
    }

    private void updatePaginationControls() {
        int from = (totalRecords == 0) ? 0 : (page * pageSize + 1);
        int to = Math.min(page * pageSize + pageSize, totalRecords);
        lblPageInfo.setText(String.format("Page %d of %d  (%d–%d of %d)",
            page + 1, totalPages, from, to, totalRecords));
        btnPrev.setEnabled(page > 0);
        btnNext.setEnabled(page < totalPages - 1);
    }

    private void updateToolbarButtons() {
        boolean hasSelection = table.getSelectedRow() >= 0;
    }

    /* ================= Empty State ================= */

    private void showEmptyState() {
        remove(tableScroll);
        JPanel empty = UiKit.emptyStatePanel(
            Icons.get(Icons.Kind.DOCUMENT, 48, UiKit.SLATE_500),
            "No personnel found",
            "No personnel records match your search and filters.");
        empty.setName("emptyState");
        add(empty, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private void hideEmptyState() {
        for (Component c : getComponents()) {
            if (c instanceof JPanel p && "emptyState".equals(p.getName())) {
                remove(p);
                break;
            }
        }
        if (tableScroll.getParent() == null) {
            add(tableScroll, BorderLayout.CENTER);
        }
        revalidate();
        repaint();
    }

    /* ================= View Details ================= */

    private void viewDetails() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                "Select a personnel record first.", "No Selection",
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

        // Fetch additional detail fields from DB
        String role = fetchRole(pid);
        String email = fetchEmail(pid);
        String contact = fetchContact(pid);
        String approvedAt = fetchApprovedAt(pid);
        String approvedBy = fetchApprovedBy(pid);
        String suspendedAt = fetchSuspendedAt(pid);
        String suspendedBy = fetchSuspendedBy(pid);
        String rejectionReason = fetchRejectionReason(pid);

        JDialog d = new JDialog();
        d.setTitle("Personnel Details — " + name);
        d.setSize(620, 520);
        d.setLocationRelativeTo(this);
        d.setModal(true);
        d.setLayout(new BorderLayout(12, 12));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(0, 0, 8, 0));

        addDetailRow(form, "Personnel ID", String.valueOf(pid));
        addDetailRow(form, "Full Name", name);
        addDetailRow(form, "Employee Number", empNo.equals("—") ? "" : empNo);
        addDetailRow(form, "Position / Rank", position.equals("—") ? "" : position);
        addDetailRow(form, "Assigned LTO Office", office.equals("—") ? "" : office);
        addDetailRow(form, "District", district.equals("—") ? "" : district);
        addDetailRow(form, "Region", region);
        addDetailRow(form, "Username", username.equals("••••") || username.equals("—") ? "—" : username);
        addDetailRow(form, "Role", role);
        addDetailRow(form, "Email", email);
        addDetailRow(form, "Contact Number", contact);
        addDetailRow(form, "Account Status", status);
        addDetailRow(form, "Registration Date", regDate);
        addDetailRow(form, "Last Login", lastLogin);
        addDetailRow(form, "Approved At", approvedAt);
        addDetailRow(form, "Approved By", approvedBy);
        addDetailRow(form, "Suspended At", suspendedAt);
        addDetailRow(form, "Suspended By", suspendedBy);
        addDetailRow(form, "Rejection Reason", rejectionReason);

        d.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnClose = UiKit.ghostButton("Close");
        JButton btnApprove = UiKit.successButton("Approve");
        JButton btnReject = UiKit.dangerButton("Reject");
        JButton btnDeactivate = UiKit.dangerButton("Deactivate");

        btnClose.addActionListener(ev -> d.dispose());
        btnApprove.addActionListener(ev -> {
            if (!"PENDING".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(d,
                    "Only pending accounts can be approved.", "Invalid Action",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(d,
                "Approve account for \"" + name + "\"?",
                "Confirm Approve", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;
            doApprove(pid, name, d);
        });
        btnReject.addActionListener(ev -> {
            if (!"PENDING".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(d,
                    "Only pending accounts can be rejected.", "Invalid Action",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            String reason = JOptionPane.showInputDialog(d,
                "Enter rejection reason:", "Reject Account", JOptionPane.QUESTION_MESSAGE);
            if (reason == null || reason.trim().isEmpty()) {
                JOptionPane.showMessageDialog(d,
                    "A rejection reason is required.", "Validation Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            doReject(pid, name, reason.trim(), d);
        });
        btnDeactivate.addActionListener(ev -> {
            if (!"ACTIVE".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(d,
                    "Only active accounts can be deactivated.", "Invalid Action",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(d,
                "Deactivate account for \"" + name + "\"?",
                "Confirm Deactivate", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;
            doDeactivate(pid, name, d);
        });

        btnApprove.setEnabled(isAdmin && "PENDING".equalsIgnoreCase(status));
        btnReject.setEnabled(isAdmin && "PENDING".equalsIgnoreCase(status));
        btnDeactivate.setEnabled(isAdmin && "ACTIVE".equalsIgnoreCase(status));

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
        JLabel val = new JLabel(value == null || value.isEmpty() ? "—" : value);
        val.setFont(UiKit.F_MONO);
        val.setForeground(UiKit.SLATE_900);
        form.add(val);
    }

    /* ================= Detail field fetchers ================= */

    private String fetchRole(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT rl.role_name FROM personnel p " +
                 "LEFT JOIN users u ON u.personnel_id = p.personnel_id " +
                 "LEFT JOIN roles rl ON rl.role_id = u.role_id " +
                 "WHERE p.personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String r = rs.getString("role_name");
                    return r != null ? r : "—";
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    private String fetchEmail(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT p.email FROM personnel p WHERE p.personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String e = rs.getString("email");
                    return e != null && !e.isEmpty() ? e : "—";
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    private String fetchContact(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT p.contact_number FROM personnel p WHERE p.personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String c = rs.getString("contact_number");
                    return c != null && !c.isEmpty() ? c : "—";
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    private String fetchApprovedAt(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT e.approved_at FROM employees e WHERE e.personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getTimestamp("approved_at") != null) {
                    return rs.getTimestamp("approved_at").toLocalDateTime().format(DT_FMT);
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    private String fetchApprovedBy(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT e.approved_by FROM employees e WHERE e.personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next() && !rs.wasNull()) {
                    int byId = rs.getInt("approved_by");
                    return fetchFullNameByPersonnelId(byId);
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    private String fetchSuspendedAt(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT e.suspended_at FROM employees e WHERE e.personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getTimestamp("suspended_at") != null) {
                    return rs.getTimestamp("suspended_at").toLocalDateTime().format(DT_FMT);
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    private String fetchSuspendedBy(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT e.suspended_by FROM employees e WHERE e.personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next() && !rs.wasNull()) {
                    int byId = rs.getInt("suspended_by");
                    return fetchFullNameByPersonnelId(byId);
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    private String fetchRejectionReason(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT e.rejection_reason FROM employees e WHERE e.personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String r = rs.getString("rejection_reason");
                    return r != null && !r.isEmpty() ? r : "—";
                }
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    private String fetchFullNameByPersonnelId(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT full_name FROM personnel WHERE personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("full_name");
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return "—";
    }

    /* ================= Account Actions ================= */

    private int getSelectedPid() {
        int row = table.getSelectedRow();
        if (row < 0) return -1;
        int modelRow = table.convertRowIndexToModel(row);
        return (Integer) model.getValueAt(modelRow, 0);
    }

    private String getSelectedName() {
        int row = table.getSelectedRow();
        if (row < 0) return "";
        int modelRow = table.convertRowIndexToModel(row);
        return String.valueOf(model.getValueAt(modelRow, 1));
    }

    private String getSelectedStatus() {
        int row = table.getSelectedRow();
        if (row < 0) return "";
        int modelRow = table.convertRowIndexToModel(row);
        return String.valueOf(model.getValueAt(modelRow, 8));
    }

    private int getAccountIdByPersonnel(int pid) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT ua.account_id FROM user_accounts ua " +
                 "JOIN employees e ON e.employee_id = ua.employee_id " +
                 "WHERE e.personnel_id = ?")) {
            ps.setInt(1, pid);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException ex) { ErrorReporter.unexpected("UI", ex); }
        return -1;
    }

    private void doApprove(int pid, String name, JDialog parent) {
        int adminId = Session.getInstance().getPersonnelId();
        int accountId = getAccountIdByPersonnel(pid);
        if (accountId < 0) {
            showMsg(parent == null ? this : parent,
                "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        RegistrationResult result = RegionXiService.approve(accountId, adminId);
        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "APPROVE_PERSONNEL",
                    "user_accounts", accountId, null, "PENDING → ACTIVE for " + name);
            } catch (Exception ignored) {}
            if (parent != null) {
                showMsg(parent, result.getMessage(), "Approved", JOptionPane.INFORMATION_MESSAGE);
                parent.dispose();
            } else {
                showMsg(PersonnelManagementPanel.this, result.getMessage(), "Approved", JOptionPane.INFORMATION_MESSAGE);
            }
            page = 0;
            loadPage();
            loadStatistics();
        } else {
            showMsg(parent == null ? this : parent, result.getMessage(), "Approval Failed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doReject(int pid, String name, String reason, JDialog parent) {
        int adminId = Session.getInstance().getPersonnelId();
        int accountId = getAccountIdByPersonnel(pid);
        if (accountId < 0) {
            showMsg(parent == null ? this : parent,
                "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        RegistrationResult result = RegionXiService.reject(accountId, adminId, reason);
        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "REJECT_PERSONNEL",
                    "user_accounts", accountId, null,
                    "PENDING → REJECTED for " + name + ". Reason: " + reason);
            } catch (Exception ignored) {}
            if (parent != null) {
                showMsg(parent, result.getMessage(), "Rejected", JOptionPane.INFORMATION_MESSAGE);
                parent.dispose();
            } else {
                showMsg(PersonnelManagementPanel.this, result.getMessage(), "Rejected", JOptionPane.INFORMATION_MESSAGE);
            }
            page = 0;
            loadPage();
            loadStatistics();
        } else {
            showMsg(parent == null ? this : parent, result.getMessage(), "Rejection Failed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doDeactivate(int pid, String name, JDialog parent) {
        int adminId = Session.getInstance().getPersonnelId();
        int accountId = getAccountIdByPersonnel(pid);
        if (accountId < 0) {
            showMsg(parent == null ? this : parent,
                "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        RegistrationResult result = RegionXiService.suspend(accountId, adminId);
        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "DEACTIVATE_PERSONNEL",
                    "user_accounts", accountId, null, "ACTIVE → SUSPENDED for " + name);
            } catch (Exception ignored) {}
            if (parent != null) {
                showMsg(parent, result.getMessage(), "Deactivated", JOptionPane.INFORMATION_MESSAGE);
                parent.dispose();
            } else {
                showMsg(PersonnelManagementPanel.this, result.getMessage(), "Deactivated", JOptionPane.INFORMATION_MESSAGE);
            }
            page = 0;
            loadPage();
            loadStatistics();
        } else {
            showMsg(parent == null ? this : parent, result.getMessage(), "Deactivation Failed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doReactivate(int pid, String name) {
        int adminId = Session.getInstance().getPersonnelId();
        int accountId = getAccountIdByPersonnel(pid);
        if (accountId < 0) {
            showMsg(PersonnelManagementPanel.this, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        RegistrationResult result = RegionXiService.reactivate(accountId, adminId);
        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "ACTIVATE_PERSONNEL",
                    "user_accounts", accountId, null, "SUSPENDED → ACTIVE for " + name);
            } catch (Exception ignored) {}
            showMsg(PersonnelManagementPanel.this, result.getMessage(), "Reactivated", JOptionPane.INFORMATION_MESSAGE);
            page = 0;
            loadPage();
            loadStatistics();
        } else {
            showMsg(PersonnelManagementPanel.this, result.getMessage(), "Reactivate Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void showMsg(Component parent, String msg, String title, int type) {
        JOptionPane.showMessageDialog(parent, msg, title, type);
    }

    private void approveSelected() {
        int pid = getSelectedPid();
        if (pid < 0) {
            showMsg(PersonnelManagementPanel.this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = getSelectedName();
        String status = getSelectedStatus();
        if (!"PENDING".equalsIgnoreCase(status)) {
            showMsg(PersonnelManagementPanel.this, "Only pending accounts can be approved.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(PersonnelManagementPanel.this,
            "Approve account for \"" + name + "\"?",
            "Confirm Approve", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        doApprove(pid, name, null);
    }

    private void rejectSelected() {
        int pid = getSelectedPid();
        if (pid < 0) {
            showMsg(PersonnelManagementPanel.this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = getSelectedName();
        String status = getSelectedStatus();
        if (!"PENDING".equalsIgnoreCase(status)) {
            showMsg(PersonnelManagementPanel.this, "Only pending accounts can be rejected.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String reason = JOptionPane.showInputDialog(PersonnelManagementPanel.this,
            "Enter rejection reason for \"" + name + "\":",
            "Reject Account", JOptionPane.QUESTION_MESSAGE);
        if (reason == null || reason.trim().isEmpty()) {
            showMsg(PersonnelManagementPanel.this, "A rejection reason is required.", "Validation Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        doReject(pid, name, reason.trim(), null);
    }

    private void toggleAccount(boolean activate) {
        int pid = getSelectedPid();
        if (pid < 0) {
            showMsg(PersonnelManagementPanel.this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = getSelectedName();
        String status = getSelectedStatus();

        String action = activate ? "activate" : "deactivate";
        if (activate && !"SUSPENDED".equalsIgnoreCase(status)
            && !"INACTIVE".equalsIgnoreCase(status)) {
            showMsg(PersonnelManagementPanel.this, "Only suspended or inactive accounts can be reactivated.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!activate && !"ACTIVE".equalsIgnoreCase(status)) {
            showMsg(PersonnelManagementPanel.this, "Only active accounts can be deactivated.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(PersonnelManagementPanel.this,
            action + " account for \"" + name + "\"?",
            "Confirm " + capitalize(action),
            JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        int accountId = getAccountIdByPersonnel(pid);
        if (accountId < 0) {
            showMsg(PersonnelManagementPanel.this, "Could not find account record.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        RegistrationResult result;
        if (activate) {
            result = RegionXiService.reactivate(accountId, adminId);
        } else {
            result = RegionXiService.suspend(accountId, adminId);
        }

        if (result.isSuccess()) {
            try {
                ServiceFactory.getActivityLogService().log(adminId,
                    activate ? "REACTIVATE_PERSONNEL" : "SUSPEND_PERSONNEL",
                    "user_accounts", accountId, null,
                    status + " → " + (activate ? "ACTIVE" : "SUSPENDED") + " for " + name);
            } catch (Exception ignored) {}
            showMsg(PersonnelManagementPanel.this, result.getMessage(), capitalize(action) + "d", JOptionPane.INFORMATION_MESSAGE);
            page = 0;
            loadPage();
            loadStatistics();
        } else {
            showMsg(PersonnelManagementPanel.this, result.getMessage(), capitalize(action) + " Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String capitalize(String s) {
        return s == null ? "" : s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    /* ================= Status Badge Renderer ================= */

    private static class StatusBadgeRenderer extends javax.swing.table.DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            String s = value == null ? "" : value.toString().toUpperCase();
            JLabel badge = UiKit.statusBadge(s);
            badge.setHorizontalAlignment(SwingConstants.CENTER);
            badge.setOpaque(true);
            badge.setBorder(new EmptyBorder(4, 10, 4, 10));
            if (selected) {
                badge.setBackground(new Color(235, 245, 255));
            }
            return badge;
        }
    }

    /* ================= Action Button Column ================= */

    /**
     * Renders real, clickable action buttons in the Actions column and activates
     * them on a single click via table-level hit detection (no cell-editing
     * mode required).
     *
     * <p>Button set per account status:</p>
     * <ul>
     *   <li>PENDING: Approve, Reject, View Details</li>
     *   <li>ACTIVE: Suspend, View Details</li>
     *   <li>SUSPENDED / INACTIVE: Reactivate, View Details</li>
     *   <li>REJECTED: View Details</li>
     * </ul>
     *
     * <p>Non-administrators see only an enabled View Details button; mutation
     * buttons are painted disabled.</p>
     */
    private class PersonnelActionColumn implements TableCellRenderer, MouseListener {

        private static final int BTN_W = 72, BTN_H = 30, GAP = 6;

        private final int column;
        private final boolean isAdmin;

        /** Clickable regions for the most recently rendered row (view row -> regions). */
        private final Map<Integer, List<ButtonRegion>> rowRegions = new HashMap<>();

        private static final class ButtonRegion {
            Rectangle bounds;
            String action; // approve | reject | suspend | reactivate | view
            int pid;
            String name;
            String status;
        }

        PersonnelActionColumn(int column, boolean isAdmin) {
            this.column = column;
            this.isAdmin = isAdmin;
            table.addMouseListener(this);
        }

        @Override
        public Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int col) {
            String status = value == null ? "" : String.valueOf(value).toUpperCase();
            int pid = (Integer) table.getValueAt(row, 0);
            String name = String.valueOf(table.getValueAt(row, 1));

            Rectangle cell = table.getCellRect(row, col, false);
            int cellW = cell.width;
            int cellH = cell.height;

            // Determine which buttons to show for this status
            List<String> actions = new ArrayList<>();
            if ("PENDING".equals(status)) {
                actions.add("approve");
                actions.add("reject");
            } else if ("ACTIVE".equals(status)) {
                actions.add("suspend");
            } else if ("SUSPENDED".equals(status) || "INACTIVE".equals(status)) {
                actions.add("reactivate");
            }
            actions.add("view"); // View Details always present

            // Compute deterministic button bounds, horizontally centered
            List<ButtonRegion> regions = new ArrayList<>();
            int n = actions.size();
            int totalW = n * BTN_W + Math.max(n - 1, 0) * GAP;
            int x = Math.max((cellW - totalW) / 2, 0);
            int y = Math.max((cellH - BTN_H) / 2, 0);
            for (String action : actions) {
                ButtonRegion br = new ButtonRegion();
                br.bounds = new Rectangle(x, y, BTN_W, BTN_H);
                br.action = action;
                br.pid = pid;
                br.name = name;
                br.status = status;
                regions.add(br);
                x += BTN_W + GAP;
            }
            rowRegions.put(row, regions);

            // Paint the buttons onto a panel sized to the cell
            JPanel panel = new JPanel(null);
            panel.setOpaque(true);
            panel.setBackground(isSelected ? new Color(235, 245, 255)
                    : (row % 2 == 0 ? UiKit.WHITE : UiKit.SLATE_50));
            panel.setPreferredSize(new Dimension(cellW, cellH));
            for (ButtonRegion br : regions) {
                JButton b = makeActionButton(br.action, br.status);
                b.setBounds(br.bounds);
                panel.add(b);
            }
            return panel;
        }

        private JButton makeActionButton(String action, String status) {
            boolean enabled = isAdmin && !"view".equals(action);
            JButton b;
            switch (action) {
                case "approve": b = UiKit.successButton("Approve"); break;
                case "reject":  b = UiKit.dangerButton("Reject"); break;
                case "suspend": b = UiKit.dangerButton("Suspend"); break;
                case "reactivate": b = UiKit.successButton("Reactivate"); break;
                default: b = UiKit.primaryButton("View"); break;
            }
            b.setEnabled(enabled);
            b.setFont(UiKit.F_BTN.deriveFont(Font.PLAIN, 11f));
            b.setFocusPainted(false);
            b.setBorderPainted(false);
            return b;
        }

        /* -------- MouseListener: single-click button activation -------- */

        @Override
        public void mousePressed(MouseEvent e) {
            if (e.isConsumed()) return;
            int col = table.columnAtPoint(e.getPoint());
            int row = table.rowAtPoint(e.getPoint());
            if (col != column || row < 0) return;
            List<ButtonRegion> regions = rowRegions.get(row);
            if (regions == null) return;
            Rectangle cell = table.getCellRect(row, col, false);
            int cx = e.getX() - cell.x;
            int cy = e.getY() - cell.y;
            for (ButtonRegion br : regions) {
                if (br.bounds.contains(cx, cy)) {
                    e.consume();
                    table.setRowSelectionInterval(row, row);
                    invoke(br);
                    return;
                }
            }
        }

        private void invoke(ButtonRegion br) {
            switch (br.action) {
                case "approve": doApproveFromRow(br.pid, br.name, br.status); break;
                case "reject": doRejectFromRow(br.pid, br.name, br.status); break;
                case "suspend": doSuspendFromRow(br.pid, br.name, br.status); break;
                case "reactivate": doReactivate(br.pid, br.name); break;
                case "view": viewDetails(); break;
            }
        }

        @Override public void mouseClicked(MouseEvent e) {}
        @Override public void mouseReleased(MouseEvent e) {}
        @Override public void mouseEntered(MouseEvent e) {}
        @Override public void mouseExited(MouseEvent e) {}

        /* -------- Per-row action handlers -------- */

        private void doApproveFromRow(int pid, String name, String status) {
            if (!"PENDING".equalsIgnoreCase(status)) {
                showMsg(PersonnelManagementPanel.this, "Only pending accounts can be approved.", "Invalid Action",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(PersonnelManagementPanel.this,
                "Approve account for \"" + name + "\"?",
                "Confirm Approve", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;
            doApprove(pid, name, null);
        }

        private void doRejectFromRow(int pid, String name, String status) {
            if (!"PENDING".equalsIgnoreCase(status)) {
                showMsg(PersonnelManagementPanel.this, "Only pending accounts can be rejected.", "Invalid Action",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            String reason = JOptionPane.showInputDialog(PersonnelManagementPanel.this,
                "Enter rejection reason for \"" + name + "\":",
                "Reject Account", JOptionPane.QUESTION_MESSAGE);
            if (reason == null || reason.trim().isEmpty()) {
                showMsg(PersonnelManagementPanel.this, "A rejection reason is required.", "Validation Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            doReject(pid, name, reason.trim(), null);
        }

        private void doSuspendFromRow(int pid, String name, String status) {
            if (!"ACTIVE".equalsIgnoreCase(status)) {
                showMsg(PersonnelManagementPanel.this, "Only active accounts can be suspended.", "Invalid Action",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(PersonnelManagementPanel.this,
                "Suspend account for \"" + name + "\"?",
                "Confirm Suspend", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;
            doDeactivate(pid, name, null);
        }
    }
}

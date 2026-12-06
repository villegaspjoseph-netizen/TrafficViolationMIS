package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.FontMetrics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.File;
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
import javax.swing.SwingUtilities;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.service.ActivityLogService;
import tvmis_villegas.service.PersonnelService;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.CsvExportService;
import tvmis_villegas.util.ErrorReporter;
import tvmis_villegas.util.UiNotify;

/**
 * Personnel Management — Administrator-only panel for managing LTO Region XI
 * personnel accounts with database-driven statistics, full CRUD operations,
 * pagination, debounced search, inline row action buttons, and account approval
 * workflow.
 *
 * <p>Toolbar includes:</p>
 * <ul>
 *   <li>Search Personnel</li>
 *   <li>Filter by Account Status</li>
 *   <li>Filter by Region</li>
 *   <li>Filter by District</li>
 *   <li>Add Personnel</li>
 *   <li>View Details</li>
 *   <li>Edit Personnel</li>
 *   <li>Delete Personnel</li>
 *   <li>Refresh Table</li>
 *   <li>Export to Excel or CSV</li>
 * </ul>
 *
 * <p>Design:</p>
 * <ul>
 *   <li>Single JOINed DAO query per page load — no N+1 per-row enrichment.</li>
 *   <li>Pagination: 25 / 50 / 100 rows per page, Previous / Next, page info.</li>
 *   <li>Debounced search (~300 ms) + Enter-to-search.</li>
 *   <li>Empty state panel when zero records match.</li>
 *   <li>Functional action buttons in the Actions column.</li>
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
    private String currentRegion = "All";
    private String currentDistrict = "All";

    // UI components
    private JTable table;
    private DefaultTableModel model;
    private JTextField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private JComboBox<String> cmbRegionFilter;
    private JComboBox<String> cmbDistrictFilter;
    private JComboBox<String> cmbPageSize;
    private JButton btnPrev, btnNext;
    private JLabel lblPageInfo;

    // Toolbar action buttons
    private JButton btnAddPersonnel;
    private JButton btnViewDetails;
    private JButton btnEditPersonnel;
    private JButton btnDeletePersonnel;
    private JButton btnRefresh;
    private JButton btnResetPassword;
    private JButton btnExport;

    // Stat card value labels
    private JLabel statTotalVal;
    private JLabel statActiveVal;
    private JLabel statPendingVal;
    private JLabel statRejectedVal;
    private JLabel statSuspendedVal;

    // Error banner
    private JLabel lblErrorBanner;

    private JScrollPane tableScroll;
    private PersonnelActionColumn actionColumn;

    // Table columns
    private static final String[] COLUMNS = {
        "Personnel ID", "Full Name", "Employee Number", "Position",
        "Assigned Office", "District", "Region", "Username",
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
        JPanel stats = new JPanel(new GridLayout(1, 5, 12, 0));
        stats.setOpaque(false);
        stats.setBorder(new EmptyBorder(10, 0, 10, 0));

        Object[] c1 = UiKit.statCardWithValue("Total Personnel", "0", UiKit.NAVY);
        statTotalVal = (JLabel) c1[1];
        Object[] c2 = UiKit.statCardWithValue("Active Personnel", "0", UiKit.EMERALD_700);
        statActiveVal = (JLabel) c2[1];
        Object[] c3 = UiKit.statCardWithValue("Pending Approval", "0", UiKit.AMBER_800);
        statPendingVal = (JLabel) c3[1];
        Object[] c4 = UiKit.statCardWithValue("Rejected Accounts", "0", UiKit.RED_800);
        statRejectedVal = (JLabel) c4[1];
        Object[] c5 = UiKit.statCardWithValue("Suspended Accounts", "0", UiKit.SLATE_500);
        statSuspendedVal = (JLabel) c5[1];

        stats.add((JPanel) c1[0]);
        stats.add((JPanel) c2[0]);
        stats.add((JPanel) c3[0]);
        stats.add((JPanel) c4[0]);
        stats.add((JPanel) c5[0]);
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

        cmbRegionFilter = new JComboBox<>(new String[]{"All"});
        cmbRegionFilter.setPreferredSize(new Dimension(150, 36));
        UiKit.setFieldHeight(cmbRegionFilter);

        cmbDistrictFilter = new JComboBox<>(new String[]{"All"});
        cmbDistrictFilter.setPreferredSize(new Dimension(150, 36));
        UiKit.setFieldHeight(cmbDistrictFilter);

        cmbPageSize = new JComboBox<>(new String[]{"25", "50", "100"});
        cmbPageSize.setPreferredSize(new Dimension(70, 36));
        UiKit.setFieldHeight(cmbPageSize);

        btnPrev = UiKit.ghostButton("Previous");
        btnNext = UiKit.ghostButton("Next");
        lblPageInfo = new JLabel("Page 1 of 1");
        lblPageInfo.setFont(UiKit.F_FIELD);
        lblPageInfo.setForeground(UiKit.SLATE_700);

        btnRefresh = UiKit.ghostButton("Refresh");
        btnViewDetails = UiKit.primaryButton("View Details");
        btnAddPersonnel = UiKit.primaryButton("Add Personnel",
            Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE));
        btnEditPersonnel = UiKit.primaryButton("Edit Personnel",
            Icons.get(Icons.Kind.EDIT, 16, UiKit.WHITE));
        btnDeletePersonnel = UiKit.dangerButton("Delete Personnel",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnResetPassword = UiKit.ghostButton("Reset Password",
            Icons.get(Icons.Kind.REFRESH, 16, UiKit.SLATE_700));
        btnExport = UiKit.primaryButton("Export to CSV",
            Icons.get(Icons.Kind.SAVE, 16, UiKit.WHITE));

        toolbar.add(txtSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(cmbRegionFilter);
        toolbar.add(cmbDistrictFilter);
        toolbar.add(new JLabel("Rows:"));
        toolbar.add(cmbPageSize);
        toolbar.add(btnPrev);
        toolbar.add(lblPageInfo);
        toolbar.add(btnNext);
        toolbar.add(btnRefresh);
        toolbar.add(btnViewDetails);
        toolbar.add(btnAddPersonnel);
        toolbar.add(btnEditPersonnel);
        toolbar.add(btnDeletePersonnel);
        toolbar.add(btnResetPassword);
        toolbar.add(btnExport);

        if (!isAdmin) {
            btnAddPersonnel.setVisible(false);
            btnEditPersonnel.setVisible(false);
            btnDeletePersonnel.setVisible(false);
            btnResetPassword.setVisible(false);
            btnExport.setVisible(false);
        }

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
        table.setRowHeight(44); // accommodate prominent action buttons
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
        // Actions column — wide enough for prominent action buttons
        table.getColumnModel().getColumn(11).setPreferredWidth(420);
        table.getColumnModel().getColumn(11).setMaxWidth(520);

        table.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());

        // Install the functional button renderer for the Actions column.
        actionColumn = new PersonnelActionColumn(11, isAdmin);
        table.getColumnModel().getColumn(11).setCellRenderer(actionColumn);

        tableScroll = new JScrollPane(table);
        UiKit.styleScroll(tableScroll);
        add(tableScroll, BorderLayout.CENTER);

        // ================= Load reference data (regions, districts) =================
        loadRegionFilter();
        loadDistrictFilter();

        // Wire region/district filter cascade
        cmbRegionFilter.addActionListener(e -> {
            currentRegion = (String) cmbRegionFilter.getSelectedItem();
            loadDistrictFilter();
            page = 0;
            loadPage();
        });
        cmbDistrictFilter.addActionListener(e -> {
            currentDistrict = (String) cmbDistrictFilter.getSelectedItem();
            page = 0;
            loadPage();
        });

        // ================= BUTTON ACTIONS =================
        btnRefresh.addActionListener(e -> { page = 0; loadPage(); });
        btnResetPassword.addActionListener(e -> resetPassword());
        btnPrev.addActionListener(e -> { if (page > 0) { page--; loadPage(); } });
        btnNext.addActionListener(e -> { if (page < totalPages - 1) { page++; loadPage(); } });
        btnViewDetails.addActionListener(e -> viewDetails());
        btnAddPersonnel.addActionListener(e -> addPersonnel());
        btnEditPersonnel.addActionListener(e -> editPersonnel());
        btnDeletePersonnel.addActionListener(e -> deletePersonnel());
        btnExport.addActionListener(e -> exportToCsv());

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

    /* ================= Reference Data Loading ================= */

    private void loadRegionFilter() {
        cmbRegionFilter.removeAllItems();
        cmbRegionFilter.addItem("All");
        try {
            java.util.List<tvmis_villegas.region.LtoOffice> offices =
                RegionXiService.listOffices();
            java.util.Set<String> regions = new java.util.LinkedHashSet<>();
            for (tvmis_villegas.region.LtoOffice office : offices) {
                String r = office.getRegionName();
                if (r != null && !r.isEmpty()) regions.add(r);
            }
            for (String r : regions) {
                cmbRegionFilter.addItem(r);
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private void loadDistrictFilter() {
        cmbDistrictFilter.removeAllItems();
        cmbDistrictFilter.addItem("All");
        String region = (String) cmbRegionFilter.getSelectedItem();
        if ("All".equals(region)) region = null;
        try (ConnectionWrapper cw = new ConnectionWrapper()) {
            java.sql.Connection conn = cw.conn;
            String sql = "SELECT DISTINCT o.district FROM lto_offices o " +
                         "LEFT JOIN regions r ON r.region_id = o.region_id " +
                         "WHERE o.is_active = 1";
            List<Object> params = new ArrayList<>();
            if (region != null) {
                sql += " AND r.region_name = ?";
                params.add(region);
            }
            sql += " ORDER BY o.district";
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
                int i = 1;
                for (Object p : params) ps.setObject(i++, p);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String d = rs.getString("district");
                        if (d != null && !d.isEmpty()) cmbDistrictFilter.addItem(d);
                    }
                }
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }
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
            totalRecords = personnelDao.count(currentKeyword, currentStatus,
                    "All".equals(currentRegion) ? null : currentRegion,
                    "All".equals(currentDistrict) ? null : currentDistrict);
            statTotalVal.setText(String.valueOf(totalRecords));
            statActiveVal.setText(String.valueOf(countByStatus("ACTIVE")));
            statPendingVal.setText(String.valueOf(countByStatus("PENDING")));
            statRejectedVal.setText(String.valueOf(countByStatus("REJECTED")));
            statSuspendedVal.setText(String.valueOf(countByStatus("SUSPENDED")));
        } catch (Exception ex) {
            statTotalVal.setText("—");
            statActiveVal.setText("—");
            statPendingVal.setText("—");
            statRejectedVal.setText("—");
            statSuspendedVal.setText("—");
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private int countByStatus(String status) {
        try {
            return personnelDao.count(currentKeyword, status,
                    "All".equals(currentRegion) ? null : currentRegion,
                    "All".equals(currentDistrict) ? null : currentDistrict);
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
            return 0;
        }
    }

    /* ================= Page Loading (single JOINed query) ================= */

    private void loadPage() {
        new SwingWorker<Void, String>() {
            private String error;
            private List<Personnel> list;

            @Override
            protected Void doInBackground() throws Exception {
                try {
                    int offset = page * pageSize;
                    list = personnelDao.findAll(offset, pageSize, currentKeyword, currentStatus,
                            "All".equals(currentRegion) ? null : currentRegion,
                            "All".equals(currentDistrict) ? null : currentDistrict);
                    totalRecords = personnelDao.count(currentKeyword, currentStatus,
                            "All".equals(currentRegion) ? null : currentRegion,
                            "All".equals(currentDistrict) ? null : currentDistrict);
                    totalPages = Math.max(1, (int) Math.ceil((double) totalRecords / pageSize));
                    if (page >= totalPages) page = totalPages - 1;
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
                renderTable(list);
                updatePaginationControls();
                loadStatistics();
            }
        }.execute();
    }

    private List<Personnel> currentList = java.util.Collections.emptyList();

    private void renderTable(List<Personnel> list) {
        actionColumn.rowRegions.clear();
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
        btnViewDetails.setEnabled(hasSelection);
        btnEditPersonnel.setEnabled(isAdmin && hasSelection);
        btnDeletePersonnel.setEnabled(isAdmin && hasSelection);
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
        d.setSize(620, 560);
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

    /* ================= CRUD Actions ================= */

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

    /* ================= Reset Password ================= */

    private void resetPassword() {
        int pid = getSelectedPid();
        if (pid < 0) {
            showMsg(PersonnelManagementPanel.this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = getSelectedName();
        String status = getSelectedStatus();

        String newPass = JOptionPane.showInputDialog(this,
            "Enter new password for \"" + name + "\":",
            "Reset Password", JOptionPane.QUESTION_MESSAGE);
        if (newPass == null || newPass.trim().isEmpty()) return;

        int adminId = Session.getInstance().getPersonnelId();
        int accountId = getAccountIdByPersonnel(pid);
        if (accountId < 0) {
            showMsg(PersonnelManagementPanel.this, "Could not find account record.", "Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
            java.sql.PreparedStatement ps = conn.prepareStatement(
                "UPDATE users SET password_hash = ? WHERE user_id = ?");
            tvmis_villegas.security.PasswordHasher hasher = new tvmis_villegas.security.PasswordHasher();
            String salt = hasher.generateSalt();
            String hash = hasher.hashPassword(newPass.trim(), salt);
            ps.setString(1, hash);
            ps.setInt(2, accountId);
            ps.executeUpdate();
            ps.close();
            conn.close();

            try {
                ServiceFactory.getActivityLogService().log(adminId, "RESET_PASSWORD",
                    "user_accounts", accountId, null, "Password reset for " + name);
            } catch (Exception ignored) {}

            showMsg(PersonnelManagementPanel.this, "Password reset successfully for " + name,
                "Password Reset", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
            showMsg(PersonnelManagementPanel.this, "Failed to reset password: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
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

    /* ================= Add / Edit / Delete Personnel ================= */

    private void addPersonnel() {
        PersonnelAddEditDialog dlg = new PersonnelAddEditDialog(SwingUtilities.getWindowAncestor(this));
        dlg.setVisible(true);
        if (dlg.isSaved()) {
            page = 0;
            loadPage();
            loadStatistics();
            loadRegionFilter();
            loadDistrictFilter();
        }
    }

    private void editPersonnel() {
        int pid = getSelectedPid();
        if (pid < 0) {
            showMsg(PersonnelManagementPanel.this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        PersonnelAddEditDialog dlg = new PersonnelAddEditDialog(SwingUtilities.getWindowAncestor(this), pid);
        dlg.setVisible(true);
        if (dlg.isSaved()) {
            page = 0;
            loadPage();
            loadStatistics();
        }
    }

    private void deletePersonnel() {
        int pid = getSelectedPid();
        if (pid < 0) {
            showMsg(PersonnelManagementPanel.this, "Select a personnel record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = getSelectedName();
        String status = getSelectedStatus();

        // Prevent deleting the currently logged-in administrator
        int currentUserId = Session.getInstance().getPersonnelId();
        if (pid == currentUserId) {
            showMsg(PersonnelManagementPanel.this, "You cannot delete your own account.", "Invalid Action",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Warn if account is active — suggest deactivation instead
        if ("ACTIVE".equalsIgnoreCase(status)) {
            int choice = JOptionPane.showConfirmDialog(PersonnelManagementPanel.this,
                "\"" + name + "\" has an ACTIVE account.\n\n" +
                "Permanent deletion is only recommended for PENDING, REJECTED, or INACTIVE accounts.\n\n" +
                "Would you like to deactivate the account instead?",
                "Active Account Detected",
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.CANCEL_OPTION || choice == JOptionPane.CLOSED_OPTION) {
                return;
            }
            if (choice == JOptionPane.YES_OPTION) {
                toggleAccount(false);
                return;
            }
            // NO_OPTION = proceed with delete
        }

        int confirm = JOptionPane.showConfirmDialog(PersonnelManagementPanel.this,
            "Permanently delete personnel record \"" + name + "\"?\n\n" +
            "This action cannot be undone. All related user and employee records will be removed.\n" +
            "Audit log entries will be preserved.",
            "Confirm Permanent Delete",
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        boolean ok = personnelDao.hardDelete(pid);
        if (ok) {
            try {
                ServiceFactory.getActivityLogService().log(adminId, "DELETE_PERSONNEL",
                    "personnel", pid, null, "Permanently deleted personnel: " + name);
            } catch (Exception ignored) {}
            showMsg(PersonnelManagementPanel.this, "Personnel deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
            page = 0;
            loadPage();
            loadStatistics();
        } else {
            showMsg(PersonnelManagementPanel.this,
                "Could not delete personnel. The record may have associated violation/apprehension records.\n" +
                "Use Deactivate instead to disable the account.",
                "Delete Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    /* ================= Export to CSV ================= */

    private void exportToCsv() {
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "No records to export.", "Export", JOptionPane.WARNING_MESSAGE);
            return;
        }

        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setDialogTitle("Export Personnel to CSV");
        String timestamp = LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        chooser.setSelectedFile(new java.io.File("personnel_" + timestamp + ".csv"));
        int result = chooser.showSaveDialog(this);
        if (result != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        try (java.io.FileWriter writer = new java.io.FileWriter(file)) {
            writer.write("TVMIS Personnel Export - LTO Region XI");
            writer.write(System.lineSeparator());
            writer.write("Generated: " + LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            writer.write(System.lineSeparator());
            writer.write(System.lineSeparator());

            for (int i = 0; i < model.getColumnCount(); i++) {
                writer.write(csvEscape(model.getColumnName(i)));
                if (i < model.getColumnCount() - 1) writer.write(",");
            }
            writer.write(System.lineSeparator());

            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) {
                    Object v = model.getValueAt(r, c);
                    // Skip the Actions column (non-exportable)
                    if (c == 11) continue;
                    writer.write(csvEscape(v == null ? "" : String.valueOf(v)));
                    if (c < model.getColumnCount() - 1 && c != 11) writer.write(",");
                }
                writer.write(System.lineSeparator());
            }

            JOptionPane.showMessageDialog(this,
                "Exported " + model.getRowCount() + " record(s) to " + file.getName(),
                "Export", JOptionPane.INFORMATION_MESSAGE);
        } catch (java.io.IOException ex) {
            ErrorReporter.unexpected("UI", ex);
            JOptionPane.showMessageDialog(this,
                "Export failed: " + ex.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String csvEscape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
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
     * Paints prominent, clickable action buttons in the Actions column and activates
     * them on a single click via table-level hit detection.
     * Buttons are painted directly (not as child JComponents) so they render
     * reliably as a JTable cell renderer — child components in a renderer panel
     * are often not painted by the look and feel.
     */
    private class PersonnelActionColumn extends JPanel implements TableCellRenderer, MouseListener {

        private static final int BTN_W = 120, BTN_H = 38, GAP = 12;
        private static final int ARC = 10;

        private final int column;
        private final boolean isAdmin;

        private final Map<Integer, List<ButtonRegion>> rowRegions = new HashMap<>();
        private int currentRow = -1;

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
            setOpaque(true);
            table.addMouseListener(this);
        }

        @Override
        public Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int col) {
            Object statusVal = table.getValueAt(row, 8);
            String status = statusVal == null ? "" : String.valueOf(statusVal).toUpperCase();
            int pid;
            try {
                pid = (Integer) table.getValueAt(row, 0);
            } catch (Exception ex) {
                pid = -1;
            }
            String name = String.valueOf(table.getValueAt(row, 1));

            currentRow = row;

            Rectangle cell = table.getCellRect(row, col, false);
            int cellW = cell.width;
            int cellH = cell.height;

            List<String> actions = new ArrayList<>();
            if ("PENDING".equals(status)) {
                actions.add("approve");
                actions.add("reject");
            } else if ("ACTIVE".equals(status)) {
                actions.add("suspend");
            } else if ("SUSPENDED".equals(status) || "INACTIVE".equals(status)) {
                actions.add("reactivate");
            }
            actions.add("view");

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

            setBackground(isSelected ? new Color(235, 245, 255)
                    : (row % 2 == 0 ? UiKit.WHITE : UiKit.SLATE_50));
            setBounds(cell);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            List<ButtonRegion> regions = rowRegions.get(currentRow);
            if (regions == null) {
                g2.dispose();
                return;
            }

            for (ButtonRegion br : regions) {
                boolean enabled = "view".equals(br.action) || isAdmin;
                Color bg = buttonColor(br.action, enabled);
                Color fg = enabled ? Color.WHITE : new Color(148, 163, 184);

                // Button body — rounded rectangle
                g2.setColor(bg);
                g2.fillRoundRect(br.bounds.x, br.bounds.y, BTN_W, BTN_H, ARC, ARC);

                // Button border — slightly darker than background for definition
                g2.setColor(enabled ? new Color(148, 163, 184) : new Color(203, 213, 225));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(br.bounds.x, br.bounds.y, BTN_W, BTN_H, ARC, ARC);

                // Button text — bold, centered
                g2.setColor(fg);
                g2.setFont(UiKit.F_BTN.deriveFont(Font.BOLD, 13f));
                FontMetrics fm = g2.getFontMetrics();
                String label = br.action.substring(0, 1).toUpperCase() + br.action.substring(1);
                int tx = br.bounds.x + (BTN_W - fm.stringWidth(label)) / 2;
                int ty = br.bounds.y + ((BTN_H + fm.getAscent() - fm.getDescent()) / 2);
                g2.drawString(label, tx, ty);
            }

            g2.dispose();
        }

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

        private Color buttonColor(String action, boolean enabled) {
            if (!enabled) return new Color(226, 232, 240);
            switch (action) {
                case "approve":  return new Color(16, 185, 129);   // bright emerald
                case "reject":   return new Color(239, 68, 68);    // bright red
                case "suspend":  return new Color(245, 158, 11);   // bright amber
                case "reactivate": return new Color(37, 99, 235);  // bright blue
                default: // view
                    return new Color(59, 130, 246); // bright LTO blue
            }
        }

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

    /* ================= ConnectionWrapper (helper for filter queries) ================= */

    private static class ConnectionWrapper implements java.lang.AutoCloseable {
        java.sql.Connection conn;
        ConnectionWrapper() throws SQLException {
            conn = tvmis_villegas.db.DatabaseConnection.getConnection();
        }
        @Override
        public void close() {
            // Do not close the shared connection; it is managed by DatabaseConnection.
        }
    }
}

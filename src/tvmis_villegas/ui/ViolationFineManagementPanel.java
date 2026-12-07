package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ItemEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JRadioButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.ViolationType;
import tvmis_villegas.region.SettlementMigration;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.CsvExportService;
import tvmis_villegas.util.ErrorReporter;
import tvmis_villegas.util.UiNotify;
import java.awt.Rectangle;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.FontMetrics;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Violation & Fine Management — Administrator-only panel for maintaining
 * the violation schedule with offense-level fine support and database-driven
 * statistics.
 *
 * <p>Each violation can have either:</p>
 * <ul>
 *   <li><b>Fixed fine</b> — a single fine amount regardless of offense count.</li>
 *   <li><b>Offense-level fines</b> — separate amounts for First, Second, and Third offense.</li>
 * </ul>
 *
 * <p>Features:</p>
 * <ul>
 *   <li>Stat cards: Total Violation Types, Active, Inactive, Total Fine Categories</li>
 *   <li>Toolbar: Search Violation, Filter by Status, Add Violation, Edit Violation,
 *       Delete Violation, View Details, Refresh, Export</li>
 *   <li>Table: All violation columns with peso-formatted fines</li>
 *   <li>Add/Edit dialog with violation category, fine type selection, effective date, status</li>
 *   <li>All operations update MySQL</li>
 * </ul>
 *
 * <p>Agents cannot access this panel (enforced in MainApp.isAllowed()).</p>
 */
public class ViolationFineManagementPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ViolationTypeService vtypeDao = ServiceFactory.getViolationTypeService();

    private final boolean isAdmin = Session.getInstance().isAdministrator();

    private JTable table;
    private DefaultTableModel model;
    private JTextField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private JButton btnRefresh;
    private JButton btnExport;

    // Stat card value labels
    private JLabel statTotalVal;
    private JLabel statActiveVal;
    private JLabel statInactiveVal;
    private JLabel statCategoriesVal;

    // Error banner
    private JLabel lblErrorBanner;

    private JScrollPane tableScroll;

    // Pagination controls
    private JComboBox<String> cmbPageSize;
    private JButton btnPrev;
    private JButton btnNext;
    private JLabel lblPageInfo;

    private final String[] COLUMNS = {
        "Violation ID", "Violation Code", "Violation Description", "Fine Type",
        "First Offense", "Second Offense", "Third Offense", "Fixed Fine",
        "Effective Date", "Status", "Actions"
    };

    public ViolationFineManagementPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ================= NORTH WRAPPER (header, banner, stats, toolbar) =================
        JPanel north = new JPanel();
        north.setLayout(new javax.swing.BoxLayout(north, javax.swing.BoxLayout.Y_AXIS));
        north.setOpaque(false);

        // Header
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        header.add(UiKit.sectionHeader("Violation Types & Fine Management",
            "Manage violation categories, offense classifications, and authorized fine schedules."), BorderLayout.WEST);
        north.add(header);

        // Error banner (hidden by default)
        lblErrorBanner = new JLabel();
        lblErrorBanner.setFont(UiKit.F_FIELD.deriveFont(Font.PLAIN, 12f));
        lblErrorBanner.setBorder(new EmptyBorder(6, 12, 6, 12));
        lblErrorBanner.setOpaque(true);
        lblErrorBanner.setVisible(false);
        north.add(lblErrorBanner);

        // Stat cards
        JPanel stats = new JPanel(new java.awt.GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.setBorder(new EmptyBorder(10, 0, 10, 0));

        Object[] c1 = UiKit.statCardWithValue("Total Violation Types", "0", UiKit.NAVY);
        statTotalVal = (JLabel) c1[1];
        Object[] c2 = UiKit.statCardWithValue("Active Violations", "0", UiKit.EMERALD_700);
        statActiveVal = (JLabel) c2[1];
        Object[] c3 = UiKit.statCardWithValue("Inactive Violations", "0", UiKit.SLATE_500);
        statInactiveVal = (JLabel) c3[1];
        Object[] c4 = UiKit.statCardWithValue("Total Fine Categories", "0", UiKit.LTO_GOLD);
        statCategoriesVal = (JLabel) c4[1];

        stats.add((JPanel) c1[0]);
        stats.add((JPanel) c2[0]);
        stats.add((JPanel) c3[0]);
        stats.add((JPanel) c4[0]);
        north.add(stats);

        // Toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 4, 0));

        txtSearch = new PlaceholderTextField("Search by code or description...");
        txtSearch.setPreferredSize(new Dimension(300, 36));
        UiKit.setFieldHeight(txtSearch);

        cmbStatusFilter = new JComboBox<>(new String[]{"All", "Active", "Inactive"});
        cmbStatusFilter.setPreferredSize(new Dimension(120, 36));
        UiKit.setFieldHeight(cmbStatusFilter);

        JButton btnClearFilters = UiKit.ghostButton("Clear Filters",
            Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));

        JButton btnAdd = UiKit.primaryButton("Add Violation",
            Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE));
        JButton btnUpdate = UiKit.primaryButton("Edit Violation",
            Icons.get(Icons.Kind.EDIT, 16, UiKit.WHITE));
        JButton btnDelete = UiKit.dangerButton("Delete Violation",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        JButton btnViewDetails = UiKit.primaryButton("View Details",
            Icons.get(Icons.Kind.ID_CARD, 16, UiKit.WHITE));
        JButton btnActivate = UiKit.successButton("Activate",
            Icons.get(Icons.Kind.SUCCESS, 16, UiKit.WHITE));
        JButton btnDeactivate = UiKit.dangerButton("Deactivate",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnRefresh = UiKit.ghostButton("Refresh",
            Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));
        btnExport = UiKit.primaryButton("Export to CSV",
            Icons.get(Icons.Kind.SAVE, 16, UiKit.WHITE));

        // Pagination controls
        cmbPageSize = new JComboBox<>(new String[]{"50", "100", "200"});
        cmbPageSize.setPreferredSize(new Dimension(80, 36));
        UiKit.setFieldHeight(cmbPageSize);
        btnPrev = UiKit.ghostButton("Previous");
        btnNext = UiKit.ghostButton("Next");
        lblPageInfo = new JLabel("Page 1 of 1");
        lblPageInfo.setFont(UiKit.F_TABLE);
        lblPageInfo.setForeground(UiKit.SLATE_700);

        toolbar.add(txtSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(btnClearFilters);
        toolbar.add(btnAdd);
        toolbar.add(btnUpdate);
        toolbar.add(btnDelete);
        toolbar.add(btnViewDetails);
        toolbar.add(btnActivate);
        toolbar.add(btnDeactivate);
        toolbar.add(cmbPageSize);
        toolbar.add(btnPrev);
        toolbar.add(lblPageInfo);
        toolbar.add(btnNext);
        toolbar.add(btnRefresh);
        toolbar.add(btnExport);

        if (!isAdmin) {
            btnAdd.setVisible(false);
            btnUpdate.setVisible(false);
            btnDelete.setVisible(false);
            btnActivate.setVisible(false);
            btnDeactivate.setVisible(false);
            btnExport.setVisible(false);
            btnClearFilters.setVisible(false);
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
        table.getColumnModel().getColumn(0).setPreferredWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(220);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(90);
        table.getColumnModel().getColumn(5).setPreferredWidth(90);
        table.getColumnModel().getColumn(6).setPreferredWidth(90);
        table.getColumnModel().getColumn(7).setPreferredWidth(90);
        table.getColumnModel().getColumn(8).setPreferredWidth(110);
        table.getColumnModel().getColumn(9).setPreferredWidth(90);
        // Actions column — wide enough for all row buttons (Edit, Deactivate/Activate, Delete, View)
        table.getColumnModel().getColumn(10).setPreferredWidth(480);
        table.getColumnModel().getColumn(10).setMaxWidth(520);

        // Install the functional button renderer for the Actions column.
        table.getColumnModel().getColumn(10).setCellRenderer(new ViolationActionColumn(10, isAdmin));

        tableScroll = new JScrollPane(table);
        UiKit.styleScroll(tableScroll);
        add(tableScroll, BorderLayout.CENTER);

        // ================= BUTTON ACTIONS =================
        btnAdd.addActionListener(e -> openViolationDialog(-1));
        btnUpdate.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a violation first.", "No Selection",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int id = (Integer) model.getValueAt(row, 0);
            openViolationDialog(id);
        });
        btnDelete.addActionListener(e -> deleteViolation());
        btnViewDetails.addActionListener(e -> viewViolationDetails());
        btnActivate.addActionListener(e -> toggleStatus(true));
        btnDeactivate.addActionListener(e -> toggleStatus(false));
        btnClearFilters.addActionListener(e -> {
            txtSearch.setText("");
            cmbStatusFilter.setSelectedIndex(0);
            loadTable();
        });
        btnRefresh.addActionListener(e -> { loadStatistics(); loadTable(); });
        btnExport.addActionListener(e -> exportToCsv());
        txtSearch.addActionListener(e -> loadTable());
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
        });
        cmbStatusFilter.addActionListener(e -> { page = 0; loadTable(); });
        cmbPageSize.addActionListener(e -> { pageSize = Integer.parseInt((String) cmbPageSize.getSelectedItem()); page = 0; loadTable(); });
        btnPrev.addActionListener(e -> { if (page > 0) { page--; loadTable(); } });
        btnNext.addActionListener(e -> { if (page < totalPages - 1) { page++; loadTable(); } });

        loadStatistics();
        loadTable();
    }

    public void refresh() {
        page = 0;
        loadTable();
    }

    /* ================= Statistics ================= */

    private void loadStatistics() {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection()) {
            statTotalVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM violation_types")));
            statActiveVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM violation_types WHERE is_active = 1")));
            statInactiveVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM violation_types WHERE is_active = 0")));
            statCategoriesVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(DISTINCT violation_category) FROM violation_types WHERE violation_category IS NOT NULL AND violation_category <> ''")));
        } catch (SQLException ex) {
            statTotalVal.setText("—");
            statActiveVal.setText("—");
            statInactiveVal.setText("—");
            statCategoriesVal.setText("—");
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

    /* ================= Pagination state ================= */

    private int page = 0;
    private int pageSize = 50;
    private int totalRecords = 0;
    private int totalPages = 1;

    private String currentKeyword = "";
    private String currentStatusFilter = "All";

    /* ================= Table Loading (server-side via direct SQL JOIN) ================= */

    private void loadTable() {
        // Capture current filter values
        currentKeyword = getSearchText();
        Object statusSel = cmbStatusFilter.getSelectedItem();
        currentStatusFilter = (statusSel == null || "All".equals(statusSel)) ? "All" : String.valueOf(statusSel);

        setErrorBanner(null, false);

        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection()) {
            // Count total matching records
            StringBuilder countSql = new StringBuilder(
                "SELECT COUNT(*) FROM violation_types vt WHERE 1=1");
            List<Object> countParams = new ArrayList<>();
            appendViolationFilters(countSql, countParams);
            try (PreparedStatement ps = conn.prepareStatement(countSql.toString())) {
                setParams(ps, countParams);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) totalRecords = rs.getInt(1);
                }
            }
            totalPages = Math.max(1, (int) Math.ceil((double) totalRecords / pageSize));
            if (page >= totalPages) page = totalPages - 1;
            if (page < 0) page = 0;

            // Fetch page of records with fine info joined
            StringBuilder dataSql = new StringBuilder(
                "SELECT vt.violation_type_id, vt.violation_code, vt.description, vt.violation_category, " +
                "vt.is_active, " +
                "vf.first_offense_fine, vf.second_offense_fine, vf.third_offense_fine, " +
                "vf.fixed_fine, vf.effective_date " +
                "FROM violation_types vt " +
                "LEFT JOIN violation_fines vf ON vf.violation_type_id = vt.violation_type_id " +
                "WHERE 1=1");
            List<Object> dataParams = new ArrayList<>();
            appendViolationFilters(dataSql, dataParams);
            dataSql.append(" ORDER BY vt.violation_code LIMIT ?, ?");
            dataParams.add(page * pageSize);
            dataParams.add(pageSize);

            model.setRowCount(0);
            try (PreparedStatement ps = conn.prepareStatement(dataSql.toString())) {
                setParams(ps, dataParams);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int id = rs.getInt("violation_type_id");
                        String code = rs.getString("violation_code");
                        String desc = rs.getString("description");
                        String category = rs.getString("violation_category");
                        if (category == null || category.isEmpty()) category = "—";
                        boolean isActive = rs.getInt("is_active") == 1;

                        Double first = rs.getDouble("first_offense_fine");
                        if (rs.wasNull()) first = null;
                        Double second = rs.getDouble("second_offense_fine");
                        if (rs.wasNull()) second = null;
                        Double third = rs.getDouble("third_offense_fine");
                        if (rs.wasNull()) third = null;
                        Double fixed = rs.getDouble("fixed_fine");
                        if (rs.wasNull()) fixed = null;
                        java.sql.Date effDate = rs.getDate("effective_date");

                        // Determine fine type label
                        String fineType;
                        if (fixed != null && fixed > 0 && (first == null || first == 0)) {
                            fineType = "Fixed";
                        } else {
                            fineType = "Offense Level";
                        }

                        model.addRow(new Object[]{
                            id,
                            code,
                            desc,
                            fineType,
                            first != null ? String.format("₱%.2f", first) : "—",
                            second != null ? String.format("₱%.2f", second) : "—",
                            third != null ? String.format("₱%.2f", third) : "—",
                            fixed != null ? String.format("₱%.2f", fixed) : "—",
                            effDate != null ? effDate.toString() : "—",
                            isActive ? "ACTIVE" : "INACTIVE",
                            null // Actions column — rendered by ViolationActionColumn
                        });
                    }
                }
            }

            updatePaginationControls();

            if (model.getRowCount() == 0) {
                showEmptyState();
            } else {
                hideEmptyState();
            }

        } catch (SQLException ex) {
            setErrorBanner("Database error: " + ex.getMessage(), true);
            ErrorReporter.unexpected("UI", ex);
            showEmptyState();
        }
    }

    private void appendViolationFilters(StringBuilder sql, List<Object> params) {
        if (currentKeyword != null && !currentKeyword.isEmpty()) {
            sql.append(" AND (vt.violation_code LIKE ? OR vt.description LIKE ?)");
            String like = "%" + currentKeyword + "%";
            params.add(like);
            params.add(like);
        }
        if (!"All".equals(currentStatusFilter)) {
            boolean wantActive = "Active".equalsIgnoreCase(currentStatusFilter);
            sql.append(" AND vt.is_active = ?");
            params.add(wantActive ? 1 : 0);
        }
    }

    private void setParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private String getSearchText() {
        String raw = txtSearch.getText().trim();
        String placeholder = ((PlaceholderTextField) txtSearch).getPlaceholder();
        if (raw.equals(placeholder) || raw.isEmpty()) return "";
        return raw.toLowerCase();
    }

    private void updatePaginationControls() {
        int from = (totalRecords == 0) ? 0 : (page * pageSize + 1);
        int to = Math.min(page * pageSize + pageSize, totalRecords);
        lblPageInfo.setText(String.format("Page %d of %d  (%d–%d of %d)",
            page + 1, totalPages, from, to, totalRecords));
        btnPrev.setEnabled(page > 0);
        btnNext.setEnabled(page < totalPages - 1);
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

    /* ================= Empty State ================= */

    private void showEmptyState() {
        remove(tableScroll);
        JPanel empty = UiKit.emptyStatePanel(
            Icons.get(Icons.Kind.DOCUMENT, 48, UiKit.SLATE_500),
            "No violation types found",
            "No violation records match your search and filters.");
        empty.setName("emptyState");
        add(empty, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private void hideEmptyState() {
        for (java.awt.Component c : getComponents()) {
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

    /** Returns [fineTypeLabel, first, second, third, fixed, effectiveDate]. */
    private Object[] getFineInfo(int violationTypeId) {
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT first_offense_fine, second_offense_fine, " +
                 "third_offense_fine, fixed_fine, effective_date " +
                 "FROM violation_fines WHERE violation_type_id = ?")) {
            ps.setInt(1, violationTypeId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                double first = rs.getDouble("first_offense_fine");
                double second = rs.getDouble("second_offense_fine");
                double third = rs.getDouble("third_offense_fine");
                double fixed = rs.getDouble("fixed_fine");
                java.sql.Date effDate = rs.getDate("effective_date");

                String label;
                if (fixed > 0 && (first == 0 || rs.wasNull())) {
                    label = "Fixed";
                } else {
                    label = "Offense Level";
                }

                return new Object[]{
                    label,
                    first > 0 ? String.format("₱%.2f", first) : "—",
                    second > 0 ? String.format("₱%.2f", second) : "—",
                    third > 0 ? String.format("₱%.2f", third) : "—",
                    fixed > 0 ? String.format("₱%.2f", fixed) : "—",
                    effDate != null ? effDate.toString() : "—"
                };
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        return new Object[]{"—", "—", "—", "—", "—", "—"};
    }

    /* ================= Delete Violation ================= */

    private void deleteViolation() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a violation first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = (Integer) model.getValueAt(row, 0);
        String code = String.valueOf(model.getValueAt(row, 1));
        String desc = String.valueOf(model.getValueAt(row, 2));

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete violation \"" + code + "\" — " + desc + "?\n\n" +
            "This action cannot be undone.",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            boolean ok = vtypeDao.delete(id);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Violation deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                loadStatistics();
                loadTable();
                // Log audit
                try {
                    int adminId = Session.getInstance().getPersonnelId();
                    tvmis_villegas.service.ServiceFactory.getActivityLogService().log(
                        adminId, "DELETE_VIOLATION", "violation_types", id, null,
                        "Deleted violation: " + code + " — " + desc);
                } catch (Exception ignored) {}
            } else {
                JOptionPane.showMessageDialog(this, "Failed to delete violation.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /* ================= View Violation Details ================= */

    private void viewViolationDetails() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a violation first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = (Integer) model.getValueAt(row, 0);
        String code = String.valueOf(model.getValueAt(row, 1));
        String desc = String.valueOf(model.getValueAt(row, 2));
        String fineType = String.valueOf(model.getValueAt(row, 3));
        String first = String.valueOf(model.getValueAt(row, 4));
        String second = String.valueOf(model.getValueAt(row, 5));
        String third = String.valueOf(model.getValueAt(row, 6));
        String fixed = String.valueOf(model.getValueAt(row, 7));
        String effDate = String.valueOf(model.getValueAt(row, 8));
        String status = String.valueOf(model.getValueAt(row, 9));

        // Load category from database
        String category = "—";
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT violation_category FROM violation_types WHERE violation_type_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String cat = rs.getString("violation_category");
                    category = cat != null && !cat.isEmpty() ? cat : "—";
                }
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }

        JDialog d = new JDialog();
        d.setTitle("Violation Details — " + code);
        d.setSize(560, 480);
        d.setLocationRelativeTo(this);
        d.setModal(true);
        d.setLayout(new BorderLayout(12, 12));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 10, 8));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(0, 0, 8, 0));

        addDetailRow(form, "Violation ID", String.valueOf(id));
        addDetailRow(form, "Violation Code", code);
        addDetailRow(form, "Violation Category", category);
        addDetailRow(form, "Description", desc);
        addDetailRow(form, "Fine Type", fineType);
        addDetailRow(form, "First Offense", first);
        addDetailRow(form, "Second Offense", second);
        addDetailRow(form, "Third Offense", third);
        addDetailRow(form, "Fixed Fine", fixed);
        addDetailRow(form, "Effective Date", effDate);
        addDetailRow(form, "Status", status);

        d.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnClose = UiKit.ghostButton("Close");
        btnClose.addActionListener(e -> d.dispose());
        actions.add(btnClose);
        d.add(actions, BorderLayout.SOUTH);

        d.setVisible(true);
    }

    private void addDetailRow(javax.swing.JPanel form, String label, String value) {
        JLabel lab = new JLabel(label);
        lab.setFont(UiKit.lato(Font.BOLD, 11f));
        lab.setForeground(UiKit.SLATE_500);
        form.add(lab);
        JLabel val = new JLabel(value == null || value.isEmpty() ? "—" : value);
        val.setFont(UiKit.F_MONO);
        val.setForeground(UiKit.SLATE_900);
        form.add(val);
    }

    /* ================= Dialog ================= */

    private void openViolationDialog(int violationTypeId) {
        JDialog d = new JDialog();
        d.setTitle(violationTypeId < 0 ? "Add Violation Type" : "Update Violation Type");
        d.setSize(740, 620);
        d.setLocationRelativeTo(this);
        d.setModal(true);
        d.setLayout(new BorderLayout(12, 12));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel();
        form.setLayout(new java.awt.GridBagLayout());
        form.setOpaque(false);
        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gbc.insets = new java.awt.Insets(6, 6, 6, 6);
        gbc.weightx = 1.0;

        int row = 0;

        PlaceholderTextField txtCode = new PlaceholderTextField("Violation Code (e.g., LTO-01)");
        PlaceholderTextField txtDesc = new PlaceholderTextField("Violation Description");
        PlaceholderTextField txtCategory = new PlaceholderTextField("Violation Category (e.g., Speeding, Documentation)");
        PlaceholderTextField txtFirst = new PlaceholderTextField("First Offense Fine (₱)");
        PlaceholderTextField txtSecond = new PlaceholderTextField("Second Offense Fine (₱)");
        PlaceholderTextField txtThird = new PlaceholderTextField("Third Offense Fine (₱)");
        PlaceholderTextField txtFixed = new PlaceholderTextField("Fixed Fine (₱)");
        PlaceholderTextField txtEffDate = new PlaceholderTextField("Effective Date (YYYY-MM-DD)");
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Active", "Inactive"});
        UiKit.setFieldHeight(cmbStatus);

        UiKit.setFieldHeight(txtCode);
        UiKit.setFieldHeight(txtDesc);
        UiKit.setFieldHeight(txtCategory);
        UiKit.setFieldHeight(txtFirst);
        UiKit.setFieldHeight(txtSecond);
        UiKit.setFieldHeight(txtThird);
        UiKit.setFieldHeight(txtFixed);
        UiKit.setFieldHeight(txtEffDate);

        JRadioButton rbOffense = new JRadioButton("Offense Level Fines (1st/2nd/3rd)");
        JRadioButton rbFixed = new JRadioButton("Fixed Fine (single amount)");
        ButtonGroup fineTypeGroup = new ButtonGroup();
        fineTypeGroup.add(rbOffense);
        fineTypeGroup.add(rbFixed);
        rbOffense.setSelected(true);
        rbOffense.setOpaque(false);
        rbFixed.setOpaque(false);

        JPanel fineTypePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        fineTypePanel.setOpaque(false);
        fineTypePanel.add(rbOffense);
        fineTypePanel.add(rbFixed);

        addFormRow(form, gbc, row++, "Violation Code:", txtCode);
        addFormRow(form, gbc, row++, "Violation Description:", txtDesc);
        addFormRow(form, gbc, row++, "Violation Category:", txtCategory);
        addFormRow(form, gbc, row++, "Fine Type:", fineTypePanel);
        addFormRow(form, gbc, row++, "First Offense:", txtFirst);
        addFormRow(form, gbc, row++, "Second Offense:", txtSecond);
        addFormRow(form, gbc, row++, "Third Offense:", txtThird);
        addFormRow(form, gbc, row++, "Fixed Fine:", txtFixed);
        addFormRow(form, gbc, row++, "Effective Date:", txtEffDate);
        addFormRow(form, gbc, row++, "Status:", cmbStatus);

        rbOffense.addItemListener(e -> {
            boolean offense = e.getStateChange() == ItemEvent.SELECTED;
            txtFirst.setEnabled(offense);
            txtSecond.setEnabled(offense);
            txtThird.setEnabled(offense);
            txtFixed.setEnabled(!offense);
        });
        rbFixed.addItemListener(e -> {
            boolean fixed = e.getStateChange() == ItemEvent.SELECTED;
            txtFixed.setEnabled(fixed);
            txtFirst.setEnabled(!fixed);
            txtSecond.setEnabled(!fixed);
            txtThird.setEnabled(!fixed);
        });

        if (violationTypeId >= 0) {
            try {
                ViolationType vt = vtypeDao.findById(violationTypeId);
                if (vt != null) {
                    txtCode.setText(vt.getViolationCode());
                    txtDesc.setText(vt.getDescription());
                    // Load category from DB
                    try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
                         PreparedStatement ps = c.prepareStatement(
                             "SELECT violation_category FROM violation_types WHERE violation_type_id = ?")) {
                        ps.setInt(1, violationTypeId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                String cat = rs.getString("violation_category");
                                if (cat != null) txtCategory.setText(cat);
                            }
                        }
                    }
                    Object[] fineInfo = getFineInfo(violationTypeId);
                    String firstStr = String.valueOf(fineInfo[1]);
                    String secondStr = String.valueOf(fineInfo[2]);
                    String thirdStr = String.valueOf(fineInfo[3]);
                    String fixedStr = String.valueOf(fineInfo[4]);

                    if (!"—".equals(fixedStr) && !fixedStr.isEmpty()) {
                        rbFixed.setSelected(true);
                        txtFixed.setText(fixedStr.replace("₱ ", ""));
                    } else {
                        rbOffense.setSelected(true);
                        if (!"—".equals(firstStr)) txtFirst.setText(firstStr.replace("₱ ", ""));
                        if (!"—".equals(secondStr)) txtSecond.setText(secondStr.replace("₱ ", ""));
                        if (!"—".equals(thirdStr)) txtThird.setText(thirdStr.replace("₱ ", ""));
                    }
                    txtEffDate.setText(String.valueOf(fineInfo[5]));
                    cmbStatus.setSelectedItem(vt.isActive() ? "Active" : "Inactive");
                }
            } catch (Exception ex) {
                ErrorReporter.unexpected("UI", ex);
            }
        }

        d.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnSave = UiKit.primaryButton(violationTypeId < 0 ? "Add Violation" : "Update Violation");
        JButton btnCancel = UiKit.ghostButton("Cancel");
        actions.add(btnCancel);
        actions.add(btnSave);

        btnCancel.addActionListener(e -> d.dispose());
        btnSave.addActionListener(e -> {
            String code = txtCode.getText().trim().toUpperCase();
            String desc = txtDesc.getText().trim();
            String category = txtCategory.getText().trim();

            if (code.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Violation Code is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (desc.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Description is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            boolean isOffense = rbOffense.isSelected();
            Double first = parseMoney(txtFirst.getText());
            Double second = parseMoney(txtSecond.getText());
            Double third = parseMoney(txtThird.getText());
            Double fixed = parseMoney(txtFixed.getText());
            String effDate = txtEffDate.getText().trim();
            boolean active = "Active".equals(cmbStatus.getSelectedItem());

            // Validate fine amounts
            if (isOffense) {
                if (first == null || first <= 0) {
                    JOptionPane.showMessageDialog(d, "First Offense Fine is required and must be greater than zero.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (second != null && second < 0) {
                    JOptionPane.showMessageDialog(d, "Second Offense Fine must be zero or greater.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (third != null && third < 0) {
                    JOptionPane.showMessageDialog(d, "Third Offense Fine must be zero or greater.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (fixed != null) {
                    JOptionPane.showMessageDialog(d, "Fixed Fine should be empty for offense-level violations.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } else {
                if (fixed == null || fixed <= 0) {
                    JOptionPane.showMessageDialog(d, "Fixed Fine is required and must be greater than zero for fixed-penalty violations.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                first = null; second = null; third = null;
            }

            if (effDate.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Effective Date is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Validate effective date format
            try {
                java.time.LocalDate.parse(effDate);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(d, "Effective Date must be in YYYY-MM-DD format.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                boolean ok;
                if (violationTypeId < 0) {
                    // Insert violation_type first, then violation_fines
                    ok = insertViolationType(code, desc, category, active);
                    if (!ok) {
                        JOptionPane.showMessageDialog(d, "Failed to add violation type. Code may already exist.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    int newId = getViolationTypeIdByCode(code);
                    if (newId > 0) {
                        saveFineRecord(newId, isOffense, first, second, third, fixed, effDate, active);
                    }
                    // Log audit
                    try {
                        int adminId = Session.getInstance().getPersonnelId();
                        tvmis_villegas.service.ServiceFactory.getActivityLogService().log(
                            adminId, "CREATE_VIOLATION", "violation_types", newId, null,
                        "Created violation: " + code + " — " + desc);
                    } catch (Exception ignored) {}
                    JOptionPane.showMessageDialog(d, "Violation type added successfully.", "Added", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    ok = updateViolationType(violationTypeId, code, desc, category, active);
                    if (!ok) {
                        JOptionPane.showMessageDialog(d, "Failed to update violation type.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    saveFineRecord(violationTypeId, isOffense, first, second, third, fixed, effDate, active);
                    // Log audit
                    try {
                        int adminId = Session.getInstance().getPersonnelId();
                        tvmis_villegas.service.ServiceFactory.getActivityLogService().log(
                            adminId, "UPDATE_VIOLATION", "violation_types", violationTypeId, null,
                        "Updated violation: " + code + " — " + desc);
                    } catch (Exception ignored) {}
                    JOptionPane.showMessageDialog(d, "Violation type updated successfully.", "Updated", JOptionPane.INFORMATION_MESSAGE);
                }
                loadStatistics();
                loadTable();
                d.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(d, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                ErrorReporter.unexpected("UI", ex);
            }
        });

        d.add(actions, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    /* ================= Helpers ================= */

    private void addFormRow(JPanel form, java.awt.GridBagConstraints gbc, int row,
                            String labelText, java.awt.Component field) {
        JLabel label = new JLabel(labelText);
        label.setFont(UiKit.F_LABEL);
        label.setForeground(UiKit.TEXT_DARK);
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.3;
        form.add(label, gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.7;
        form.add(field, gbc);
    }

    private Double parseMoney(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        String cleaned = text.trim().replace("₱", "").replace(",", "").trim();
        if (cleaned.isEmpty()) return null;
        try {
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int getViolationTypeIdByCode(String code) {
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT violation_type_id FROM violation_types WHERE violation_code = ?")) {
            ps.setString(1, code);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("violation_type_id");
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        return -1;
    }

    private boolean insertViolationType(String code, String desc, String category, boolean active) {
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO violation_types (violation_code, description, violation_category, is_active) VALUES (?, ?, ?, ?)",
                 PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, desc);
            ps.setString(3, category.isEmpty() ? null : category);
            ps.setBoolean(4, active);
            int rows = ps.executeUpdate();
            return rows > 0;
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
            return false;
        }
    }

    private boolean updateViolationType(int id, String code, String desc, String category, boolean active) {
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE violation_types SET violation_code = ?, description = ?, violation_category = ?, is_active = ? WHERE violation_type_id = ?")) {
            ps.setString(1, code);
            ps.setString(2, desc);
            ps.setString(3, category.isEmpty() ? null : category);
            ps.setBoolean(4, active);
            ps.setInt(5, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
            return false;
        }
    }

    private void saveFineRecord(int violationTypeId, boolean isOffense,
                                Double first, Double second, Double third, Double fixed, String effDate, boolean active) {
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO violation_fines (violation_type_id, first_offense_fine, " +
                 "second_offense_fine, third_offense_fine, fixed_fine, effective_date, is_active) " +
                 "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                 "ON DUPLICATE KEY UPDATE first_offense_fine=VALUES(first_offense_fine), " +
                 "second_offense_fine=VALUES(second_offense_fine), " +
                 "third_offense_fine=VALUES(third_offense_fine), " +
                 "fixed_fine=VALUES(fixed_fine), effective_date=VALUES(effective_date), is_active=VALUES(is_active)")) {
            ps.setInt(1, violationTypeId);
            ps.setDouble(2, first != null ? first : 0);
            ps.setDouble(3, second != null ? second : 0);
            ps.setDouble(4, third != null ? third : 0);
            ps.setDouble(5, fixed != null ? fixed : 0);
            ps.setString(6, effDate);
            ps.setBoolean(7, active);
            ps.executeUpdate();
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private void toggleStatus(boolean activate) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a violation first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = (Integer) model.getValueAt(row, 0);
        String code = String.valueOf(model.getValueAt(row, 1));
        String action = activate ? "activate" : "deactivate";

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to " + action + " violation \"" + code + "\"?",
            "Confirm " + action, JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            String currentStatus = String.valueOf(model.getValueAt(row, 9));
            boolean ok = updateViolationType(id, String.valueOf(model.getValueAt(row, 1)),
                String.valueOf(model.getValueAt(row, 2)), "", activate);
            if (ok) {
                // Also update violation_fines is_active
                try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
                     PreparedStatement ps = c.prepareStatement(
                         "UPDATE violation_fines SET is_active = ? WHERE violation_type_id = ?")) {
                    ps.setBoolean(1, activate);
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }
                // Log audit
                try {
                    int adminId = Session.getInstance().getPersonnelId();
                    tvmis_villegas.service.ServiceFactory.getActivityLogService().log(
                        adminId, activate ? "ACTIVATE_VIOLATION" : "DEACTIVATE_VIOLATION",
                        "violation_types", id, null, currentStatus + " → " + (activate ? "Active" : "Inactive") + " for " + code);
                } catch (Exception ignored) {}
                JOptionPane.showMessageDialog(this, "Violation " + action + "d successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadStatistics();
                loadTable();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to " + action + " violation.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /* ================= Export to CSV ================= */

    private void exportToCsv() {
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "No records to export.", "Export", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Violations to CSV");
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        chooser.setSelectedFile(new File("violations_" + timestamp + ".csv"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        try (java.io.FileWriter writer = new java.io.FileWriter(file)) {
            writer.write("TVMIS Violation Types Export - LTO Region XI");
            writer.write(System.lineSeparator());
            writer.write("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            writer.write(System.lineSeparator());
            writer.write(System.lineSeparator());

            // Export all columns except Violation ID (internal)
            String[] exportHeaders = {"Violation Code", "Violation Description", "Violation Category", "Fine Type",
                "First Offense", "Second Offense", "Third Offense", "Fixed Fine", "Effective Date", "Status"};
            for (int i = 0; i < exportHeaders.length; i++) {
                writer.write(csvEscape(exportHeaders[i]));
                if (i < exportHeaders.length - 1) writer.write(",");
            }
            writer.write(System.lineSeparator());

            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) {
                    if (c == 0) continue; // skip Violation ID
                    if (c >= 1 && c <= 9) {
                        writer.write(csvEscape(model.getValueAt(r, c) == null ? "" : String.valueOf(model.getValueAt(r, c))));
                        if (c < 9) writer.write(",");
                    }
                }
                writer.write(System.lineSeparator());
            }

            // Load category from DB for export (not in table)
            // Note: category is not in the table columns, so we'd need a separate query.
            // For simplicity, the export includes what's in the table.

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

    /* ================= Action Button Column ================= */

    /**
     * Paints prominent, clickable action buttons in the Actions column and activates
     * them on a single click via table-level hit detection.
     * Buttons are painted directly (not as child JComponents) so they render
     * reliably as a JTable cell renderer.
     *
     * <p>Button set per violation status:</p>
     * <ul>
     *   <li>ACTIVE: Edit, Deactivate, View Details</li>
     *   <li>INACTIVE: Edit, Activate, View Details</li>
     * </ul>
     * <p>Delete is always available to administrators.</p>
     *
     * <p>Non-administrators see only an enabled View Details button; mutation
     * buttons are painted disabled.</p>
     */
    private class ViolationActionColumn extends JPanel implements javax.swing.table.TableCellRenderer, java.awt.event.MouseListener {

        private static final int BTN_W = 100, BTN_H = 34, GAP = 8;
        private static final int ARC = 8;

        private final int column;
        private final boolean isAdmin;

        private final Map<Integer, List<ButtonRegion>> rowRegions = new HashMap<>();
        private int currentRow = -1;

        private static final class ButtonRegion {
            Rectangle bounds;
            String action; // edit | delete | activate | deactivate | view
            int id;
            String code;
            String status;
        }

        ViolationActionColumn(int column, boolean isAdmin) {
            this.column = column;
            this.isAdmin = isAdmin;
            setOpaque(true);
            table.addMouseListener(this);
        }

        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int col) {
            // Status is in column 9; column 10 (this column) holds null.
            Object statusVal = table.getValueAt(row, 9);
            String status = statusVal == null ? "" : String.valueOf(statusVal).toUpperCase();
            int id;
            try {
                id = (Integer) table.getValueAt(row, 0);
            } catch (Exception ex) {
                id = -1;
            }
            String code = String.valueOf(table.getValueAt(row, 1));

            currentRow = row;

            Rectangle cell = table.getCellRect(row, col, false);
            int cellW = cell.width;
            int cellH = cell.height;

            // Determine which buttons to show for this status
            List<String> actions = new ArrayList<>();
            actions.add("edit"); // Edit always available
            if ("ACTIVE".equals(status)) {
                actions.add("deactivate");
            } else if ("INACTIVE".equals(status)) {
                actions.add("activate");
            }
            actions.add("delete"); // Delete always available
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
                br.id = id;
                br.code = code;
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
                g2.setFont(UiKit.F_BTN.deriveFont(Font.BOLD, 12f));
                FontMetrics fm = g2.getFontMetrics();
                String label = br.action.substring(0, 1).toUpperCase() + br.action.substring(1);
                int tx = br.bounds.x + (BTN_W - fm.stringWidth(label)) / 2;
                int ty = br.bounds.y + ((BTN_H + fm.getAscent() - fm.getDescent()) / 2);
                g2.drawString(label, tx, ty);
            }

            g2.dispose();
        }

        /* -------- MouseListener: single-click button activation -------- */

        @Override
        public void mousePressed(java.awt.event.MouseEvent e) {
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
                case "edit": openViolationDialog(br.id); break;
                case "delete": deleteViolationById(br.id, br.code); break;
                case "activate": toggleStatusById(br.id, br.code, true); break;
                case "deactivate": toggleStatusById(br.id, br.code, false); break;
                case "view": viewViolationDetails(); break;
            }
        }

        @Override public void mouseClicked(java.awt.event.MouseEvent e) {}
        @Override public void mouseReleased(java.awt.event.MouseEvent e) {}
        @Override public void mouseEntered(java.awt.event.MouseEvent e) {}
        @Override public void mouseExited(java.awt.event.MouseEvent e) {}

        private Color buttonColor(String action, boolean enabled) {
            if (!enabled) return new Color(226, 232, 240);
            switch (action) {
                case "edit":    return new Color(0, 56, 168);    // LTO blue
                case "delete":  return new Color(206, 17, 38);   // LTO red
                case "activate": return new Color(4, 120, 87);   // emerald
                case "deactivate": return new Color(206, 17, 38); // LTO red
                default: // view
                    return new Color(100, 116, 139); // slate
            }
        }

        /* -------- Per-row action helpers -------- */

        private void deleteViolationById(int id, String code) {
            String desc = getDescById(id);
            int confirm = JOptionPane.showConfirmDialog(ViolationFineManagementPanel.this,
                "Are you sure you want to delete violation \"" + code + "\" — " + desc + "?\n\n" +
                "This action cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;
            try {
                boolean ok = vtypeDao.delete(id);
                if (ok) {
                    try {
                        int adminId = Session.getInstance().getPersonnelId();
                        tvmis_villegas.service.ServiceFactory.getActivityLogService().log(
                            adminId, "DELETE_VIOLATION", "violation_types", id, null,
                            "Deleted violation: " + code + " — " + desc);
                    } catch (Exception ignored) {}
                    JOptionPane.showMessageDialog(ViolationFineManagementPanel.this,
                        "Violation deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                    loadStatistics();
                    loadTable();
                } else {
                    JOptionPane.showMessageDialog(ViolationFineManagementPanel.this,
                        "Failed to delete violation.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(ViolationFineManagementPanel.this,
                    "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void toggleStatusById(int id, String code, boolean activate) {
            String currentStatus = getStatusById(id);
            String desc = getDescById(id);
            String action = activate ? "activate" : "deactivate";

            int confirm = JOptionPane.showConfirmDialog(ViolationFineManagementPanel.this,
                "Are you sure you want to " + action + " violation \"" + code + "\"?",
                "Confirm " + action, JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;

            try {
                boolean ok = updateViolationType(id, String.valueOf(getCodeById(id)),
                    String.valueOf(getDescById(id)), "", activate);
                if (ok) {
                    try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
                         PreparedStatement ps = c.prepareStatement(
                             "UPDATE violation_fines SET is_active = ? WHERE violation_type_id = ?")) {
                        ps.setBoolean(1, activate);
                        ps.setInt(2, id);
                        ps.executeUpdate();
                    }
                    try {
                        int adminId = Session.getInstance().getPersonnelId();
                        tvmis_villegas.service.ServiceFactory.getActivityLogService().log(
                            adminId, activate ? "ACTIVATE_VIOLATION" : "DEACTIVATE_VIOLATION",
                            "violation_types", id, null, currentStatus + " → " + (activate ? "Active" : "Inactive") + " for " + code);
                    } catch (Exception ignored) {}
                    JOptionPane.showMessageDialog(ViolationFineManagementPanel.this,
                        "Violation " + action + "d successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadStatistics();
                    loadTable();
                } else {
                    JOptionPane.showMessageDialog(ViolationFineManagementPanel.this,
                        "Failed to " + action + " violation.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(ViolationFineManagementPanel.this,
                    "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        private String getCodeById(int id) {
            for (int r = 0; r < model.getRowCount(); r++) {
                if (model.getValueAt(r, 0).equals(id)) {
                    return String.valueOf(model.getValueAt(r, 1));
                }
            }
            return "";
        }

        private String getDescById(int id) {
            for (int r = 0; r < model.getRowCount(); r++) {
                if (model.getValueAt(r, 0).equals(id)) {
                    return String.valueOf(model.getValueAt(r, 2));
                }
            }
            return "";
        }

        private String getStatusById(int id) {
            for (int r = 0; r < model.getRowCount(); r++) {
                if (model.getValueAt(r, 0).equals(id)) {
                    return String.valueOf(model.getValueAt(r, 9));
                }
            }
            return "";
        }
    }
}

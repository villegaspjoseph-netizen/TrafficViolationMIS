package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.ActivityLog;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ActivityLogService;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.ErrorReporter;

/**
 * System Security & Activity Audit Trail — Administrator-only panel for
 * monitoring personnel activities and maintaining system accountability.
 *
 * <p>Features:</p>
 * <ul>
 *   <li>Stat cards: Total Activities, Today's Activities, Successful Logins, Administrative Actions</li>
 *   <li>Toolbar: Search Activity, Filter by Personnel, Filter by Activity Type, Filter by Date, page size, Previous/Next, Refresh, Export Audit Logs</li>
 *   <li>Table: Audit ID, Personnel ID, Personnel Name, Activity, Description, Date, Time, LTO Office</li>
 *   <li>Server-side pagination (LIMIT ?, ?) and server-side filtering (SQL WHERE)</li>
 *   <li>Empty state when zero records match</li>
 *   <li>Error banner on DB failure</li>
 *   <li>View Details dialog (read-only)</li>
 *   <li>Export to CSV</li>
 *   <li>Read-only — no edit or delete operations (audit logs are historical)</li>
 * </ul>
 *
 * <p>Agents cannot access this panel (enforced in MainApp.isAllowed()).</p>
 */
public class AuditLogsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ActivityLogService logDao = ServiceFactory.getActivityLogService();

    private JTable table;
    private DefaultTableModel model;

    private JTextField txtSearch;
    private JComboBox<String> cmbPersonnel;
    private JComboBox<String> cmbActivityType;
    private JTextField txtStartDate;
    private JTextField txtEndDate;
    private JComboBox<String> cmbPageSize;
    private JButton btnPrev;
    private JButton btnNext;
    private JLabel lblPageInfo;
    private JButton btnRefresh;
    private JButton btnExport;
    private JButton btnViewDetails;

    // Stat card value labels
    private JLabel statTotalVal;
    private JLabel statTodayVal;
    private JLabel statLoginsVal;
    private JLabel statAdminVal;

    // Error banner
    private JLabel lblErrorBanner;

    // Pagination state
    private int page = 0;
    private int pageSize = 50;
    private int totalRecords = 0;
    private int totalPages = 1;

    // Current filter values
    private String currentKeyword = "";
    private String currentPersonnel = null;
    private String currentActivity = null;
    private String currentStartDate = null;
    private String currentEndDate = null;

    private JScrollPane tableScroll;

    private final String[] COLUMNS = {
        "Audit ID", "Personnel ID", "Personnel Name", "Activity", "Description", "Date", "Time", "LTO Office"
    };

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm:ss a");

    public AuditLogsPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ================= HEADER =================
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        header.add(UiKit.sectionHeader("System Security & Activity Audit Trail",
            "Monitor personnel activities and maintain system accountability."), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        // ================= STAT CARDS =================
        JPanel stats = new JPanel(new java.awt.GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.setBorder(new EmptyBorder(0, 0, 10, 0));

        Object[] c1 = UiKit.statCardWithValue("Total Activities", "0", UiKit.NAVY);
        statTotalVal = (JLabel) c1[1];
        Object[] c2 = UiKit.statCardWithValue("Today's Activities", "0", UiKit.EMERALD_700);
        statTodayVal = (JLabel) c2[1];
        Object[] c3 = UiKit.statCardWithValue("Successful Logins", "0", UiKit.LTO_BLUE);
        statLoginsVal = (JLabel) c3[1];
        Object[] c4 = UiKit.statCardWithValue("Administrative Actions", "0", UiKit.AMBER_800);
        statAdminVal = (JLabel) c4[1];

        stats.add((JPanel) c1[0]);
        stats.add((JPanel) c2[0]);
        stats.add((JPanel) c3[0]);
        stats.add((JPanel) c4[0]);
        add(stats, BorderLayout.NORTH);

        // ================= ERROR BANNER =================
        lblErrorBanner = new JLabel();
        lblErrorBanner.setFont(UiKit.F_FIELD.deriveFont(Font.PLAIN, 12f));
        lblErrorBanner.setBorder(new EmptyBorder(6, 12, 6, 12));
        lblErrorBanner.setOpaque(true);
        lblErrorBanner.setVisible(false);
        add(lblErrorBanner, BorderLayout.NORTH);

        // ================= TOOLBAR =================
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        txtSearch = new PlaceholderTextField("Search by personnel, activity, or description...");
        txtSearch.setPreferredSize(new Dimension(260, 36));
        UiKit.setFieldHeight(txtSearch);

        cmbPersonnel = new JComboBox<>(new String[]{"All Personnel"});
        cmbPersonnel.setPreferredSize(new Dimension(160, 36));
        UiKit.setFieldHeight(cmbPersonnel);

        cmbActivityType = new JComboBox<>(new String[]{"All Activity Types", "LOGIN", "LOGOUT", "CREATE", "UPDATE", "DELETE", "APPROVAL"});
        cmbActivityType.setPreferredSize(new Dimension(140, 36));
        UiKit.setFieldHeight(cmbActivityType);

        txtStartDate = new PlaceholderTextField("Start Date (YYYY-MM-DD)");
        txtStartDate.setPreferredSize(new Dimension(130, 36));
        UiKit.setFieldHeight(txtStartDate);

        txtEndDate = new PlaceholderTextField("End Date (YYYY-MM-DD)");
        txtEndDate.setPreferredSize(new Dimension(130, 36));
        UiKit.setFieldHeight(txtEndDate);

        cmbPageSize = new JComboBox<>(new String[]{"50", "100", "200"});
        cmbPageSize.setPreferredSize(new Dimension(80, 36));
        UiKit.setFieldHeight(cmbPageSize);

        btnPrev = UiKit.ghostButton("Previous");
        btnNext = UiKit.ghostButton("Next");
        lblPageInfo = new JLabel("Page 1 of 1");
        lblPageInfo.setFont(UiKit.F_TABLE);
        lblPageInfo.setForeground(UiKit.SLATE_700);

        btnRefresh = UiKit.ghostButton("Refresh");
        btnExport = UiKit.primaryButton("Export Audit Logs");
        btnViewDetails = UiKit.primaryButton("View Details");

        toolbar.add(txtSearch);
        toolbar.add(cmbPersonnel);
        toolbar.add(cmbActivityType);
        toolbar.add(txtStartDate);
        toolbar.add(txtEndDate);
        toolbar.add(cmbPageSize);
        toolbar.add(btnPrev);
        toolbar.add(lblPageInfo);
        toolbar.add(btnNext);
        toolbar.add(btnRefresh);
        toolbar.add(btnExport);
        toolbar.add(btnViewDetails);

        loadPersonnelFilter();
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
        tableScroll = new JScrollPane(table);
        UiKit.styleScroll(tableScroll);
        add(tableScroll, BorderLayout.CENTER);

        // ================= BUTTON ACTIONS =================
        btnRefresh.addActionListener(e -> { page = 0; loadStatistics(); loadTable(); });
        btnExport.addActionListener(e -> exportToCsv());
        btnViewDetails.addActionListener(e -> viewDetails());
        btnPrev.addActionListener(e -> { if (page > 0) { page--; loadTable(); } });
        btnNext.addActionListener(e -> { if (page < totalPages - 1) { page++; loadTable(); } });
        cmbPageSize.addActionListener(e -> { pageSize = Integer.parseInt((String) cmbPageSize.getSelectedItem()); page = 0; loadTable(); });

        txtSearch.addActionListener(e -> { page = 0; loadTable(); });
        cmbPersonnel.addActionListener(e -> { page = 0; loadTable(); });
        cmbActivityType.addActionListener(e -> { page = 0; loadTable(); });
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { page = 0; loadTable(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { page = 0; loadTable(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { page = 0; loadTable(); }
        });

        loadStatistics();
        loadTable();
    }

    /* ================= Statistics ================= */

    private void loadStatistics() {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection()) {
            statTotalVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM activity_logs")));
            statTodayVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM activity_logs WHERE DATE(created_at) = CURDATE()")));
            statLoginsVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM activity_logs WHERE action = 'LOGIN'")));
            statAdminVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM activity_logs WHERE action IN ('APPROVE','REJECT','SUSPEND','REACTIVATE','DELETE','ARCHIVE','RESTORE','CREATE_VIOLATION','UPDATE_VIOLATION','DELETE_VIOLATION','ACTIVATE_VIOLATION','DEACTIVATE_VIOLATION','ADD_PERSONNEL','EDIT_PERSONNEL','DELETE_PERSONNEL')")));
        } catch (SQLException ex) {
            statTotalVal.setText("—");
            statTodayVal.setText("—");
            statLoginsVal.setText("—");
            statAdminVal.setText("—");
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

    /* ================= Personnel Filter ================= */

    private void loadPersonnelFilter() {
        cmbPersonnel.removeAllItems();
        cmbPersonnel.addItem("All Personnel");
        try {
            List<ActivityLog> list = logDao.listRecent(2000);
            java.util.Set<String> names = new java.util.LinkedHashSet<>();
            for (ActivityLog log : list) {
                String name = log.getPersonnelName();
                if (name != null && !name.equals("—") && !names.contains(name)) {
                    names.add(name);
                    cmbPersonnel.addItem(name);
                }
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
    }

    /* ================= Table Loading (server-side pagination + filtering) ================= */

    public void refresh() {
        page = 0;
        loadTable();
    }

    private void loadTable() {
        // Capture current filter values
        currentKeyword = getSearchText();
        Object personnelSel = cmbPersonnel.getSelectedItem();
        currentPersonnel = ("All Personnel".equals(personnelSel) || personnelSel == null) ? null : String.valueOf(personnelSel);
        Object activitySel = cmbActivityType.getSelectedItem();
        currentActivity = ("All Activity Types".equals(activitySel) || activitySel == null) ? null : String.valueOf(activitySel);
        currentStartDate = txtStartDate.getText().trim();
        String placeholder = ((PlaceholderTextField) txtStartDate).getPlaceholder();
        if (currentStartDate.equals(placeholder)) currentStartDate = null;
        currentEndDate = txtEndDate.getText().trim();
        String endPlaceholder = ((PlaceholderTextField) txtEndDate).getPlaceholder();
        if (currentEndDate.equals(endPlaceholder)) currentEndDate = null;

        setErrorBanner(null, false);

        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection()) {
            // Count total matching records
            StringBuilder countSql = new StringBuilder(
                "SELECT COUNT(*) FROM activity_logs al LEFT JOIN personnel p ON al.personnel_id = p.personnel_id WHERE 1=1");
            List<Object> countParams = new ArrayList<>();
            appendFilters(countSql, countParams);
            try (PreparedStatement ps = conn.prepareStatement(countSql.toString())) {
                setParams(ps, countParams);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) totalRecords = rs.getInt(1);
                }
            }
            totalPages = Math.max(1, (int) Math.ceil((double) totalRecords / pageSize));
            if (page >= totalPages) page = totalPages - 1;
            if (page < 0) page = 0;

            // Fetch page of records
            StringBuilder dataSql = new StringBuilder(
                "SELECT al.log_id, al.personnel_id, p.full_name, al.action, al.new_values, al.old_values, " +
                "al.created_at, p.office_branch " +
                "FROM activity_logs al LEFT JOIN personnel p ON al.personnel_id = p.personnel_id WHERE 1=1");
            List<Object> dataParams = new ArrayList<>();
            appendFilters(dataSql, dataParams);
            dataSql.append(" ORDER BY al.created_at DESC LIMIT ?, ?");
            dataParams.add(page * pageSize);
            dataParams.add(pageSize);

            model.setRowCount(0);
            try (PreparedStatement ps = conn.prepareStatement(dataSql.toString())) {
                setParams(ps, dataParams);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Integer personnelId = rs.getInt("personnel_id");
                        if (rs.wasNull()) personnelId = null;
                        String personnelName = rs.getString("full_name");
                        if (personnelName == null || personnelName.isEmpty()) personnelName = "—";
                        String action = rs.getString("action");
                        if (action == null || action.isEmpty()) action = "—";
                        String newVals = rs.getString("new_values");
                        String oldVals = rs.getString("old_values");
                        String desc = (newVals != null && !newVals.isEmpty()) ? newVals
                            : ((oldVals != null && !oldVals.isEmpty()) ? oldVals : "—");
                        String office = rs.getString("office_branch");
                        if (office == null || office.isEmpty()) office = "—";

                        java.sql.Timestamp ts = rs.getTimestamp("created_at");
                        LocalDateTime createdAt = ts != null ? ts.toLocalDateTime() : null;
                        String logDate = createdAt != null ? createdAt.toLocalDate().format(DATE_FMT) : "—";
                        String logTime = createdAt != null ? createdAt.format(TIME_FMT) : "—";

                        model.addRow(new Object[]{
                            rs.getInt("log_id"),
                            personnelId == null ? "—" : personnelId,
                            personnelName,
                            action,
                            desc,
                            logDate,
                            logTime,
                            office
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

    private void appendFilters(StringBuilder sql, List<Object> params) {
        // Keyword: search personnel name, activity, or description
        if (currentKeyword != null && !currentKeyword.isEmpty()) {
            sql.append(" AND (p.full_name LIKE ? OR al.action LIKE ? OR al.new_values LIKE ? OR al.old_values LIKE ?)");
            String like = "%" + currentKeyword + "%";
            params.add(like); params.add(like); params.add(like); params.add(like);
        }
        // Personnel filter
        if (currentPersonnel != null) {
            sql.append(" AND p.full_name = ?");
            params.add(currentPersonnel);
        }
        // Activity type filter
        if (currentActivity != null) {
            sql.append(" AND al.action = ?");
            params.add(currentActivity);
        }
        // Date range filter
        if (currentStartDate != null && !currentStartDate.isEmpty()) {
            sql.append(" AND DATE(al.created_at) >= ?");
            params.add(currentStartDate);
        }
        if (currentEndDate != null && !currentEndDate.isEmpty()) {
            sql.append(" AND DATE(al.created_at) <= ?");
            params.add(currentEndDate);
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
            "No audit records found",
            "No activity log records match your search and filters.");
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

    /* ================= Export to CSV ================= */

    private void exportToCsv() {
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "No records to export.", "Export", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Audit Logs to CSV");
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        chooser.setSelectedFile(new File("audit_logs_" + timestamp + ".csv"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        try (java.io.FileWriter writer = new java.io.FileWriter(file)) {
            writer.write("TVMIS Audit Log Export - LTO Region XI");
            writer.write(System.lineSeparator());
            writer.write("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            writer.write(System.lineSeparator());
            writer.write(System.lineSeparator());

            for (int i = 0; i < model.getColumnCount(); i++) {
                writer.write(csvEscape(model.getColumnName(i)));
                if (i < model.getColumnCount() - 1) {
                    writer.write(",");
                }
            }
            writer.write(System.lineSeparator());

            for (int i = 0; i < model.getRowCount(); i++) {
                for (int j = 0; j < model.getColumnCount(); j++) {
                    writer.write(csvEscape(String.valueOf(model.getValueAt(i, j))));
                    if (j < model.getColumnCount() - 1) {
                        writer.write(",");
                    }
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

    /* ================= View Details (Read-Only) ================= */

    private void viewDetails() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                "Select an audit record to view details.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String auditId = String.valueOf(model.getValueAt(row, 0));
        String personnelId = String.valueOf(model.getValueAt(row, 1));
        String personnel = String.valueOf(model.getValueAt(row, 2));
        String activity = String.valueOf(model.getValueAt(row, 3));
        String description = String.valueOf(model.getValueAt(row, 4));
        String date = String.valueOf(model.getValueAt(row, 5));
        String time = String.valueOf(model.getValueAt(row, 6));
        String office = String.valueOf(model.getValueAt(row, 7));

        JDialog d = new JDialog();
        d.setTitle("Audit Log Details — ID #" + auditId);
        d.setSize(560, 440);
        d.setLocationRelativeTo(this);
        d.setModal(true);
        d.setLayout(new BorderLayout(12, 12));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 10, 8));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(0, 0, 8, 0));

        addDetailRow(form, "Audit ID", auditId);
        addDetailRow(form, "Personnel ID", personnelId);
        addDetailRow(form, "Personnel", personnel);
        addDetailRow(form, "Activity Type", activity);
        addDetailRow(form, "Description", description);
        addDetailRow(form, "Date", date);
        addDetailRow(form, "Time", time);
        addDetailRow(form, "LTO Office", office);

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
        JLabel val = new JLabel(value);
        val.setFont(UiKit.F_MONO);
        val.setForeground(UiKit.SLATE_900);
        form.add(val);
    }
}

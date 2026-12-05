package tvmis_villegas.ui;

import java.awt.BorderLayout;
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
 *   <li>Toolbar: Search Activity, Filter by Personnel, Filter by Activity Type, Filter by Date, Refresh, Export Audit Logs</li>
 *   <li>Table: Audit ID, Personnel ID, Personnel Name, Activity, Description, Date, Time, LTO Office</li>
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
    private JButton btnRefresh;
    private JButton btnExport;
    private JButton btnViewDetails;

    // Stat card value labels
    private JLabel statTotalVal;
    private JLabel statTodayVal;
    private JLabel statLoginsVal;
    private JLabel statAdminVal;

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

        btnRefresh = UiKit.ghostButton("Refresh");
        btnExport = UiKit.primaryButton("Export Audit Logs");
        btnViewDetails = UiKit.primaryButton("View Details");

        toolbar.add(txtSearch);
        toolbar.add(cmbPersonnel);
        toolbar.add(cmbActivityType);
        toolbar.add(txtStartDate);
        toolbar.add(txtEndDate);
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
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        add(scroll, BorderLayout.CENTER);

        // ================= BUTTON ACTIONS =================
        btnRefresh.addActionListener(e -> { loadStatistics(); loadTable(); });
        btnExport.addActionListener(e -> exportToCsv());
        btnViewDetails.addActionListener(e -> viewDetails());
        txtSearch.addActionListener(e -> loadTable());
        cmbPersonnel.addActionListener(e -> loadTable());
        cmbActivityType.addActionListener(e -> loadTable());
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

    /* ================= Table Loading ================= */

    public void refresh() {
        loadTable();
    }

    private void loadTable() {
        model.setRowCount(0);
        try {
            List<ActivityLog> list = logDao.listRecent(2000);
            String raw = txtSearch.getText().trim().toLowerCase();
            String keyword = raw.equals(((PlaceholderTextField) txtSearch).getPlaceholder()) ? "" : raw;
            String personnel = (String) cmbPersonnel.getSelectedItem();
            String activity = (String) cmbActivityType.getSelectedItem();
            String startDate = txtStartDate.getText().trim();
            String endDate = txtEndDate.getText().trim();

            if ("All Personnel".equals(personnel)) personnel = null;
            if ("All Activity Types".equals(activity)) activity = null;

            for (ActivityLog log : list) {
                Integer personnelId = log.getPersonnelId();
                String personnelName = log.getPersonnelName() == null ? "—" : log.getPersonnelName();
                String action = log.getAction() == null ? "—" : log.getAction();
                String desc = log.getNewValues() == null || log.getNewValues().isEmpty()
                    ? (log.getOldValues() == null || log.getOldValues().isEmpty() ? "—" : log.getOldValues())
                    : log.getNewValues();
                String office = log.getOfficeBranch() == null ? "—" : log.getOfficeBranch();

                LocalDateTime createdAt = log.getCreatedAt() == null ? null
                    : log.getCreatedAt().toLocalDateTime();
                String logDate = createdAt != null ? createdAt.toLocalDate().format(DATE_FMT) : "—";
                String logTime = createdAt != null ? createdAt.format(TIME_FMT) : "—";

                // Keyword filter
                if (!keyword.isEmpty()
                    && (personnelId == null || String.valueOf(personnelId).indexOf(keyword) < 0)
                    && !personnelName.toLowerCase().contains(keyword)
                    && !action.toLowerCase().contains(keyword)
                    && !desc.toLowerCase().contains(keyword)) {
                    continue;
                }

                // Personnel filter
                if (personnel != null && !personnelName.equals(personnel)) continue;

                // Activity type filter
                if (activity != null && !action.equalsIgnoreCase(activity)) continue;

                // Date range filter
                if ((startDate != null && !startDate.isEmpty()) || (endDate != null && !endDate.isEmpty())) {
                    if (createdAt == null) continue;
                    LocalDate ld = createdAt.toLocalDate();
                    if (startDate != null && !startDate.isEmpty() && ld.compareTo(LocalDate.parse(startDate)) < 0) continue;
                    if (endDate != null && !endDate.isEmpty() && ld.compareTo(LocalDate.parse(endDate)) > 0) continue;
                }

                model.addRow(new Object[]{
                    log.getLogId(),
                    personnelId == null ? "—" : personnelId,
                    personnelName,
                    action,
                    desc,
                    logDate,
                    logTime,
                    office
                });
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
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

package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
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
import tvmis_villegas.util.AutoTableLoader;
import tvmis_villegas.util.ErrorReporter;

/**
 * System Security & Activity Audit Trail — Administrator-only panel for
 * monitoring personnel activities and maintaining system accountability.
 *
 * <p>Features:</p>
 * <ul>
 *   <li>Stat cards: Total Activities, Today's Activities, Successful Logins, Administrative Actions</li>
 *   <li>Toolbar: Search Activity, Personnel filter, Activity Type, Start Date, End Date, Refresh</li>
 *   <li>Table: All audit columns with activity indicators</li>
 *   <li>View Details dialog (read-only)</li>
 *   <li>Export to CSV</li>
 *   <li>Read-only — no edit or delete operations</li>
 * </ul>
 *
 * <p>Agents cannot access this panel (enforced in MainApp.isAllowed()).</p>
 */
public class AuditLogsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ActivityLogService logDao = ServiceFactory.getActivityLogService();

    private JTable table;
    private DefaultTableModel model;

    private AutoTableLoader tableLoader;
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
        "Audit ID", "Personnel", "Activity", "Description", "Date / Time", "LTO Office"
    };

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
        btnExport = UiKit.primaryButton("Export to CSV");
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

        // ================= AUTO TABLE LOADER =================
        tableLoader = new AutoTableLoader(this, this, table, scroll);
        tableLoader.emptyIcon(Icons.get(Icons.Kind.ARCHIVE, 48, UiKit.SLATE_500))
                .emptyTitle("No audit records found")
                .emptySubtitle("Activity logs will appear here as users perform actions.")
                .load(() -> {
                    loadTable();
                    return null;
                })
                .refresh();

        // ================= BUTTON ACTIONS =================
        btnRefresh.addActionListener(e -> { loadStatistics(); tableLoader.refresh(); });
        btnExport.addActionListener(e -> exportToCsv());
        btnViewDetails.addActionListener(e -> viewDetails());
        txtSearch.addActionListener(e -> tableLoader.refresh());
        cmbPersonnel.addActionListener(e -> tableLoader.refresh());
        cmbActivityType.addActionListener(e -> tableLoader.refresh());
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { tableLoader.refresh(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { tableLoader.refresh(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { tableLoader.refresh(); }
        });

        loadStatistics();
        // Table load is handled by tableLoader.refresh() above.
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
                "SELECT COUNT(*) FROM activity_logs WHERE action IN ('APPROVE','REJECT','SUSPEND','REACTIVATE','DELETE','ARCHIVE','RESTORE')")));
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
            List<ActivityLog> list = logDao.listRecent(1000);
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
                String personnelName = log.getPersonnelName() == null ? "—" : log.getPersonnelName();
                String action = log.getAction() == null ? "—" : log.getAction();
                String desc = log.getNewValues() == null || log.getNewValues().isEmpty()
                    ? (log.getOldValues() == null || log.getOldValues().isEmpty() ? "—" : log.getOldValues())
                    : log.getNewValues();
                String office = log.getOfficeBranch() == null ? "—" : log.getOfficeBranch();

                // Keyword filter
                if (!keyword.isEmpty()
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
                    String logDate = log.getCreatedAt() != null
                        ? log.getCreatedAt().toLocalDateTime().toLocalDate().toString()
                        : "";
                    if (startDate != null && !startDate.isEmpty() && logDate.compareTo(startDate) < 0) continue;
                    if (endDate != null && !endDate.isEmpty() && logDate.compareTo(endDate) > 0) continue;
                }

                model.addRow(new Object[]{
                    log.getLogId(),
                    personnelName,
                    action,
                    desc,
                    log.getCreatedAt() == null ? "—" : log.getCreatedAt().toString(),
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
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("Audit ID,Personnel,Activity,Description,Date/Time,LTO Office\n");
            for (int i = 0; i < model.getRowCount(); i++) {
                writer.write(String.format("%s,%s,%s,%s,%s,%s\n",
                    csvEscape(String.valueOf(model.getValueAt(i, 0))),
                    csvEscape(String.valueOf(model.getValueAt(i, 1))),
                    csvEscape(String.valueOf(model.getValueAt(i, 2))),
                    csvEscape(String.valueOf(model.getValueAt(i, 3))),
                    csvEscape(String.valueOf(model.getValueAt(i, 4))),
                    csvEscape(String.valueOf(model.getValueAt(i, 5)))));
            }
            JOptionPane.showMessageDialog(this,
                "Exported " + model.getRowCount() + " record(s) to " + file.getName(),
                "Export", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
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
        String personnel = String.valueOf(model.getValueAt(row, 1));
        String activity = String.valueOf(model.getValueAt(row, 2));
        String description = String.valueOf(model.getValueAt(row, 3));
        String dateTime = String.valueOf(model.getValueAt(row, 4));
        String office = String.valueOf(model.getValueAt(row, 5));

        JDialog d = new JDialog();
        d.setTitle("Audit Log Details — ID #" + auditId);
        d.setSize(560, 400);
        d.setLocationRelativeTo(this);
        d.setModal(true);
        d.setLayout(new BorderLayout(12, 12));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 10, 8));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(0, 0, 8, 0));

        addDetailRow(form, "Audit ID", auditId);
        addDetailRow(form, "Personnel", personnel);
        addDetailRow(form, "Activity Type", activity);
        addDetailRow(form, "Description", description);
        addDetailRow(form, "Date / Time", dateTime);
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

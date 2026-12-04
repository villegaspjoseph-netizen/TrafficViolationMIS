package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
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

import tvmis_villegas.util.ErrorReporter;
public class AuditLogsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ActivityLogService logDao = ServiceFactory.getActivityLogService();

    private JTable table;
    private DefaultTableModel model;
    private JTextField txtSearch;
    private JButton btnRefresh;
    private JButton btnExport;
    private JButton btnClear;

    private final String[] COLUMNS = {
        "Audit ID", "Personnel", "Activity", "Description", "Date / Time", "LTO Office"
    };

    public AuditLogsPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Header with role badge
        JPanel titleBar = new JPanel(new BorderLayout(0, 0));
        titleBar.setOpaque(false);
        titleBar.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel title = new JLabel("AUDIT LOGS");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.NAVY);
        titleBar.add(title, BorderLayout.WEST);
        JLabel adminBadge = UiKit.infoChip("ADMINISTRATOR ONLY", UiKit.NAVY);
        titleBar.add(adminBadge, BorderLayout.EAST);
        add(titleBar, BorderLayout.NORTH);

        // Info banner
        JPanel banner = UiKit.infoBanner(
            "All system activities are logged automatically. "
            + "View login history, record changes, T.O.P. issuance, settlement verification, and administrative actions.",
            UiKit.NAVY, UiKit.WHITE);
        add(banner, BorderLayout.NORTH);

        // Toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        txtSearch = new PlaceholderTextField("Search by personnel, activity, or description...");
        txtSearch.setPreferredSize(new Dimension(360, 36));
        UiKit.setFieldHeight(txtSearch);

        btnRefresh = UiKit.ghostButton("Refresh");
        btnExport = UiKit.primaryButton("Export to CSV");
        btnClear = UiKit.dangerButton("Clear Old Logs");

        toolbar.add(txtSearch);
        toolbar.add(btnRefresh);
        toolbar.add(btnExport);
        toolbar.add(btnClear);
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

        // Button actions
        btnRefresh.addActionListener(e -> loadTable());
        btnExport.addActionListener(e -> exportToCsv());
        btnClear.addActionListener(e -> clearOldLogs());
        txtSearch.addActionListener(e -> loadTable());
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { loadTable(); }
        });

        loadTable();
    }

    /* ================= Table Loading ================= */

    /** (Re)loads the audit log table for the currently active administrator. */
    public void refresh() {
        loadTable();
    }

    private void loadTable() {
        model.setRowCount(0);
        try {
            List<ActivityLog> list = logDao.listRecent(500);
            String keyword = txtSearch.getText().trim().toLowerCase();

            for (ActivityLog log : list) {
                String personnel = log.getPersonnelName() == null ? "—" : log.getPersonnelName();
                String activity = log.getAction() == null ? "—" : log.getAction();
                String desc = log.getNewValues() == null || log.getNewValues().isEmpty()
                    ? (log.getOldValues() == null || log.getOldValues().isEmpty() ? "—" : log.getOldValues())
                    : log.getNewValues();
                String office = log.getOfficeBranch() == null ? "—" : log.getOfficeBranch();

                if (!keyword.isEmpty()
                    && !personnel.toLowerCase().contains(keyword)
                    && !activity.toLowerCase().contains(keyword)
                    && !desc.toLowerCase().contains(keyword)) {
                    continue;
                }

                model.addRow(new Object[]{
                    log.getLogId(),
                    personnel,
                    activity,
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
            // Header
            writer.write("Audit ID,Personnel,Activity,Description,Date/Time,LTO Office\n");
            // Rows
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

    /* ================= Clear Old Logs ================= */

    private void clearOldLogs() {
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "No logs to clear.", "Clear Logs", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "This will permanently delete ALL audit log records.\n"
            + "This action cannot be undone.\n\nProceed?",
            "Confirm Clear Logs", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
            java.sql.PreparedStatement ps = conn.prepareStatement("DELETE FROM activity_logs");
            int deleted = ps.executeUpdate();
            ps.close();
            loadTable();
            JOptionPane.showMessageDialog(this,
                "Deleted " + deleted + " audit log record(s).", "Logs Cleared",
                JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
            JOptionPane.showMessageDialog(this,
                "Failed to clear logs: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
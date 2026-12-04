package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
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

/**
 * Audit Logs — Administrator-only panel for viewing system activity logs.
 *
 * <p>Tracks all important system activities including logins, violations,
 * T.O.P. generation, settlement verification, archiving, personnel changes,
 * and more. Each entry shows the personnel name, activity, description,
 * date/time, and assigned LTO office.</p>
 *
 * <p>Agents cannot access this panel (enforced in MainApp.isAllowed()).</p>
 */
import tvmis_villegas.util.ErrorReporter;
public class AuditLogsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ActivityLogService logDao = ServiceFactory.getActivityLogService();

    private JTable table;
    private DefaultTableModel model;
    private JTextField txtSearch;
    private JButton btnRefresh;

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
            "All system activities are logged automatically. " +
            "View login history, record changes, T.O.P. issuance, settlement verification, and administrative actions.",
            UiKit.NAVY, UiKit.WHITE);
        add(banner, BorderLayout.NORTH);

        // Toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        txtSearch = new PlaceholderTextField("Search by personnel, activity, or description...");
        txtSearch.setPreferredSize(new Dimension(360, 36));
        UiKit.setFieldHeight(txtSearch);

        JButton btnRefresh = UiKit.ghostButton("Refresh");
        toolbar.add(txtSearch);
        toolbar.add(btnRefresh);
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
}

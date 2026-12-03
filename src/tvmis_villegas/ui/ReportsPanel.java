package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.ActivityLog;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ActivityLogService;
import tvmis_villegas.service.PaymentService;
import tvmis_villegas.service.ViolationService;

public class ReportsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public ReportsPanel() {
        if (!Session.getInstance().isAdministrator()) {
            add(new JLabel("Administrator access required."));
            return;
        }

        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Reports & Analytics");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // Stat cards
        JPanel stats = new JPanel(new java.awt.GridLayout(1, 4, 12, 12));
        stats.setBackground(UiKit.GRAY_BG);
        stats.setBorder(new EmptyBorder(0, 0, 10, 0));

        ViolationService vdao = ServiceFactory.getViolationService();
        PaymentService pdao = ServiceFactory.getPaymentService();

        addStatCard(stats, "Total Violations", String.valueOf(vdao.findAll().size()), UiKit.NAVY);
        addStatCard(stats, "Pending Payments", String.valueOf(pdao.unpaidCount()), UiKit.AMBER);
        addStatCard(stats, "Paid Violations", String.valueOf(pdao.paidCount()), UiKit.GREEN);
        addStatCard(stats, "Total Collected", "₱" + String.format("%.2f", pdao.totalCollected()), UiKit.GREEN);

        add(stats, BorderLayout.NORTH);

        // Most frequent violation types table
        String[] cols = {"Violation Type", "Count", "Total Fines"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        UiKit.styleTable(table);

        try {
            java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
            java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT vt.description, COUNT(v.violation_id) as cnt, COALESCE(SUM(v.fine_amount),0) as total " +
                "FROM violations v JOIN violation_types vt ON v.violation_type_id = vt.violation_type_id " +
                "GROUP BY vt.description ORDER BY cnt DESC LIMIT 10");
            java.sql.ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[] {
                    rs.getString("description"),
                    rs.getInt("cnt"),
                    "₱" + String.format("%.2f", rs.getDouble("total"))
                });
            }
        } catch (Exception e) { e.printStackTrace(); }

        JPanel subPanel = UiKit.sectionPanel("Most Frequent Violation Types");
        subPanel.add(new JScrollPane(table), BorderLayout.CENTER);

        // Recent activity log
        String[] acols = {"Personnel", "Action", "Table", "Record", "Date"};
        DefaultTableModel amodel = new DefaultTableModel(acols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable atable = new JTable(amodel);
        UiKit.styleTable(atable);

        try {
            List<ActivityLog> logs = ServiceFactory.getActivityLogService().listRecent(20);
            for (ActivityLog l : logs) {
                amodel.addRow(new Object[] {
                    l.getPersonnelId() != null ? l.getPersonnelId() : "-",
                    l.getAction(), l.getTableName(),
                    l.getRecordId() != null ? l.getRecordId() : "-",
                    l.getCreatedAt() != null ? l.getCreatedAt().toString() : "-"
                });
            }
        } catch (Exception e) { e.printStackTrace(); }

        JPanel actPanel = UiKit.sectionPanel("Recent Personnel Activity");
        actPanel.add(new JScrollPane(atable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new java.awt.BorderLayout(0, 10));
        bottom.setBackground(UiKit.GRAY_BG);
        bottom.add(subPanel, BorderLayout.CENTER);
        bottom.add(actPanel, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    private void addStatCard(JPanel parent, String label, String value, Color accent) {
        JPanel card = new JPanel();
        card.setBackground(UiKit.OFF_PAPER);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiKit.GRAY_LINE, 1), new EmptyBorder(12, 12, 12, 12)));

        JPanel strip = new JPanel();
        strip.setBackground(accent);
        strip.setPreferredSize(new java.awt.Dimension(4, 0));

        JLabel val = new JLabel(value);
        val.setFont(UiKit.F_TITLE.deriveFont(24f));
        val.setForeground(UiKit.TEXT_DARK);
        val.setBorder(new EmptyBorder(0, 0, 4, 0));

        JLabel lab = new JLabel(label);
        lab.setFont(UiKit.F_FIELD);
        lab.setForeground(UiKit.TEXT_MUTED);

        card.add(strip, BorderLayout.WEST);
        card.add(val, BorderLayout.CENTER);
        card.add(lab, BorderLayout.SOUTH);
        parent.add(card);
    }
}

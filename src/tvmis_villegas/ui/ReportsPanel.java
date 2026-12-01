package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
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
    private static final Color NAVY = new Color(14, 42, 71);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color WHITE = Color.WHITE;
    private static final Color OFFICIAL_PAPER = Color.WHITE;
    private static final Color GRAY_BG = new Color(240, 243, 248);
    private static final Color GRAY_LINE = new Color(222, 226, 232);
    private static final Color TEXT_DARK = new Color(31, 41, 55);
    private static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);

    public ReportsPanel() {
        if (!Session.getInstance().isAdministrator()) {
            add(new JLabel("Administrator access required."));
            return;
        }

        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Reports & Analytics");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // Stat cards
        JPanel stats = new JPanel(new java.awt.GridLayout(1, 4, 12, 12));
        stats.setBackground(GRAY_BG);
        stats.setBorder(new EmptyBorder(0, 0, 10, 0));

        ViolationService vdao = ServiceFactory.getViolationService();
        PaymentService pdao = ServiceFactory.getPaymentService();

        addStatCard(stats, "Total Violations", String.valueOf(vdao.findAll().size()), NAVY);
        addStatCard(stats, "Pending Payments", String.valueOf(pdao.unpaidCount()), new Color(245, 158, 11));
        addStatCard(stats, "Paid Violations", String.valueOf(pdao.paidCount()), new Color(16, 185, 129));
        addStatCard(stats, "Total Collected", "₱" + String.format("%.2f", pdao.totalCollected()), new Color(16, 185, 129));

        add(stats, BorderLayout.NORTH);

        // Most frequent violation types table
        JLabel sub = new JLabel("Most Frequent Violation Types");
        sub.setFont(FONT_BOLD);
        sub.setForeground(TEXT_DARK);
        sub.setBorder(new EmptyBorder(10, 0, 5, 0));

        String[] cols = {"Violation Type", "Count", "Total Fines"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styleTable(table);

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

        JPanel subPanel = new JPanel(new BorderLayout());
        subPanel.setBackground(OFFICIAL_PAPER);
        subPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1), new EmptyBorder(14, 14, 14, 14)));
        subPanel.add(sub, BorderLayout.NORTH);
        subPanel.add(new JScrollPane(table), BorderLayout.CENTER);
        add(subPanel, BorderLayout.CENTER);

        // Recent activity log
        JLabel act = new JLabel("Recent Personnel Activity");
        act.setFont(FONT_BOLD);
        act.setForeground(TEXT_DARK);
        act.setBorder(new EmptyBorder(10, 0, 5, 0));

        String[] acols = {"Personnel", "Action", "Table", "Record", "Date"};
        DefaultTableModel amodel = new DefaultTableModel(acols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable atable = new JTable(amodel);
        styleTable(atable);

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

        JPanel actPanel = new JPanel(new BorderLayout());
        actPanel.setBackground(OFFICIAL_PAPER);
        actPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1), new EmptyBorder(14, 14, 14, 14)));
        actPanel.add(act, BorderLayout.NORTH);
        actPanel.add(new JScrollPane(atable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new java.awt.BorderLayout(0, 10));
        bottom.setBackground(GRAY_BG);
        bottom.add(subPanel, BorderLayout.CENTER);
        bottom.add(actPanel, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    private void addStatCard(JPanel parent, String label, String value, Color accent) {
        JPanel card = new JPanel();
        card.setBackground(OFFICIAL_PAPER);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1), new EmptyBorder(12, 12, 12, 12)));

        JPanel strip = new JPanel();
        strip.setBackground(accent);
        strip.setPreferredSize(new java.awt.Dimension(4, 0));

        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", Font.BOLD, 24));
        val.setForeground(TEXT_DARK);
        val.setBorder(new EmptyBorder(0, 0, 4, 0));

        JLabel lab = new JLabel(label);
        lab.setFont(FONT_BASE);
        lab.setForeground(new Color(100, 116, 139));

        card.add(strip, BorderLayout.WEST);
        card.add(val, BorderLayout.CENTER);
        card.add(lab, BorderLayout.SOUTH);
        parent.add(card);
    }

    private void styleTable(JTable table) {
        table.setFont(FONT_BASE);
        table.setRowHeight(28);
        table.getTableHeader().setBackground(NAVY);
        table.getTableHeader().setForeground(WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
    }
}

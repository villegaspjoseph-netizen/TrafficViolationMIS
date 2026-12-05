package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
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
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.ActivityLog;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ActivityLogService;
import tvmis_villegas.service.PaymentService;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.AutoTableLoader;
import tvmis_villegas.util.ErrorReporter;

/**
 * Reports & Analytics panel — Administrator-only reporting view.
 *
 * <p>Displays enforcement KPI stat cards, the most frequent violation types,
 * and recent personnel activity. Includes action buttons for refreshing data,
 * exporting the report to CSV, and printing.</p>
 *
 * <p>Agents cannot access this panel (enforced in MainApp.isAllowed()).</p>
 */
public class ReportsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public ReportsPanel() {
        if (!Session.getInstance().isAdministrator()) {
            add(new JLabel("Administrator access required."));
            return;
        }

        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Header with role badge
        JPanel titleBar = new JPanel(new BorderLayout(0, 0));
        titleBar.setOpaque(false);
        titleBar.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel title = new JLabel("REPORTS & ANALYTICS");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.NAVY);
        titleBar.add(title, BorderLayout.WEST);
        JLabel adminBadge = UiKit.infoChip("ADMINISTRATOR ONLY", UiKit.NAVY);
        titleBar.add(adminBadge, BorderLayout.EAST);
        add(titleBar, BorderLayout.NORTH);

        // Info banner
        JPanel banner = UiKit.infoBanner(
            "Enforcement KPIs for LTO Region XI. View violation frequency, payment status, "
            + "and recent personnel activity. Export the full report to CSV for offline review.",
            UiKit.NAVY, UiKit.WHITE);
        add(banner, BorderLayout.NORTH);

        // Toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        JButton btnRefresh = UiKit.ghostButton("Refresh");
        JButton btnExport = UiKit.primaryButton("Export to CSV");
        JButton btnPrint = UiKit.ghostButton("Print Report");

        toolbar.add(btnRefresh);
        toolbar.add(btnExport);
        toolbar.add(btnPrint);
        add(toolbar, BorderLayout.NORTH);

        // Stat cards
        ViolationService vdao = ServiceFactory.getViolationService();
        PaymentService pdao = ServiceFactory.getPaymentService();

        JPanel stats = new JPanel(new java.awt.GridLayout(1, 4, 12, 12));
        stats.setBackground(UiKit.GRAY_BG);
        stats.setBorder(new EmptyBorder(0, 0, 10, 0));

        stats.add(UiKit.statCard("Total Violations", String.valueOf(vdao.findAll().size()), UiKit.NAVY, ""));
        stats.add(UiKit.statCard("Pending Payments", String.valueOf(pdao.unpaidCount()), UiKit.AMBER, ""));
        stats.add(UiKit.statCard("Paid Violations", String.valueOf(pdao.paidCount()), UiKit.GREEN, ""));
        stats.add(UiKit.statCard("Total Collected", "₱" + String.format("%.2f", pdao.totalCollected()), UiKit.GREEN, ""));

        add(stats, BorderLayout.NORTH);

        // Most frequent violation types table
        String[] cols = {"Violation Type", "Count", "Total Fines"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        UiKit.styleTable(table);

        try {
            Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "SELECT vt.description, COUNT(v.violation_id) as cnt, COALESCE(SUM(v.fine_amount),0) as total " +
                "FROM violations v JOIN violation_types vt ON v.violation_type_id = vt.violation_type_id " +
                "GROUP BY vt.description ORDER BY cnt DESC LIMIT 10");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[] {
                    rs.getString("description"),
                    rs.getInt("cnt"),
                    "₱" + String.format("%.2f", rs.getDouble("total"))
                });
            }
            rs.close();
            ps.close();
            conn.close();
        } catch (Exception e) { ErrorReporter.unexpected("UI", e); }

        JPanel subPanel = UiKit.sectionPanel("Most Frequent Violation Types");
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        subPanel.add(scroll, BorderLayout.CENTER);

        // ================= AUTO TABLE LOADER (violations table) =================
        AutoTableLoader reportsTableLoader = new AutoTableLoader(this, subPanel, table, scroll);
        reportsTableLoader.emptyIcon(Icons.get(Icons.Kind.DOCUMENT, 48, UiKit.SLATE_500))
                .emptyTitle("No violation data found")
                .emptySubtitle("Violation records will appear here once citations are recorded.")
                .load(() -> {
                    reloadTable(model);
                    return null;
                })
                .refresh();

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
        } catch (Exception e) { ErrorReporter.unexpected("UI", e); }

        JPanel actPanel = UiKit.sectionPanel("Recent Personnel Activity");
        JScrollPane ascroll = new JScrollPane(atable);
        UiKit.styleScroll(ascroll);
        actPanel.add(ascroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new java.awt.BorderLayout(0, 10));
        bottom.setBackground(UiKit.GRAY_BG);
        bottom.add(subPanel, BorderLayout.CENTER);
        bottom.add(actPanel, BorderLayout.SOUTH);
        add(bottom, BorderLayout.CENTER);

        // Button actions
        btnRefresh.addActionListener(e -> {
            reportsTableLoader.refresh();
            reloadActivityTable(amodel);
            loadStats(stats, vdao, pdao);
        });

        btnExport.addActionListener(e -> exportToCsv(model, amodel));

        btnPrint.addActionListener(e -> {
            try {
                java.awt.print.PrinterJob pj = java.awt.print.PrinterJob.getPrinterJob();
                pj.setPrintable((g, pageFormat, pageIndex) -> {
                    if (pageIndex > 0) return java.awt.print.Printable.NO_SUCH_PAGE;
                    double scale = Math.min(
                        pageFormat.getImageableWidth() / 800.0,
                        pageFormat.getImageableHeight() / 1000.0);
                    g.translate((int) pageFormat.getImageableX(), (int) pageFormat.getImageableY());
                    ((java.awt.Graphics2D) g).scale(scale, scale);
                    printReport(g);
                    return java.awt.print.Printable.PAGE_EXISTS;
                });
                if (pj.printDialog()) {
                    pj.print();
                }
            } catch (Exception ex) {
                ErrorReporter.unexpected("UI", ex);
                JOptionPane.showMessageDialog(this, "Print failed: " + ex.getMessage(),
                    "Print Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /* ================= Helpers ================= */

    private void loadStats(JPanel statsPanel, ViolationService vdao, PaymentService pdao) {
        // Remove existing stat cards and re-add refreshed ones
        statsPanel.removeAll();
        statsPanel.add(UiKit.statCard("Total Violations", String.valueOf(vdao.findAll().size()), UiKit.NAVY, ""));
        statsPanel.add(UiKit.statCard("Pending Payments", String.valueOf(pdao.unpaidCount()), UiKit.AMBER, ""));
        statsPanel.add(UiKit.statCard("Paid Violations", String.valueOf(pdao.paidCount()), UiKit.GREEN, ""));
        statsPanel.add(UiKit.statCard("Total Collected", "₱" + String.format("%.2f", pdao.totalCollected()), UiKit.GREEN, ""));
        statsPanel.revalidate();
        statsPanel.repaint();
    }

    private void reloadTable(DefaultTableModel model) {
        model.setRowCount(0);
        try {
            Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "SELECT vt.description, COUNT(v.violation_id) as cnt, COALESCE(SUM(v.fine_amount),0) as total " +
                "FROM violations v JOIN violation_types vt ON v.violation_type_id = vt.violation_type_id " +
                "GROUP BY vt.description ORDER BY cnt DESC LIMIT 10");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[] {
                    rs.getString("description"),
                    rs.getInt("cnt"),
                    "₱" + String.format("%.2f", rs.getDouble("total"))
                });
            }
            rs.close();
            ps.close();
            conn.close();
        } catch (Exception e) {
            ErrorReporter.unexpected("UI", e);
        }
    }

    private void reloadActivityTable(DefaultTableModel amodel) {
        amodel.setRowCount(0);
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
        } catch (Exception e) {
            ErrorReporter.unexpected("UI", e);
        }
    }

    private void exportToCsv(DefaultTableModel model, DefaultTableModel amodel) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Report to CSV");
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        chooser.setSelectedFile(new File("tvmis_report_" + timestamp + ".csv"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("TVMIS Report - LTO Region XI\n");
            writer.write("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n\n");

            writer.write("=== Stat Cards ===\n");
            // Stats are not in a model; we export tables only below
            writer.write("\n=== Most Frequent Violation Types ===\n");
            for (int i = 0; i < model.getColumnCount(); i++) {
                writer.write(model.getColumnName(i));
                if (i < model.getColumnCount() - 1) writer.write(",");
            }
            writer.write("\n");
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) {
                    writer.write(csvEscape(String.valueOf(model.getValueAt(r, c))));
                    if (c < model.getColumnCount() - 1) writer.write(",");
                }
                writer.write("\n");
            }

            writer.write("\n=== Recent Personnel Activity ===\n");
            for (int i = 0; i < amodel.getColumnCount(); i++) {
                writer.write(amodel.getColumnName(i));
                if (i < amodel.getColumnCount() - 1) writer.write(",");
            }
            writer.write("\n");
            for (int r = 0; r < amodel.getRowCount(); r++) {
                for (int c = 0; c < amodel.getColumnCount(); c++) {
                    writer.write(csvEscape(String.valueOf(amodel.getValueAt(r, c))));
                    if (c < amodel.getColumnCount() - 1) writer.write(",");
                }
                writer.write("\n");
            }

            JOptionPane.showMessageDialog(this,
                "Report exported to " + file.getName(), "Export", JOptionPane.INFORMATION_MESSAGE);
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

    private void printReport(java.awt.Graphics g) {
        int y = 40;
        g.drawString("TVMIS Report - LTO Region XI", 40, y);
        y += 20;
        g.drawString("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), 40, y);
        y += 30;

        g.drawString("Most Frequent Violation Types:", 40, y);
        y += 20;
        g.drawString("Violation Type           Count   Total Fines", 40, y);
        y += 15;
        try {
            Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                "SELECT vt.description, COUNT(v.violation_id) as cnt, COALESCE(SUM(v.fine_amount),0) as total " +
                "FROM violations v JOIN violation_types vt ON v.violation_type_id = vt.violation_type_id " +
                "GROUP BY vt.description ORDER BY cnt DESC LIMIT 10");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                g.drawString(String.format("%-25s %-6d ₱%.2f",
                    truncate(rs.getString("description"), 25),
                    rs.getInt("cnt"),
                    rs.getDouble("total")), 40, y);
                y += 18;
            }
            rs.close();
            ps.close();
            conn.close();
        } catch (Exception e) { ErrorReporter.unexpected("UI", e); }

        y += 20;
        g.drawString("Recent Personnel Activity:", 40, y);
        y += 20;
        try {
            List<ActivityLog> logs = ServiceFactory.getActivityLogService().listRecent(20);
            for (ActivityLog l : logs) {
                g.drawString(String.format("Personnel %s | %-15s | %s | %s",
                    l.getPersonnelId() != null ? l.getPersonnelId() : "-",
                    truncate(l.getAction(), 15),
                    l.getTableName() != null ? l.getTableName() : "-",
                    l.getCreatedAt() != null ? l.getCreatedAt().toString() : "-"), 40, y);
                y += 18;
            }
        } catch (Exception e) { ErrorReporter.unexpected("UI", e); }
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) : s;
    }
}

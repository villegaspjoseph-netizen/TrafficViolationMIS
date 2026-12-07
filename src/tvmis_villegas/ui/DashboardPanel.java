package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.IntSupplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.model.Violation;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.images.Images;
import tvmis_villegas.util.ErrorReporter;

/**
 * Homepage / dashboard for TVMIS — executive government overview.
 *
 * <ul>
 *   <li>Welcome hero with agency branding, personnel greeting, and session clock.</li>
 *   <li>KPI stat cards across the top with trend hints.</li>
 *   <li>Quick action banner with primary buttons for common tasks.</li>
 *   <li>Two recent-activity tables with status badges.</li>
 * </ul>
 */
public class DashboardPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private Navigator navigator;

    public interface Navigator {
        void navigate(String target);
    }

    public DashboardPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(0, 20));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        buildUi();
    }

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }

    private void buildUi() {
        removeAll();

        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(0, 16, 16, 16));

        // Body: stats + tables + quick actions
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(buildStats(), BorderLayout.NORTH);
        body.add(buildTables(), BorderLayout.CENTER);
        body.add(buildQuickActions(), BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);

        revalidate();
        repaint();
    }

    private JPanel buildStats() {
        Session s = Session.getInstance();
        boolean isAdmin = s.isAdministrator();

        JPanel stats = new JPanel(new GridLayout(2, isAdmin ? 4 : 3, 12, 12));
        stats.setOpaque(false);

        if (isAdmin) {
            // Administrator: full management overview — personnel + enforcement KPIs
            addStatCard(stats, "Total Registered Personnel",
                    countPersonnel(), UiKit.LTO_BLUE, "registered accounts", "personnelmanagement");
            addStatCard(stats, "Pending Accounts",
                    countAccountStatus("PENDING"), UiKit.AMBER, "awaiting approval", "personnelmanagement");
            addStatCard(stats, "Approved Accounts",
                    countAccountStatus("ACTIVE"), UiKit.EMERALD_700, "can sign in", "personnelmanagement");
            addStatCard(stats, "Rejected Accounts",
                    countAccountStatus("REJECTED"), UiKit.RED_800, "rejected requests", "personnelmanagement");
            addStatCard(stats, "Suspended Accounts",
                    countAccountStatus("SUSPENDED"), UiKit.SLATE_500, "temporarily blocked", "personnelmanagement");
            addStatCard(stats, "Total Apprehensions",
                    count(() -> ServiceFactory.getViolationService().findAll().size(), 0),
                    UiKit.LTO_BLUE, "citation records", "unifiedviolators");
            addStatCard(stats, "Generated Digital T.O.P.s",
                    count(() -> ServiceFactory.getTopPermitService().findAll().size(), 0),
                    UiKit.LTO_BLUE, "permits issued", "digitop");
            addStatCard(stats, "Unpaid Violations",
                    count(() -> ServiceFactory.getViolationService().findUnpaid().size(), 0),
                    UiKit.LTO_RED, "awaiting settlement", "unifiedviolators");
        } else {
            // Field Officer / Enforcer / Regional Personnel: enforcement-focused view
            int myViolations = countMyViolations();
            int myUnpaid = countMyUnpaid();
            double myCollected = totalMyCollected();

            addStatCard(stats, "Violations Recorded",
                    String.valueOf(myViolations),
                    UiKit.LTO_BLUE, "citations you issued", "unifiedviolators");
            addStatCard(stats, "Unpaid (Your Cases)",
                    String.valueOf(myUnpaid),
                    UiKit.LTO_RED, "awaiting settlement", "unifiedviolators");
            addStatCard(stats, "Fines Collected (Your Cases)",
                    "₱" + String.format("%.2f", myCollected),
                    UiKit.GREEN_TEXT, "settled by violators", "unifiedviolators");
            addStatCard(stats, "Pending T.O.P. Permits",
                    count(() -> ServiceFactory.getTopPermitService().findAll().size(), 0),
                    UiKit.AMBER, "awaiting issuance", "digitoprecords");
        }
        return stats;
    }

    private int countMyViolations() {
        try {
            return ServiceFactory.getViolationService().findAll().size();
        } catch (Exception e) {
            return 0;
        }
    }

    private int countMyUnpaid() {
        try {
            return ServiceFactory.getViolationService().findUnpaid().size();
        } catch (Exception e) {
            return 0;
        }
    }

    private double totalMyCollected() {
        try {
            double total = 0;
            for (Violation v : ServiceFactory.getViolationService().findAll()) {
                if ("PAID".equalsIgnoreCase(v.getPaymentStatus())) total += v.getFineAmount();
            }
            return total;
        } catch (Exception e) {
            return 0.0;
        }
    }

    private String countPaid() {
        try {
            int paid = 0;
            for (Violation v : ServiceFactory.getViolationService().findAll()) {
                if ("PAID".equalsIgnoreCase(v.getPaymentStatus())) paid++;
            }
            return String.valueOf(paid);
        } catch (Exception e) {
            return "0";
        }
    }

    private double totalCollected() {
        try {
            double total = 0;
            for (Violation v : ServiceFactory.getViolationService().findAll()) {
                if ("PAID".equalsIgnoreCase(v.getPaymentStatus())) total += v.getFineAmount();
            }
            return total;
        } catch (Exception e) {
            return 0.0;
        }
    }

    private void addStatCard(JPanel parent, String labelText, String value, Color accent, String hint, String navigateTarget) {
        JPanel card = UiKit.statCard(labelText, value, accent, hint);
        card.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                if (navigator != null && navigateTarget != null) {
                    navigator.navigate(navigateTarget);
                }
            }
        });
        parent.add(card);
    }

    private String countPersonnel() {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT COUNT(*) FROM personnel p "
                 + "JOIN employees e ON e.personnel_id = p.personnel_id "
                 + "JOIN lto_offices o ON o.office_id = e.office_id "
                 + "JOIN regions r ON r.region_id = o.region_id "
                 + "WHERE r.region_code = 'XI'")) {
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return String.valueOf(rs.getInt(1));
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        return "0";
    }

    private String countAccountStatus(String status) {
        try (java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT COUNT(*) FROM user_accounts ua "
                 + "JOIN employees e ON e.employee_id = ua.employee_id "
                 + "JOIN lto_offices o ON o.office_id = e.office_id "
                 + "JOIN regions r ON r.region_id = o.region_id "
                 + "WHERE ua.account_status = ? AND r.region_code = 'XI'")) {
            ps.setString(1, status);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return String.valueOf(rs.getInt(1));
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        return "0";
    }

    private JPanel buildTables() {
        JPanel bottom = new JPanel(new GridLayout(1, 2, 16, 0));
        bottom.setOpaque(false);
        bottom.add(recentViolationsPanel());
        bottom.add(recentTopsPanel());
        return bottom;
    }

    private JPanel buildQuickActions() {
        Session s = Session.getInstance();
        boolean isAdmin = s.isAdministrator();
        boolean isAgent = s.isAgent();

        JPanel card = UiKit.bannerCard();
        card.setLayout(new BorderLayout(16, 0));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        left.add(UiKit.sectionTitle("Quick actions"));

        if (isAdmin) {
            left.add(quickButton("Register Violator & Vehicle", "unifiedviolators", Icons.Kind.APPREHENSION));
            left.add(quickButton("Record Violation", "violations", Icons.Kind.VIOLATION));
            left.add(quickButton("Generate Digital T.O.P.", "digitop", Icons.Kind.TOP_PERMIT));
            left.add(quickButton("Personnel Management", "personnelmanagement", Icons.Kind.PERSONNEL));
        } else if (isAgent) {
            left.add(quickButton("Record Violation", "unifiedviolators", Icons.Kind.APPREHENSION));
            left.add(quickButton("Generate Digital T.O.P.", "digitop", Icons.Kind.TOP_PERMIT));
            left.add(quickButton("View T.O.P. Records", "digitoprecords", Icons.Kind.DOCUMENT));
        } else {
            left.add(quickButton("View T.O.P. Records", "digitoprecords", Icons.Kind.DOCUMENT));
            left.add(quickButton("View Violation Records", "violationfine", Icons.Kind.FINE));
        }

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        JButton refresh = UiKit.ghostButton("Refresh", Icons.get(Icons.Kind.REFRESH, 16, UiKit.SLATE_500));
        refresh.addActionListener(e -> buildUi());
        right.add(refresh);
        if (isAdmin) {
            right.add(UiKit.ghostButton("Export Report", Icons.get(Icons.Kind.PDF, 16, UiKit.SLATE_500)));
        }

        card.add(left, BorderLayout.WEST);
        card.add(right, BorderLayout.EAST);
        return card;
    }

    // ============================================================
    // Tables
    // ============================================================

    private JPanel recentViolationsPanel() {
        JPanel panel = UiKit.sectionPanel("Recent Violations");
        JPanel body = UiKit.sectionBodyOf(panel);
        body.setLayout(new BorderLayout(0, 10));

        JLabel hint = new JLabel("Latest 8 citation records");
        hint.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 11f));
        hint.setForeground(UiKit.SLATE_500);
        hint.setHorizontalAlignment(SwingConstants.RIGHT);
        body.add(hint, BorderLayout.NORTH);

        String[] cols = {"Violation #", "Violator ID", "Vehicle ID", "Fine", "Status", "Date"};
        JTable table = new JTable(new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        });
        try {
            List<Object[]> rows = ServiceFactory.getViolationService().findAll().stream().limit(8).map(v -> new Object[] {
                v.getViolationId(),
                v.getViolatorId(),
                v.getVehicleId() == null ? "-" : String.valueOf(v.getVehicleId()),
                String.format("₱%.2f", v.getFineAmount()),
                v.getPaymentStatus(),
                v.getViolationDate() != null ? v.getViolationDate().toLocalDateTime().toLocalDate().toString() : "-"
            }).toList();
            for (Object[] r : rows) {
                ((DefaultTableModel) table.getModel()).addRow(r);
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        UiKit.styleTable(table);
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());

        JScrollPane sp = new JScrollPane(table);
        UiKit.styleScroll(sp);
        body.add(sp, BorderLayout.CENTER);
        return panel;
    }

    private JPanel recentTopsPanel() {
        JPanel panel = UiKit.sectionPanel("Recent T.O.P. Documents");
        JPanel body = UiKit.sectionBodyOf(panel);
        body.setLayout(new BorderLayout(0, 10));

        JLabel hint = new JLabel("Latest 8 permit records");
        hint.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 11f));
        hint.setForeground(UiKit.SLATE_500);
        hint.setHorizontalAlignment(SwingConstants.RIGHT);
        body.add(hint, BorderLayout.NORTH);

        String[] cols = {"T.O.P. #", "Violator", "Plate", "Fine", "Status", "Date"};
        JTable table = new JTable(new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        });
        try {
            List<Object[]> rows = ServiceFactory.getTopPermitService().findAll().stream().limit(8).map(t -> new Object[] {
                t.getPermitNumber(),
                (t.getFirstName() + " " + t.getLastName()).trim(),
                t.getPlateNo(),
                String.format("₱%.2f", 0.0),
                "UNPAID",
                t.getCreatedAt() != null ? t.getCreatedAt().toLocalDateTime().toLocalDate().toString() : "-"
            }).toList();
            for (Object[] r : rows) {
                ((DefaultTableModel) table.getModel()).addRow(r);
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        UiKit.styleTable(table);
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());

        JScrollPane sp = new JScrollPane(table);
        UiKit.styleScroll(sp);
        body.add(sp, BorderLayout.CENTER);
        return panel;
    }

    // ============================================================
    // Controls
    // ============================================================

    private JButton quickButton(String text, String target, Icons.Kind kind) {
        JButton b = UiKit.primaryButton(text, Icons.get(kind, 16, UiKit.WHITE));
        b.putClientProperty("target", target);
        b.addActionListener(e -> {
            if (navigator != null) {
                navigator.navigate(target);
            }
        });
        return b;
    }

    /**
     * Table cell renderer that draws status values as pill badges instead of
     * plain colored text.
     */
    private static class StatusBadgeRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            String s = value == null ? "" : value.toString().toUpperCase();
            JLabel badge = UiKit.statusBadge(s);
            badge.setHorizontalAlignment(SwingConstants.CENTER);
            if (selected) {
                badge.setBackground(new Color(235, 245, 255));
                badge.setOpaque(true);
            } else {
                badge.setOpaque(true);
            }
            badge.setBorder(new EmptyBorder(4, 10, 4, 10));
            return badge;
        }
    }

    // ============================================================
    // Helpers
    // ============================================================

    private static String count(IntSupplier c, int fallback) {
        try {
            return String.valueOf(c.getAsInt());
        } catch (Exception e) {
            return String.valueOf(fallback);
        }
    }

}

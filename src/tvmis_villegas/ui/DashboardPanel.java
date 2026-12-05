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

    private JLabel clockLabel;
    private Timer clockTimer;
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

        // North: welcome hero
        JPanel northStack = new JPanel();
        northStack.setLayout(new BoxLayout(northStack, BoxLayout.Y_AXIS));
        northStack.setOpaque(false);

        JPanel hero = buildHero();
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, hero.getPreferredSize().height));
        northStack.add(hero);
        northStack.add(Box.createRigidArea(new Dimension(0, 16)));

        add(northStack, BorderLayout.NORTH);

        // Body: stats + tables + quick actions
        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        body.add(buildStats(), BorderLayout.NORTH);
        body.add(buildTables(), BorderLayout.CENTER);
        body.add(buildQuickActions(), BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);

        startClock(clockLabel);
        revalidate();
        repaint();
    }

    private JPanel buildHero() {
        JPanel hero = UiKit.card();
        hero.setLayout(new BorderLayout(20, 0));

        // Brand (west): LTO badge + agency / portal text
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(ltoBadge(48)));

        JPanel brandText = new JPanel();
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.setOpaque(false);
        brandText.add(UiKit.label("Republic of the Philippines"));
        brandText.add(UiKit.label("Land Transportation Office"));
        brandText.add(Box.createRigidArea(new Dimension(0, 4)));
        JLabel portal = new JLabel("TVMIS Official Portal");
        portal.setFont(UiKit.F_TITLE);
        portal.setForeground(UiKit.SLATE_900);
        brandText.add(portal);

        brand.add(brandText);

        // Title column (center): page title + subtitle + role badge
        JPanel titleCol = new JPanel();
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));
        titleCol.setOpaque(false);
        JLabel title = new JLabel("Executive Dashboard");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.SLATE_900);
        titleCol.add(title);
        titleCol.add(Box.createRigidArea(new Dimension(0, 4)));
        JLabel sub = new JLabel("LTO Violation Management  •  Region XI – Davao Region");
        sub.setFont(UiKit.F_PAGE_SUB);
        sub.setForeground(UiKit.SLATE_500);
        titleCol.add(sub);

        // Role badge (bottom right of title column)
        Session s = Session.getInstance();
        String roleKey = s.getRoleName();
        JLabel roleBadge = UiKit.statusBadge("ROLE: " + roleKey,
                s.isAdministrator() ? UiKit.RED_100 : UiKit.EMERALD_100,
                s.isAdministrator() ? UiKit.RED_800 : UiKit.EMERALD_700);
        roleBadge.setAlignmentX(Component.LEFT_ALIGNMENT);
        roleBadge.setBorder(new EmptyBorder(2, 0, 0, 0));
        titleCol.add(roleBadge);

        // Right: user greeting + clock
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);

        JPanel greeting = new JPanel();
        greeting.setLayout(new BoxLayout(greeting, BoxLayout.Y_AXIS));
        greeting.setOpaque(false);
        JLabel userName = new JLabel("Welcome, " + Session.getInstance().getFullName());
        userName.setFont(UiKit.F_LABEL);
        userName.setForeground(UiKit.SLATE_700);
        userName.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel userRole = new JLabel(Session.getInstance().getRoleName());
        userRole.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 10f));
        userRole.setForeground(UiKit.SLATE_500);
        userRole.setAlignmentX(Component.RIGHT_ALIGNMENT);
        greeting.add(userName);
        greeting.add(Box.createRigidArea(new Dimension(0, 1)));
        greeting.add(userRole);

        clockLabel = new JLabel("");
        clockLabel.setFont(UiKit.F_FIELD.deriveFont(Font.BOLD, 11f));
        clockLabel.setForeground(UiKit.SLATE_700);
        clockLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        right.add(greeting);
        right.add(Box.createRigidArea(new Dimension(0, 12)));
        right.add(clockLabel);

        hero.add(brand, BorderLayout.WEST);
        hero.add(titleCol, BorderLayout.CENTER);
        hero.add(right, BorderLayout.EAST);
        return hero;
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

    private void startClock(JLabel label) {
        if (clockTimer != null) {
            clockTimer.stop();
        }
        if (label == null) {
            return;
        }
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        label.setText(now.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy  hh:mm:ss a")));
        clockTimer = new Timer(1000, e -> {
            java.time.LocalDateTime n = java.time.LocalDateTime.now();
            label.setText(n.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy  hh:mm:ss a")));
        });
        clockTimer.start();
    }

    /**
     * Badge used by the dashboard hero — loads the official TVMIS badge from
     * the image package, falling back to a painted LTO/PH placeholder.
     */
    static Icon ltoBadge(int d) {
        Icon badge = Images.icon(Images.BADGE, d);
        if (badge != null) {
            return badge;
        }
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(d, d, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(new Color(8, 38, 82));
        g.fillOval(0, 0, d, d);
        g.setColor(java.awt.Color.WHITE);
        g.fillOval(3, 3, d - 6, d - 6);
        g.setColor(new Color(0, 56, 168));
        g.setStroke(new java.awt.BasicStroke(1.5f));
        g.drawOval(3, 3, d - 6, d - 6);
        g.setColor(new Color(206, 17, 38));
        g.setStroke(new java.awt.BasicStroke(2f));
        g.drawArc(5, 5, d - 10, d - 10, 30, 90);

        g.setFont(new Font("Segoe UI", Font.BOLD, Math.max(9, d / 4)));
        g.setColor(new Color(8, 38, 82));
        drawCentered(g, "LTO", 0, d / 4, d, d / 4);
        g.setColor(new Color(206, 17, 38));
        g.setFont(new Font("Segoe UI", Font.BOLD, Math.max(7, d / 6)));
        drawCentered(g, "PH", 0, d / 2, d, d / 5);

        g.dispose();
        return new javax.swing.ImageIcon(img);
    }

    private static void drawCentered(java.awt.Graphics2D g, String text, int x, int y, int w, int h) {
        java.awt.FontMetrics fm = g.getFontMetrics();
        int tx = x + (w - fm.stringWidth(text)) / 2;
        int ty = y + (h - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, tx, ty);
    }
}

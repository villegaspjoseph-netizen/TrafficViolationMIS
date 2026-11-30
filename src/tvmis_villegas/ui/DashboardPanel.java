package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.dao.ViolationDAO;
import tvmis_villegas.dao.PaymentDAO;
import tvmis_villegas.dao.ViolatorDAO;
import tvmis_villegas.dao.VehicleDAO;
import tvmis_villegas.model.Session;

public class DashboardPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final Color NAVY = new Color(14, 42, 71);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color GREEN = new Color(16, 185, 129);
    private static final Color RED = new Color(239, 68, 68);
    private static final Color AMBER = new Color(245, 158, 11);
    private static final Color WHITE = Color.WHITE;
    private static final Color OFFICIAL_PAPER = Color.WHITE;
    private static final Color GRAY_BG = new Color(240, 243, 248);
    private static final Color GRAY_LINE = new Color(222, 226, 232);
    private static final Color TEXT_DARK = new Color(31, 41, 55);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);

    private static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_SMALL_B = new Font("Segoe UI", Font.BOLD, 12);

    public DashboardPanel() {
        setBackground(GRAY_BG);
        setLayout(new BorderLayout(14, 14));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // ============ TOP TVMIS TOOLBAR (mirrors HTML toolbar) ============
        JPanel toolbar = new JPanel(new BorderLayout(12, 8));
        toolbar.setBackground(new Color(15, 23, 42));
        toolbar.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel brand = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 0));
        brand.setBackground(new Color(15, 23, 42));
        JLabel tvmisMark = new JLabel("TVMIS");
        tvmisMark.setFont(new Font("Segoe UI", Font.BOLD, 18));
        tvmisMark.setForeground(WHITE);
        brand.add(tvmisMark);

        JPanel titleCol = new JPanel();
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));
        titleCol.setBackground(new Color(15, 23, 42));
        JLabel pageTitle = new JLabel("Traffic Violation Management Information System");
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        pageTitle.setForeground(WHITE);
        JLabel subTitle = new JLabel("Dashboard  •  LTO Violation Management  •  Homepage");
        subTitle.setFont(FONT_SMALL);
        subTitle.setForeground(new Color(148, 163, 184));
        titleCol.add(pageTitle);
        titleCol.add(Box.createRigidArea(new Dimension(0, 2)));
        titleCol.add(subTitle);

        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actions.setBackground(new Color(15, 23, 42));
        actions.add(toolbarButton("Refresh"));
        actions.add(toolbarButton("Print Dashboard"));
        actions.add(toolbarButton("Export"));

        toolbar.add(brand, BorderLayout.WEST);
        toolbar.add(titleCol, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);

        // ============ WELCOME ROW (official paper card) ============
        JPanel welcome = new JPanel(new BorderLayout(10, 6));
        welcome.setBackground(OFFICIAL_PAPER);
        welcome.setBorder(officialPaper());

        JLabel userLabel = new JLabel("Welcome back, " + Session.getInstance().getFullName());
        userLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        userLabel.setForeground(TEXT_DARK);

        JLabel roleLabel = new JLabel("Role: " + Session.getInstance().getRoleName());
        roleLabel.setFont(FONT_SMALL);
        roleLabel.setForeground(TEXT_MUTED);

        JLabel clockLabel = new JLabel();
        clockLabel.setFont(FONT_SMALL_B);
        clockLabel.setForeground(ROYAL);
        clockLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBackground(OFFICIAL_PAPER);
        left.add(userLabel);
        left.add(Box.createRigidArea(new Dimension(0, 2)));
        left.add(roleLabel);

        welcome.add(left, BorderLayout.WEST);
        welcome.add(clockLabel, BorderLayout.EAST);

        JPanel northStack = new JPanel();
        northStack.setLayout(new BoxLayout(northStack, BoxLayout.Y_AXIS));
        northStack.setBackground(GRAY_BG);
        northStack.add(toolbar);
        northStack.add(Box.createRigidArea(new Dimension(0, 10)));
        northStack.add(welcome);

        add(northStack, BorderLayout.NORTH);

        // ============ STAT CARDS ============
        JPanel stats = new JPanel(new GridLayout(2, 3, 12, 12));
        stats.setBackground(GRAY_BG);
        stats.setBorder(new EmptyBorder(8, 0, 0, 0));

        addStatCard(stats, "Total Violators", count(() -> new ViolatorDAO().listAll().size(), 0), NAVY);
        addStatCard(stats, "Total Vehicles", count(() -> new VehicleDAO().listAll().size(), 0), NAVY);
        addStatCard(stats, "Total Violations", count(() -> new ViolationDAO().listAll().size(), 0), ROYAL);
        addStatCard(stats, "Pending Payments", count(() -> new PaymentDAO().unpaidCount(), 0), AMBER);
        addStatCard(stats, "Paid Violations", count(() -> new PaymentDAO().paidCount(), 0), GREEN);
        addStatCard(stats, "Total Collected", formatMoney(countDbl(() -> new PaymentDAO().totalCollected(), 0.0)), GREEN);

        // ============ BOTTOM: recent tables ============
        JPanel bottom = new JPanel(new GridLayout(1, 2, 14, 14));
        bottom.setBackground(GRAY_BG);
        bottom.setBorder(new EmptyBorder(12, 0, 0, 0));
        bottom.add(recentViolationsPanel());
        bottom.add(recentPaymentsPanel());

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(GRAY_BG);
        center.add(stats, BorderLayout.NORTH);
        center.add(bottom, BorderLayout.SOUTH);

        add(center, BorderLayout.CENTER);

        // ============ QUICK ACTIONS ============
        JPanel quick = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 8));
        quick.setBackground(GRAY_BG);
        quick.setBorder(new EmptyBorder(12, 0, 0, 0));
        JLabel qLabel = new JLabel("Quick actions");
        qLabel.setFont(FONT_SMALL_B);
        qLabel.setForeground(TEXT_MUTED);
        quick.add(qLabel);
        quick.add(Box.createRigidArea(new Dimension(10, 0)));
        quick.add(quickButton("Register Violator", "violators"));
        quick.add(quickButton("Add Vehicle", "vehicles"));
        quick.add(quickButton("Record Violation", "violations"));
        quick.add(quickButton("Process Payment", "payments"));
        quick.add(Box.createHorizontalGlue());
        add(quick, BorderLayout.SOUTH);

        startClock(clockLabel);
    }

    private JPanel officialPaperPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(OFFICIAL_PAPER);
        panel.setBorder(officialPaper());
        return panel;
    }

    private void addStatCard(JPanel parent, String label, String value, Color accent) {
        JPanel card = new JPanel();
        card.setBackground(OFFICIAL_PAPER);
        card.setLayout(new BorderLayout());
        card.setBorder(officialPaper());

        JPanel accentStrip = new JPanel();
        accentStrip.setBackground(accent);
        accentStrip.setPreferredSize(new Dimension(4, 0));

        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", Font.BOLD, 26));
        val.setForeground(TEXT_DARK);
        val.setBorder(new EmptyBorder(0, 0, 6, 0));

        JLabel lab = new JLabel(label);
        lab.setFont(FONT_BASE);
        lab.setForeground(TEXT_MUTED);

        card.add(accentStrip, BorderLayout.WEST);
        card.add(val, BorderLayout.CENTER);
        card.add(lab, BorderLayout.SOUTH);
        parent.add(card);
    }

    private JButton quickButton(String text, String target) {
        JButton b = new JButton(text);
        b.setBackground(NAVY);
        b.setForeground(WHITE);
        b.setFont(FONT_BASE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new java.awt.Insets(6, 14, 6, 14));
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        b.putClientProperty("target", target);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                b.setBackground(new Color(27, 63, 100));
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                b.setBackground(NAVY);
            }
        });
        return b;
    }

    private javax.swing.border.Border officialPaper() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1),
            new EmptyBorder(12, 12, 12, 12));
    }

    private JPanel recentViolationsPanel() {
        JPanel panel = officialPaperPanel();
        panel.setLayout(new BorderLayout());

        JLabel title = new JLabel("Recent Violations");
        title.setFont(FONT_BOLD);
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        panel.add(title, BorderLayout.NORTH);

        String[] cols = {"#", "Violator", "License No.", "Fine", "Status", "Date"};
        JTable table = new JTable(new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        });
        try {
            List<Object[]> rows = new ViolationDAO().listAll().stream().limit(8).map(v -> {
                return new Object[] {
                    v.getViolationId(),
                    v.getViolatorId(),
                    v.getVehicleId(),
                    String.format("₱%.2f", v.getFineAmount()),
                    v.getPaymentStatus(),
                    v.getViolationDate() != null ? v.getViolationDate().toString() : "-"
                };
            }).toList();
            for (Object[] r : rows) {
                ((DefaultTableModel) table.getModel()).addRow(r);
            }
        } catch (Exception ignored) {}
        styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel recentPaymentsPanel() {
        JPanel panel = officialPaperPanel();
        panel.setLayout(new BorderLayout());

        JLabel title = new JLabel("Recent Payments");
        title.setFont(FONT_BOLD);
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        panel.add(title, BorderLayout.NORTH);

        String[] cols = {"Receipt #", "Amount", "Method", "Date"};
        JTable table = new JTable(new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        });
        try {
            List<Object[]> rows = new PaymentDAO().listAll().stream().limit(8).map(p -> {
                return new Object[] {
                    p.getReceiptNumber(),
                    formatMoney(p.getAmountPaid()),
                    p.getPaymentMethod(),
                    p.getPaymentDate() != null ? p.getPaymentDate().toString() : "-"
                };
            }).toList();
            for (Object[] r : rows) {
                ((DefaultTableModel) table.getModel()).addRow(r);
            }
        } catch (Exception ignored) {}
        styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void styleTable(JTable table) {
        table.setFont(FONT_BASE);
        table.setRowHeight(30);
        table.getTableHeader().setBackground(NAVY);
        table.getTableHeader().setForeground(WHITE);
        table.getTableHeader().setFont(FONT_SMALL_B);
        table.getTableHeader().setReorderingAllowed(false);
    }

    private interface CountInt { int get(); }
    private interface CountDbl { double get(); }

    private String count(CountInt c, int fallback) {
        try { return String.valueOf(c.get()); } catch (Exception e) { return String.valueOf(fallback); }
    }

    private double countDbl(CountDbl c, double fallback) {
        try { return c.get(); } catch (Exception e) { return fallback; }
    }

    private String formatMoney(double v) {
        return String.format("₱%.2f", v);
    }

    private void startClock(JLabel label) {
        Timer t = new Timer(1000, e -> {
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            label.setText(now.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy  hh:mm:ss a")));
        });
        t.start();
    }

    private JButton toolbarButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(new Color(30, 41, 59, 120));
        b.setForeground(WHITE);
        b.setFont(FONT_BASE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new java.awt.Insets(6, 14, 6, 14));
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(ROYAL); }
            public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(new Color(30, 41, 59, 120)); }
        });
        return b;
    }
}

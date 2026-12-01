package tvmis_villegas.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ServiceFactory;

/**
 * Homepage / dashboard for TVMIS.
 *
 * Uses the dark-blue LTO portal concept: a night-blue gradient canvas, glass
 * cards, official LTO branding and dark data tables. The Digital TOP panel is
 * intentionally left on its own light "official paper" design.
 */
public class DashboardPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    // ---- Dark blue LTO palette ----
    private static final Color BG_TOP = new Color(5, 13, 25);
    private static final Color BG_BOTTOM = new Color(9, 28, 52);
    private static final Color CARD = new Color(14, 33, 57, 235);
    private static final Color CARD_BORDER = new Color(70, 120, 180, 95);
    private static final Color TABLE_BG = new Color(11, 27, 48);
    private static final Color TABLE_ALT = new Color(14, 33, 57);
    private static final Color TABLE_HEADER = new Color(8, 22, 40);
    private static final Color TABLE_GRID = new Color(60, 100, 150, 55);
    private static final Color ACCENT = new Color(56, 132, 255);
    private static final Color ACCENT_DARK = new Color(37, 99, 235);
    private static final Color CYAN = new Color(56, 189, 248);
    private static final Color INDIGO = new Color(129, 140, 248);
    private static final Color TEAL = new Color(45, 212, 191);
    private static final Color GREEN = new Color(52, 211, 153);
    private static final Color AMBER = new Color(251, 191, 36);
    private static final Color RED = new Color(248, 113, 113);
    private static final Color CREAM = new Color(242, 227, 196);
    private static final Color TEXT_LIGHT = new Color(222, 232, 243);
    private static final Color TEXT_MUTED = new Color(150, 172, 198);

    private static final Font F_BASE = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font F_BOLD = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font F_SMALL = new Font("Segoe UI", Font.PLAIN, 10);
    private static final Font F_SMALL_B = new Font("Segoe UI", Font.BOLD, 10);
    private static final Font F_STAT = new Font("Segoe UI", Font.BOLD, 26);

    /** Lets the dashboard ask the main shell to switch cards. */
    public interface Navigator {
        void navigate(String target);
    }

    private JLabel clockLabel;
    private Timer clockTimer;
    private Navigator navigator;

    public DashboardPanel() {
        setOpaque(true);
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(4, 4, 4, 4));
        buildUi();
    }

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }

    // ============================================================
    // Background
    // ============================================================
    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, h, BG_BOTTOM));
        g2.fillRect(0, 0, w, h);

        g2.setPaint(new RadialGradientPaint(new Point2D.Float(w * 0.85f, 0f),
                Math.max(w, h) * 0.85f, new float[]{0f, 1f},
                new Color[]{new Color(37, 99, 235, 46), new Color(37, 99, 235, 0)}));
        g2.fillRect(0, 0, w, h);

        // Faint digital grid.
        g2.setColor(new Color(90, 150, 230, 8));
        for (int x = 0; x < w; x += 48) {
            g2.drawLine(x, 0, x, h);
        }
        for (int y = 0; y < h; y += 48) {
            g2.drawLine(0, y, w, y);
        }

        // Large LTO watermark.
        g2.setFont(new Font("Arial Black", Font.BOLD, 210));
        FontMetrics fm = g2.getFontMetrics();
        String mark = "LTO";
        g2.setColor(new Color(56, 132, 255, 12));
        g2.drawString(mark, w - fm.stringWidth(mark) - 30, h - 30);

        g2.dispose();
    }

    // ============================================================
    // Layout
    // ============================================================
    private void buildUi() {
        removeAll();

        JPanel northStack = new JPanel();
        northStack.setOpaque(false);
        northStack.setLayout(new BoxLayout(northStack, BoxLayout.Y_AXIS));

        JPanel hero = buildHero();
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, hero.getPreferredSize().height));
        northStack.add(hero);
        northStack.add(Box.createRigidArea(new Dimension(0, 14)));

        JPanel welcome = buildWelcome();
        welcome.setAlignmentX(Component.LEFT_ALIGNMENT);
        welcome.setMaximumSize(new Dimension(Integer.MAX_VALUE, welcome.getPreferredSize().height));
        northStack.add(welcome);

        add(northStack, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 16));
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
        GlassCard hero = new GlassCard(new BorderLayout(14, 0), null);
        hero.setBorder(new EmptyBorder(14, 18, 14, 18));

        // ---- Official LTO brand ----
        JPanel brand = transparent(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.add(new JLabel(ltoBadge(54)));

        JPanel brandText = vertical();
        brandText.add(label("Republic of The Philippines", new Font("Segoe UI", Font.BOLD, 10), CREAM));
        brandText.add(label("Land Transportation Office", new Font("Segoe UI", Font.ITALIC, 9), TEXT_MUTED));
        brandText.add(Box.createRigidArea(new Dimension(0, 3)));
        brandText.add(label("Official Portal", new Font("Segoe UI", Font.BOLD, 11), Color.WHITE));
        brand.add(brandText);

        // ---- System title ----
        JPanel titleCol = vertical();
        EllipsisLabel title = new EllipsisLabel("Traffic Violation Management Information System",
                new Font("Segoe UI", Font.BOLD, 14), Color.WHITE);
        titleCol.add(title);
        titleCol.add(Box.createRigidArea(new Dimension(0, 3)));
        titleCol.add(label("Dashboard  •  LTO Violation Management  •  Homepage",
                new Font("Segoe UI", Font.PLAIN, 10), TEXT_MUTED));

        // ---- Clock (kept compact so the system title never clips) ----
        JPanel right = transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        clockLabel = label("", F_SMALL_B, CREAM);
        clockLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        right.add(clockLabel);

        hero.add(brand, BorderLayout.WEST);
        hero.add(titleCol, BorderLayout.CENTER);
        hero.add(right, BorderLayout.EAST);
        return hero;
    }

    private JPanel buildWelcome() {
        GlassCard card = new GlassCard(new BorderLayout(12, 0), ACCENT);
        card.setBorder(new EmptyBorder(12, 18, 12, 18));

        JPanel left = vertical();
        left.add(label("Welcome back, " + safe(Session.getInstance().getFullName(), "Personnel"),
                new Font("Segoe UI", Font.BOLD, 15), Color.WHITE));
        left.add(Box.createRigidArea(new Dimension(0, 3)));
        left.add(label("Role: " + safe(Session.getInstance().getRoleName(), "LTO Personnel"),
                F_SMALL, TEXT_MUTED));

        JPanel right = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        right.add(chip("●  System Online", GREEN));
        right.add(chip("LTO Secure Portal", ACCENT));

        card.add(left, BorderLayout.WEST);
        card.add(right, BorderLayout.EAST);
        return card;
    }

    private JPanel buildStats() {
        JPanel stats = transparent(new GridLayout(2, 3, 14, 14));
        addStatCard(stats, "Total Violators", count(() -> ServiceFactory.getViolatorService().findAll().size(), 0),
                ACCENT, "registered records");
        addStatCard(stats, "Total Vehicles", count(() -> ServiceFactory.getVehicleService().findAll().size(), 0),
                CYAN, "in the registry");
        addStatCard(stats, "Total Violations", count(() -> ServiceFactory.getViolationService().findAll().size(), 0),
                INDIGO, "citation records");
        addStatCard(stats, "Pending Payments", count(() -> ServiceFactory.getPaymentService().unpaidCount(), 0),
                AMBER, "awaiting settlement");
        addStatCard(stats, "Paid Violations", count(() -> ServiceFactory.getPaymentService().paidCount(), 0),
                GREEN, "settled citations");
        addStatCard(stats, "Total Collected", formatMoney(countDbl(() -> ServiceFactory.getPaymentService().totalCollected(), 0.0)),
                TEAL, "fines collected");
        return stats;
    }

    private void addStatCard(JPanel parent, String labelText, String value, Color accent, String hint) {
        GlassCard card = new GlassCard(new BorderLayout(0, 4), accent);
        card.setBorder(new EmptyBorder(12, 18, 12, 16));

        JPanel top = transparent(new BorderLayout());
        top.add(label(labelText.toUpperCase(), F_SMALL_B, TEXT_MUTED), BorderLayout.WEST);
        top.add(label("●", F_SMALL_B, accent), BorderLayout.EAST);

        JLabel val = label(value, F_STAT, Color.WHITE);
        JLabel sub = label(hint, F_SMALL, new Color(118, 146, 178));

        card.add(top, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);
        card.add(sub, BorderLayout.SOUTH);
        parent.add(card);
    }

    private JPanel buildTables() {
        JPanel bottom = transparent(new GridLayout(1, 2, 16, 0));
        bottom.add(recentViolationsPanel());
        bottom.add(recentPaymentsPanel());
        return bottom;
    }

    private JPanel buildQuickActions() {
        GlassCard card = new GlassCard(new BorderLayout(12, 0), null);
        card.setBorder(new EmptyBorder(9, 16, 9, 16));

        JPanel left = transparent(new FlowLayout(FlowLayout.LEFT, 9, 0));
        left.add(label("Quick actions", F_SMALL_B, TEXT_MUTED));
        left.add(quickButton("Register Violator", "violators"));
        left.add(quickButton("Add Vehicle", "vehicles"));
        left.add(quickButton("Record Violation", "violations"));
        left.add(quickButton("Process Payment", "payments"));

        JPanel right = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton refresh = toolbarButton("Refresh");
        refresh.addActionListener(e -> buildUi());
        right.add(refresh);
        right.add(toolbarButton("Export"));

        card.add(left, BorderLayout.WEST);
        card.add(right, BorderLayout.EAST);
        return card;
    }

    // ============================================================
    // Tables
    // ============================================================
    private JPanel recentViolationsPanel() {
        GlassCard panel = new GlassCard(new BorderLayout(0, 10), null);
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel head = transparent(new BorderLayout());
        head.add(label("Recent Violations", new Font("Segoe UI", Font.BOLD, 14), Color.WHITE),
                BorderLayout.WEST);
        JLabel hint = label("Latest 8 records", F_SMALL, TEXT_MUTED);
        hint.setHorizontalAlignment(SwingConstants.RIGHT);
        head.add(hint, BorderLayout.EAST);
        panel.add(head, BorderLayout.NORTH);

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
        } catch (Exception ignored) {
        }
        styleTable(table);
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());

        JScrollPane sp = new JScrollPane(table);
        styleScroll(sp);
        panel.add(sp, BorderLayout.CENTER);
        return panel;
    }

    private JPanel recentPaymentsPanel() {
        GlassCard panel = new GlassCard(new BorderLayout(0, 10), null);
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel head = transparent(new BorderLayout());
        head.add(label("Recent Payments", new Font("Segoe UI", Font.BOLD, 14), Color.WHITE),
                BorderLayout.WEST);
        JLabel hint = label("Latest 8 records", F_SMALL, TEXT_MUTED);
        hint.setHorizontalAlignment(SwingConstants.RIGHT);
        head.add(hint, BorderLayout.EAST);
        panel.add(head, BorderLayout.NORTH);

        String[] cols = {"Receipt #", "Amount", "Method", "Date"};
        JTable table = new JTable(new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        });
        try {
            List<Object[]> rows = ServiceFactory.getPaymentService().findAll().stream().limit(8).map(p -> new Object[] {
                p.getReceiptNumber(),
                formatMoney(p.getAmountPaid()),
                p.getPaymentMethod(),
                p.getPaymentDate() != null ? p.getPaymentDate().toLocalDateTime().toLocalDate().toString() : "-"
            }).toList();
            for (Object[] r : rows) {
                ((DefaultTableModel) table.getModel()).addRow(r);
            }
        } catch (Exception ignored) {
        }
        styleTable(table);

        JScrollPane sp = new JScrollPane(table);
        styleScroll(sp);
        panel.add(sp, BorderLayout.CENTER);
        return panel;
    }

    private void styleTable(JTable table) {
        table.setFont(F_BASE);
        table.setRowHeight(28);
        table.setBackground(TABLE_BG);
        table.setForeground(TEXT_LIGHT);
        table.setGridColor(TABLE_GRID);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(ACCENT_DARK);
        table.setSelectionForeground(Color.WHITE);
        table.setFillsViewportHeight(true);
        table.setOpaque(true);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 30));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                    boolean focused, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, selected, focused, row, column);
                l.setOpaque(true);
                l.setBackground(TABLE_HEADER);
                l.setForeground(CREAM);
                l.setFont(F_SMALL_B);
                l.setBorder(new EmptyBorder(8, 8, 8, 8));
                return l;
            }
        });

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                    boolean focused, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focused, row, column);
                if (!selected) {
                    c.setBackground(row % 2 == 0 ? TABLE_BG : TABLE_ALT);
                    c.setForeground(TEXT_LIGHT);
                }
                setBorder(new EmptyBorder(0, 8, 0, 8));
                return c;
            }
        });
    }

    private void styleScroll(JScrollPane sp) {
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setBackground(TABLE_BG);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.getVerticalScrollBar().setOpaque(false);
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        sp.getVerticalScrollBar().setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = new Color(70, 110, 160);
                this.trackColor = new Color(0, 0, 0, 0);
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return zeroButton();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return zeroButton();
            }

            private JButton zeroButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setMinimumSize(new Dimension(0, 0));
                b.setMaximumSize(new Dimension(0, 0));
                return b;
            }
        });
    }

    // ============================================================
    // Controls
    // ============================================================
    private JButton toolbarButton(String text) {
        return new RoundedButton(text, new Color(255, 255, 255, 16), new Color(56, 132, 255, 110));
    }

    private JButton quickButton(String text, String target) {
        RoundedButton b = new RoundedButton(text, ACCENT_DARK, ACCENT);
        b.putClientProperty("target", target);
        b.addActionListener(e -> {
            if (navigator != null) {
                navigator.navigate(target);
            }
        });
        return b;
    }

    private static JLabel chip(String text, Color color) {
        JLabel chip = new JLabel(text) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 34));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 150));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        chip.setOpaque(false);
        chip.setFont(F_SMALL_B);
        chip.setForeground(color);
        chip.setBorder(new EmptyBorder(5, 10, 5, 10));
        return chip;
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private static JPanel vertical() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    private static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    // ============================================================
    // Helpers
    // ============================================================
    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String formatMoney(double v) {
        return String.format("₱%.2f", v);
    }

    private interface CountInt {
        int get();
    }

    private interface CountDbl {
        double get();
    }

    private static String count(CountInt c, int fallback) {
        try {
            return String.valueOf(c.get());
        } catch (Exception e) {
            return String.valueOf(fallback);
        }
    }

    private static double countDbl(CountDbl c, double fallback) {
        try {
            return c.get();
        } catch (Exception e) {
            return fallback;
        }
    }

    private void startClock(JLabel label) {
        if (clockTimer != null) {
            clockTimer.stop();
        }
        if (label == null) {
            return;
        }
        updateClock(label);
        clockTimer = new Timer(1000, e -> updateClock(label));
        clockTimer.start();
    }

    private static void updateClock(JLabel label) {
        label.setText(java.time.LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy  hh:mm:ss a")));
    }

    /**
     * Small LTO/PH badge used by the dashboard hero and the main sidebar.
     */
    static Icon ltoBadge(int d) {
        BufferedImage img = new BufferedImage(d, d, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(new Color(8, 38, 82));
        g.fillOval(0, 0, d, d);
        g.setColor(Color.WHITE);
        g.fillOval(3, 3, d - 6, d - 6);
        g.setColor(new Color(0, 56, 168));
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(3, 3, d - 6, d - 6);
        g.setColor(new Color(206, 17, 38));
        g.setStroke(new BasicStroke(2f));
        g.drawArc(5, 5, d - 10, d - 10, 30, 90);

        g.setFont(new Font("Segoe UI", Font.BOLD, Math.max(9, d / 4)));
        g.setColor(new Color(8, 38, 82));
        drawCentered(g, "LTO", 0, d / 4, d, d / 4);
        g.setColor(new Color(206, 17, 38));
        g.setFont(new Font("Segoe UI", Font.BOLD, Math.max(7, d / 6)));
        drawCentered(g, "PH", 0, d / 2, d, d / 5);

        g.dispose();
        return new ImageIcon(img);
    }

    private static void drawCentered(Graphics2D g, String text, int x, int y, int w, int h) {
        FontMetrics fm = g.getFontMetrics();
        int tx = x + (w - fm.stringWidth(text)) / 2;
        int ty = y + (h - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, tx, ty);
    }

    // ============================================================
    // Small UI components
    // ============================================================
    /**
     * A label that shortens its text with an ellipsis when the available width
     * is too small, instead of hard-clipping it.
     */
    private static class EllipsisLabel extends JLabel {

        private static final long serialVersionUID = 1L;

        EllipsisLabel(String text, Font font, Color color) {
            super(text);
            setFont(font);
            setForeground(color);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(getFont());
            g2.setColor(getForeground());

            FontMetrics fm = g2.getFontMetrics();
            java.awt.Insets insets = getInsets();
            int avail = getWidth() - insets.left - insets.right;
            String text = getText() == null ? "" : getText();
            if (fm.stringWidth(text) > avail && avail > 0) {
                String ellipsis = "\u2026";
                int end = text.length();
                while (end > 0 && fm.stringWidth(text.substring(0, end) + ellipsis) > avail) {
                    end--;
                }
                text = text.substring(0, end).trim() + ellipsis;
            }
            int baseline = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, insets.left, baseline);
            g2.dispose();
        }
    }

    /** Rounded translucent card used for every panel on the dashboard. */
    private static class GlassCard extends JPanel {

        private static final long serialVersionUID = 1L;

        private final Color accent;

        GlassCard(LayoutManager layout, Color accent) {
            super(layout);
            this.accent = accent;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            g2.setColor(CARD);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.setColor(CARD_BORDER);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);

            if (accent != null) {
                g2.setColor(accent);
                g2.fillRoundRect(0, 14, 4, Math.max(0, h - 28), 4, 4);
            }

            g2.setColor(new Color(255, 255, 255, 16));
            g2.drawLine(18, 1, w - 18, 1);
            g2.dispose();
        }
    }

    /** Flat rounded button with a hover state. */
    private static class RoundedButton extends JButton {

        private static final long serialVersionUID = 1L;

        private final Color base;
        private final Color hover;
        private boolean hovering;

        RoundedButton(String text, Color base, Color hover) {
            super(text);
            this.base = base;
            this.hover = hover;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setForeground(Color.WHITE);
            setFont(F_SMALL_B);
            setBorder(new EmptyBorder(7, 14, 7, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovering = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovering = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(hovering ? hover : base);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 9, 9);
            g2.setColor(new Color(255, 255, 255, 35));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 9, 9);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Colors the payment status column. */
    private static class StatusRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            if (!selected) {
                c.setBackground(row % 2 == 0 ? TABLE_BG : TABLE_ALT);
                String s = value == null ? "" : value.toString();
                if ("PAID".equalsIgnoreCase(s)) {
                    c.setForeground(GREEN);
                } else if ("UNPAID".equalsIgnoreCase(s)) {
                    c.setForeground(AMBER);
                } else if ("PARTIAL".equalsIgnoreCase(s)) {
                    c.setForeground(RED);
                } else {
                    c.setForeground(TEXT_LIGHT);
                }
            }
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setFont(F_BOLD);
            return c;
        }
    }
}

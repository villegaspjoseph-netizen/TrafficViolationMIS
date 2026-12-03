package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.Icon;
import javax.swing.border.EmptyBorder;
import tvmis_villegas.model.Session;
import tvmis_villegas.login;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.ui.Icons;

/**
 * Main application shell: dark navy sidebar navigation + card-based content area.
 * Homepage/dashboard mirrors the digital LTO TOP form design language.
 */
public class MainApp extends JFrame {

    private static final long serialVersionUID = 1L;

    private JPanel content;
    private JLabel clockLabel;
    private JLabel userLabel;
    private JLabel roleLabel;
    private JLabel pageTitle;
    private final java.util.Map<String, NavButton> navButtons = new java.util.HashMap<>();

    // Dark chrome keeps the deep-navy shell identity; accents and light
    // surfaces come from the shared UiKit palette (design-system/tvmis/MASTER.md).
    private static final Color NAVY = UiKit.NAVY;
    private static final Color SLATE = new Color(6, 16, 30);
    private static final Color DASH_BG = SLATE;
    private static final Color WHITE = UiKit.WHITE;
    private static final Color GRAY_BG = UiKit.GRAY_BG;

    // Typography — Lato, matching every content panel.
    private static final Font FONT_BASE = UiKit.lato(Font.PLAIN, 14f);
    private static final Font FONT_BOLD = UiKit.lato(Font.BOLD, 14f);
    private static final Font FONT_SMALL = UiKit.lato(Font.PLAIN, 12f);
    private static final Font FONT_SMALL_B = UiKit.lato(Font.BOLD, 12f);

    public MainApp() {
        setTitle("TVMIS - Traffic Violation Management Information System");
        setSize(1250, 800);
        setMinimumSize(new Dimension(1120, 720));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Bootstrap the service layer once
        ServiceFactory.init();

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(GRAY_BG);

        // ============ SIDEBAR ============
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(250, 0));
        sidebar.setBorder(new EmptyBorder(14, 10, 14, 10));

        JLabel sidebarBadge = new JLabel(DashboardPanel.ltoBadge(44));
        sidebarBadge.setAlignmentX(0.5f);
        sidebar.add(sidebarBadge);
        sidebar.add(Box.createRigidArea(new Dimension(0, 6)));

        JLabel appTitle = new JLabel("TVMIS");
        appTitle.setFont(UiKit.lato(Font.BOLD, 22f));
        appTitle.setForeground(WHITE);
        appTitle.setAlignmentX(0.5f);
        sidebar.add(appTitle);
        sidebar.add(Box.createRigidArea(new Dimension(0, 4)));
        JLabel appSub = new JLabel("LTO Violation System");
        appSub.setFont(FONT_SMALL);
        appSub.setForeground(new Color(165, 180, 200));
        appSub.setAlignmentX(0.5f);
        sidebar.add(appSub);
        sidebar.add(Box.createRigidArea(new Dimension(0, 16)));

        userLabel = new JLabel(Session.getInstance().getFullName());
        userLabel.setFont(FONT_BOLD);
        userLabel.setForeground(WHITE);
        userLabel.setAlignmentX(0.5f);
        userLabel.setBorder(new EmptyBorder(0, 0, 4, 0));
        sidebar.add(userLabel);

        roleLabel = new JLabel(Session.getInstance().getRoleName());
        roleLabel.setFont(FONT_SMALL);
        roleLabel.setForeground(new Color(165, 180, 200));
        roleLabel.setAlignmentX(0.5f);
        sidebar.add(roleLabel);

        sidebar.add(Box.createRigidArea(new Dimension(0, 16)));

        Object[][] navItems = {
            {"Dashboard", "dashboard"},
            {"Traffic Apprehension Management", "unifiedviolators"},
            {"Digital T.O.P. Generation", "digitop"},
            {"Digital T.O.P. Records", "digitoprecords"},
            {"Personnel Management", "personnelmanagement"},
            {"Violation & Fine Management", "violationfine"},
            {"Audit Logs", "auditlogs"},
            {"Logout", "logout"},
        };

        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);
        navList.setBorder(new EmptyBorder(0, 4, 0, 4));

        for (Object[] item : navItems) {
            String label = (String) item[0];
            String target = (String) item[1];

            if (!isAllowed(target)) continue;

            Icon navIcon = iconForTarget(target);
            JButton btn = navButton(label, target, navIcon);
            btn.setAlignmentX(0.0f);
            navList.add(btn);
            navList.add(Box.createRigidArea(new Dimension(0, 3)));
        }

        // The nav list scrolls only if the window is too short for every entry,
        // so no module ever becomes unreachable.
        javax.swing.JScrollPane navScroll = new javax.swing.JScrollPane(navList);
        navScroll.setUI(new javax.swing.plaf.basic.BasicScrollPaneUI());
        navScroll.setBorder(null);
        navScroll.setViewportBorder(null);
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        navScroll.setHorizontalScrollBarPolicy(javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        navScroll.setVerticalScrollBarPolicy(javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        navScroll.getVerticalScrollBar().setUnitIncrement(16);
        navScroll.getVerticalScrollBar().setPreferredSize(new Dimension(6, 0));
        navScroll.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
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
        sidebar.add(navScroll);

        // ---- User profile footer ----
        sidebar.add(Box.createRigidArea(new Dimension(0, 16)));
        JPanel userFooter = new JPanel();
        userFooter.setLayout(new BoxLayout(userFooter, BoxLayout.Y_AXIS));
        userFooter.setOpaque(false);
        userFooter.setAlignmentX(0.5f);
        userFooter.setBorder(new EmptyBorder(8, 10, 8, 10));

        JLabel userName = new JLabel(Session.getInstance().getFullName());
        userName.setFont(UiKit.lato(Font.BOLD, 13f));
        userName.setForeground(WHITE);
        userName.setAlignmentX(0.5f);
        userFooter.add(userName);

        JLabel userRole = new JLabel(Session.getInstance().getRoleName());
        userRole.setFont(UiKit.lato(Font.PLAIN, 11f));
        userRole.setForeground(new Color(165, 180, 200));
        userRole.setAlignmentX(0.5f);
        userFooter.add(userRole);

        userFooter.add(Box.createRigidArea(new Dimension(0, 6)));

        JButton btnLogout = UiKit.sidebarButton("Sign out", Icons.get(Icons.Kind.LOGOUT, 16, UiKit.NAVY));
        btnLogout.addActionListener(e -> navigateTo("logout"));
        btnLogout.setAlignmentX(0.5f);
        userFooter.add(btnLogout);

        sidebar.add(userFooter);

        root.add(sidebar, BorderLayout.WEST);

        // ============ HEADER (top TVMIS toolbar) ============
    JPanel top = new JPanel(new BorderLayout(12, 8));
    top.setBackground(SLATE);
    top.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(59, 130, 246, 80)),
            new EmptyBorder(10, 16, 10, 16)));

    JPanel brand = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 0));
    brand.setBackground(SLATE);
    JLabel tvmisMark = new JLabel("TVMIS");
    tvmisMark.setFont(UiKit.lato(Font.BOLD, 18f));
    tvmisMark.setForeground(WHITE);
    brand.add(tvmisMark);

    pageTitle = new JLabel("Dashboard");
    pageTitle.setFont(UiKit.lato(Font.BOLD, 15f));
    pageTitle.setForeground(WHITE);

    clockLabel = new JLabel();
    clockLabel.setFont(FONT_SMALL_B);
    clockLabel.setForeground(new Color(148, 163, 184));
    clockLabel.setHorizontalAlignment(SwingConstants.RIGHT);

    top.add(brand, BorderLayout.WEST);
    top.add(pageTitle, BorderLayout.CENTER);
    top.add(clockLabel, BorderLayout.EAST);

    root.add(top, BorderLayout.NORTH);

    // ============ CONTENT ============
    content = new JPanel(new java.awt.CardLayout());
    content.setBackground(GRAY_BG);
    content.setBorder(new EmptyBorder(16, 16, 16, 16));

    DashboardPanel dashboard = new DashboardPanel();
    content.add(dashboard, "dashboard");
    content.add(new UnifiedViolatorVehiclePanel(), "unifiedviolators");
    content.add(new DigitalTopPanel(), "digitop");
    DigitalTopRecordsPanel digitopRecords = new DigitalTopRecordsPanel();
    digitopRecords.setNavigator(() -> navigateTo("digitop"));
    content.add(digitopRecords, "digitoprecords");
    content.add(new RecordsManagementPanel(), "recordsmanagement");
    content.add(new PersonnelManagementPanel(), "personnelmanagement");
    content.add(new ViolationFineManagementPanel(), "violationfine");
    content.add(new AuditLogsPanel(), "auditlogs");

    root.add(content, BorderLayout.CENTER);

    add(root);

    dashboard.setNavigator(this::navigateTo);

    showDashboard();
    startClock(clockLabel);
}

private JButton navButton(String text, String target, Icon icon) {
    NavButton b = new NavButton(text, target, icon);
    b.setAlignmentX(0.0f);
    b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
    b.setPreferredSize(new Dimension(230, 38));
    b.putClientProperty("target", target);
    b.addActionListener(e -> navigateTo(target));
    navButtons.put(target, b);
    return b;
}

/** Maps each navigation target to its icon. */
private Icon iconForTarget(String target) {
    Icons.Kind kind;
    switch (target) {
        case "dashboard": kind = Icons.Kind.DASHBOARD; break;
        case "unifiedviolators": kind = Icons.Kind.APPREHENSION; break;
        case "digitop": kind = Icons.Kind.TOP_PERMIT; break;
        case "digitoprecords": kind = Icons.Kind.DOCUMENT; break;
        case "personnelmanagement": kind = Icons.Kind.PERSONNEL; break;
        case "violationfine": kind = Icons.Kind.FINE; break;
        case "auditlogs": kind = Icons.Kind.ARCHIVE; break;
        case "logout": kind = Icons.Kind.LOGOUT; break;
        default: kind = Icons.Kind.DASHBOARD; break;
    }
    return Icons.get(kind, 18, UiKit.NAVY);
}

    private boolean isAllowed(String target) {
        Session s = Session.getInstance();
        switch (target) {
            case "dashboard": return true;
            case "unifiedviolators": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer();
            case "digitop": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer();
            case "digitoprecords": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer() || s.isRegionalPersonnel();
            case "recordsmanagement": return s.isAdministrator();
            case "personnelmanagement": return s.isAdministrator();
            case "violationfine": return s.isAdministrator();
            case "auditlogs": return s.isAdministrator();
            case "logout": return true;
            default: return true;
        }
    }

    private void showDashboard() {
        navigateTo("dashboard");
    }

    /**
     * Switches the content card and keeps the dark-blue homepage frame in sync.
     * Shared by the sidebar and the dashboard Quick Actions.
     */
    /** Switches the content card. Called by panels and sidebar. */
    public void navigateTo(String target) {
        if (target == null) {
            return;
        }
        Session.getInstance().touch(); // user activity resets the inactivity clock
        if ("logout".equals(target)) {
            int confirm = javax.swing.JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to log out?", "Confirm Logout",
                    javax.swing.JOptionPane.YES_NO_OPTION,
                    javax.swing.JOptionPane.QUESTION_MESSAGE);
            if (confirm != javax.swing.JOptionPane.YES_OPTION) {
                return;
            }
            Session.getInstance().logout();
            new login().setVisible(true);
            dispose();
            return;
        }
        if (!isAllowed(target)) {
            javax.swing.JOptionPane.showMessageDialog(this,
                    "Your role does not have access to this module.",
                    "Access denied", javax.swing.JOptionPane.WARNING_MESSAGE);
            return;
        }
        java.awt.CardLayout cl = (java.awt.CardLayout) content.getLayout();
        cl.show(content, target);
        pageTitle.setText(displayName(target));
        content.setBackground("dashboard".equals(target) ? DASH_BG : GRAY_BG);
        for (java.util.Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(target));
        }
    }

    private void startClock(JLabel label) {
        Timer t = new Timer(1000, e -> {
            LocalDateTime now = LocalDateTime.now();
            label.setText(now.format(DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy  hh:mm:ss a")));
            if (Session.getInstance().isExpired()) {
                ((Timer) e.getSource()).stop();
                javax.swing.JOptionPane.showMessageDialog(MainApp.this,
                    "Session expired due to inactivity ("
                        + Session.getInactivityTimeoutMinutes() + " minutes). Please sign in again.",
                    "Session expired", javax.swing.JOptionPane.INFORMATION_MESSAGE);
                Session.getInstance().logout();
                new login().setVisible(true);
                dispose();
            }
        });
        t.start();
    }

    private String capitalize(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    /** Human-readable page title for the header bar. */
    private String displayName(String target) {
        switch (target) {
            case "digitop":
                return "Digital T.O.P";
            case "dashboard":
                return "Dashboard";
            default:
                return capitalize(target);
        }
    }

    /**
     * Flat sidebar entry: a translucent blue pill for the active page, a faint
     * hover wash otherwise. Custom-painted so it looks identical under Nimbus
     * and the platform look and feels.
     */
    private static class NavButton extends JButton {

        private static final long serialVersionUID = 1L;
        private static final Color IDLE_TEXT = new Color(203, 218, 236);

        private final String target;
        private boolean hovering;
        private boolean active;

        NavButton(String text, String target, Icon icon) {
            super(text, icon);
            this.target = target;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setForeground(IDLE_TEXT);
            setFont(FONT_BASE);
            setHorizontalAlignment(SwingConstants.LEFT);
            setHorizontalTextPosition(SwingConstants.RIGHT);
            setIconTextGap(10);
            setBorder(new EmptyBorder(8, 16, 8, 16));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hovering = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hovering = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            setFont(active ? FONT_BOLD : FONT_BASE);
            setForeground(active ? WHITE : IDLE_TEXT);
            repaint();
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (active) {
                g2.setColor(new Color(30, 64, 175, 95));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
                g2.setColor(new Color(59, 130, 246));
                g2.fillRoundRect(0, 9, 3, h - 18, 3, 3);
            } else if (hovering) {
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}


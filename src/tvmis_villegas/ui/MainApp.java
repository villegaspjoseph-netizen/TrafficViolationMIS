package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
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
import javax.swing.border.LineBorder;
import javax.swing.JSeparator;
import java.awt.Cursor;
import java.awt.FlowLayout;
import tvmis_villegas.model.Session;
import tvmis_villegas.login;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.images.Images;
import tvmis_villegas.ui.Icons;

/**
 * Main application shell — restyled to match the HTML reference design.
 *
 * <ul>
 *   <li>Dark navy sidebar ({@code #0B192C}) with personnel card, role-gated nav
 *       buttons with icons, and sign-out at the bottom.</li>
 *   <li>Sticky top header with breadcrumb, page title, assigned office badge,
 *       and 30-minute session inactivity timer.</li>
 *   <li>Card-based content area on slate-100 background.</li>
 * </ul>
 *
 * <p>Constraint: {@link login.java} and {@link SignUp.java} backgrounds are
 * intentionally left unchanged per user request.</p>
 */
public class MainApp extends JFrame {

    private static final long serialVersionUID = 1L;

    private JPanel content;
    private JLabel clockLabel;
    private JLabel pageTitle;
    private JLabel breadcrumbLabel;
    private AuditLogsPanel auditLogsPanel;
    private ViolationsPanel violationsPanel;
    private final Map<String, NavButton> navButtons = new java.util.HashMap<>();

    // Sidebar colors per professional navy theme spec
    private static final Color SIDEBAR_BG      = new Color(11, 27, 43);   // #0B1B2B deep navy
    private static final Color SIDEBAR_BORDER  = new Color(36, 56, 75);   // #24384B divider
    private static final Color NAV_TEXT        = new Color(241, 245, 249);// #F1F5F9 main text
    private static final Color NAV_TEXT_MUTED  = new Color(148, 163, 184);// #94A3B8 secondary text
    private static final Color NAV_ACTIVE_BG   = new Color(22, 78, 154);  // #164E9A active navigation
    private static final Color NAV_ACTIVE_IND  = new Color(96, 165, 250); // #60A5FA active indicator
    private static final Color NAV_HOVER_BG    = new Color(15, 35, 66);   // subtle hover navy

    private static final Color SLATE_100 = UiKit.SLATE_100;   // #F1F5F9 page bg
    private static final Color SLATE_200 = UiKit.SLATE_200;   // #E2E8F0 borders
    private static final Color SLATE_900 = UiKit.SLATE_900;   // #1E293B heading text
    private static final Color WHITE     = UiKit.WHITE;

    private static final Font FONT_BASE = UiKit.lato(Font.PLAIN, 13f);
    private static final Font FONT_BOLD = UiKit.lato(Font.BOLD, 13f);
    private static final Font FONT_SMALL = UiKit.lato(Font.PLAIN, 11f);
    private static final Font FONT_SMALL_B = UiKit.lato(Font.BOLD, 11f);
    private static final Font FONT_TITLE = UiKit.lato(Font.BOLD, 15f);

    public MainApp() {
        setTitle("TVMIS - Traffic Violation Management Information System");
        setSize(1250, 800);
        setMinimumSize(new Dimension(1120, 720));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Bootstrap the service layer once
        ServiceFactory.init();

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(SLATE_100);

        // ============ SIDEBAR (compact three-section layout) ============
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(260, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, SIDEBAR_BORDER));

        // ---- A. TOP: Compact Branding (~110px) ----
        JPanel brandBar = new JPanel(new BorderLayout(10, 0));
        brandBar.setBackground(SIDEBAR_BG);
        brandBar.setBorder(new EmptyBorder(12, 14, 12, 14));
        brandBar.setAlignmentX(0.0f);
        brandBar.setPreferredSize(new Dimension(0, 110));
        brandBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        JLabel brandIcon = new JLabel(ltoBadge(32));
        brandIcon.setAlignmentY(Component.CENTER_ALIGNMENT);

        JPanel brandText = new JPanel();
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.setOpaque(false);
        brandText.setAlignmentY(Component.CENTER_ALIGNMENT);
        JLabel sysName = new JLabel("TVMIS XI");
        sysName.setFont(UiKit.lato(Font.BOLD, 16f));
        sysName.setForeground(NAV_TEXT);
        sysName.setAlignmentX(0.0f);
        JLabel sysSub = new JLabel("Region XI Enforcement");
        sysSub.setFont(UiKit.lato(Font.PLAIN, 10f));
        sysSub.setForeground(NAV_TEXT_MUTED);
        sysSub.setAlignmentX(0.0f);
        brandText.add(sysName);
        brandText.add(Box.createRigidArea(new Dimension(0, 2)));
        brandText.add(sysSub);

        brandBar.add(brandIcon, BorderLayout.WEST);
        brandBar.add(brandText, BorderLayout.CENTER);
        sidebar.add(brandBar);

        // Divider below branding
        JSeparator divider1 = new JSeparator();
        divider1.setBackground(SIDEBAR_BORDER);
        divider1.setForeground(SIDEBAR_BORDER);
        divider1.setAlignmentX(0.0f);
        sidebar.add(divider1);
        sidebar.add(Box.createRigidArea(new Dimension(0, 8)));

        // ---- B. MIDDLE: Navigation Menu ----
        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);
        navList.setBorder(new EmptyBorder(0, 8, 0, 8));
        navList.setAlignmentX(0.0f);

        Object[][] navItems = {
            {"Dashboard", "dashboard"},
            {"Personnel Administration", "personneladmin"},
            {"Traffic Apprehension", "unifiedviolators"},
            {"Violation Records", "violationrecords"},
            {"Digital T.O.P. Generation", "digitop"},
            {"Digital T.O.P. Records", "digitoprecords"},
            {"Violation & Fine Management", "violationfine"},
            {"Audit Logs", "auditlogs"},
        };

        for (Object[] item : navItems) {
            String label = (String) item[0];
            String target = (String) item[1];

            if (!isAllowed(target)) continue;

            Icon navIcon = Icons.get(iconKindFor(target), 16, NAV_TEXT_MUTED);
            JButton btn = navButton(label, target, navIcon);
            btn.setAlignmentX(0.0f);
            btn.setPreferredSize(new Dimension(0, 44));
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            navList.add(btn);
            navList.add(Box.createRigidArea(new Dimension(0, 4)));
        }

        javax.swing.JScrollPane navScroll = new javax.swing.JScrollPane(navList);
        navScroll.setUI(new javax.swing.plaf.basic.BasicScrollPaneUI());
        navScroll.setBorder(null);
        navScroll.setViewportBorder(null);
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        navScroll.setAlignmentX(0.0f);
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

        // Push profile section to bottom
        sidebar.add(Box.createGlue());

        // Divider above bottom section
        JSeparator divider2 = new JSeparator();
        divider2.setBackground(SIDEBAR_BORDER);
        divider2.setForeground(SIDEBAR_BORDER);
        divider2.setAlignmentX(0.0f);
        sidebar.add(divider2);
        sidebar.add(Box.createRigidArea(new Dimension(0, 8)));

        // ---- C. BOTTOM: Compact Personnel Profile + Sign Out (~90px) ----
        JPanel profileCard = new JPanel(new BorderLayout(10, 0));
        profileCard.setBackground(SIDEBAR_BG);
        profileCard.setBorder(new EmptyBorder(10, 14, 10, 14));
        profileCard.setAlignmentX(0.0f);
        profileCard.setPreferredSize(new Dimension(0, 90));
        profileCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        JLabel avatar = new JLabel();
        avatar.setFont(UiKit.lato(Font.BOLD, 14f));
        avatar.setForeground(WHITE);
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        avatar.setVerticalAlignment(SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(44, 44));
        avatar.setMinimumSize(new Dimension(44, 44));
        avatar.setMaximumSize(new Dimension(44, 44));
        avatar.setOpaque(true);
        avatar.setBackground(NAV_ACTIVE_BG);
        avatar.setBorder(BorderFactory.createLineBorder(NAV_ACTIVE_IND, 2));
        String initials = initials(Session.getInstance().getFullName());
        avatar.setText(initials);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        info.setAlignmentY(Component.CENTER_ALIGNMENT);

        JLabel userName = new JLabel(Session.getInstance().getFullName());
        userName.setFont(UiKit.lato(Font.BOLD, 12f));
        userName.setForeground(NAV_TEXT);
        userName.setAlignmentX(0.0f);

        JLabel userRole = new JLabel(Session.getInstance().getRoleName());
        userRole.setFont(UiKit.lato(Font.PLAIN, 10f));
        userRole.setForeground(NAV_TEXT_MUTED);
        userRole.setAlignmentX(0.0f);

        JLabel personnelId = new JLabel("ID: " + Session.getInstance().getPersonnelId());
        personnelId.setFont(UiKit.lato(Font.PLAIN, 10f));
        personnelId.setForeground(NAV_TEXT_MUTED);
        personnelId.setAlignmentX(0.0f);
        personnelId.setBorder(new EmptyBorder(2, 0, 0, 0));

        info.add(userName);
        info.add(Box.createRigidArea(new Dimension(0, 1)));
        info.add(userRole);
        info.add(Box.createRigidArea(new Dimension(0, 1)));
        info.add(personnelId);

        profileCard.add(avatar, BorderLayout.WEST);
        profileCard.add(info, BorderLayout.CENTER);

        sidebar.add(profileCard);
        sidebar.add(Box.createRigidArea(new Dimension(0, 8)));

        // Sign out button (~44px)
        JButton btnLogout = new JButton("Sign out", Icons.get(Icons.Kind.LOGOUT, 16, NAV_TEXT_MUTED));
        btnLogout.setBackground(SIDEBAR_BG);
        btnLogout.setForeground(NAV_TEXT);
        btnLogout.setFont(UiKit.lato(Font.PLAIN, 12f));
        btnLogout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnLogout.setBorderPainted(false);
        btnLogout.setFocusPainted(false);
        btnLogout.setHorizontalAlignment(SwingConstants.LEFT);
        btnLogout.setHorizontalTextPosition(SwingConstants.RIGHT);
        btnLogout.setIconTextGap(8);
        btnLogout.setBorder(new EmptyBorder(8, 14, 8, 14));
        btnLogout.setAlignmentX(0.0f);
        btnLogout.setPreferredSize(new Dimension(0, 44));
        btnLogout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btnLogout.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btnLogout.setBackground(NAV_HOVER_BG);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                btnLogout.setBackground(SIDEBAR_BG);
            }
        });
        btnLogout.addActionListener(e -> navigateTo("logout"));
        sidebar.add(btnLogout);

        sidebar.add(Box.createRigidArea(new Dimension(0, 12)));
        root.add(sidebar, BorderLayout.WEST);

        // ============ TOP HEADER — two organized rows ============
        // Row 1: system branding. Row 2: current page title + office + live clock.
        JPanel hero = new JPanel(new BorderLayout(0, 0));
        hero.setBackground(WHITE);
        hero.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, SLATE_200),
            new EmptyBorder(12, 16, 12, 16)));

        // ROW 1 — SYSTEM BRANDING: LTO logo + government branding
        JPanel row1 = new JPanel(new BorderLayout(16, 0));
        row1.setOpaque(false);
        row1.setBorder(new EmptyBorder(0, 0, 8, 0));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(ltoBadge(44)));

        JPanel brandTextCol = new JPanel();
        brandTextCol.setLayout(new BoxLayout(brandTextCol, BoxLayout.Y_AXIS));
        brandTextCol.setOpaque(false);
        brandTextCol.add(UiKit.label("Republic of the Philippines"));
        brandTextCol.add(Box.createRigidArea(new Dimension(0, 2)));
        brandTextCol.add(UiKit.label("Land Transportation Office"));
        brandTextCol.add(Box.createRigidArea(new Dimension(0, 6)));
        JLabel portal = new JLabel("TVMIS Official Portal");
        portal.setFont(UiKit.lato(Font.BOLD, 16f));
        portal.setForeground(UiKit.SLATE_900);
        brandTextCol.add(portal);

        brand.add(brandTextCol);
        row1.add(brand, BorderLayout.WEST);

        // ROW 2 — CURRENT PAGE INFORMATION: title left, office badge + clock right
        JPanel row2 = new JPanel(new BorderLayout(16, 0));
        row2.setOpaque(false);

        // Page title column
        JPanel titleCol = new JPanel();
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));
        titleCol.setOpaque(false);
        pageTitle = new JLabel();
        pageTitle.setFont(FONT_TITLE);
        pageTitle.setForeground(SLATE_900);
        titleCol.add(pageTitle);
        titleCol.add(Box.createRigidArea(new Dimension(0, 4)));
        breadcrumbLabel = new JLabel("Dashboard");
        breadcrumbLabel.setFont(UiKit.lato(Font.BOLD, 11f));
        breadcrumbLabel.setForeground(new Color(100, 116, 139));
        breadcrumbLabel.setBorder(new EmptyBorder(0, 0, 2, 0));
        titleCol.add(breadcrumbLabel);

        row2.add(titleCol, BorderLayout.WEST);

        // Right: office badge + live date/time
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        JLabel officeBadge = new JLabel("LTO Region XI — Davao District Office");
        officeBadge.setFont(UiKit.lato(Font.PLAIN, 10f));
        officeBadge.setForeground(new Color(51, 65, 85));
        officeBadge.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(SLATE_200, 1),
            new EmptyBorder(4, 10, 4, 10)));
        officeBadge.setOpaque(true);
        officeBadge.setBackground(new Color(248, 250, 252));

        clockLabel = new JLabel();
        clockLabel.setFont(UiKit.lato(Font.BOLD, 10f));
        clockLabel.setForeground(new Color(180, 83, 9));
        clockLabel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(254, 243, 199), 1),
            new EmptyBorder(4, 10, 4, 10)));
        clockLabel.setOpaque(true);
        clockLabel.setBackground(new Color(254, 243, 199));

        right.add(officeBadge);
        right.add(clockLabel);
        row2.add(right, BorderLayout.EAST);

        hero.add(row1, BorderLayout.NORTH);
        hero.add(row2, BorderLayout.SOUTH);

        root.add(hero, BorderLayout.NORTH);

        // ============ CONTENT (HTML: flex-1 p-4 sm:p-7 max-w-[1440px] w-full mx-auto) ============
        content = new JPanel(new java.awt.CardLayout());
        content.setBackground(SLATE_100);
        content.setBorder(new EmptyBorder(12, 12, 12, 12));

        DashboardPanel dashboard = new DashboardPanel();
        content.add(dashboard, "dashboard");
        ApprehensionManagementPanel apprehensionPanel = new ApprehensionManagementPanel();
        DigitalTopPanel digitopPanel = new DigitalTopPanel();
        apprehensionPanel.setDigitalTopPanel(digitopPanel);
        content.add(apprehensionPanel, "unifiedviolators");
        content.add(digitopPanel, "digitop");
        DigitalTopRecordsPanel digitopRecords = new DigitalTopRecordsPanel();
        digitopRecords.setNavigator(() -> navigateTo("digitop"));
        content.add(digitopRecords, "digitoprecords");

        // Wire T.O.P. generation to refresh the records table
        digitopPanel.setOnTopGenerated(() -> digitopRecords.loadTable());
        content.add(new RecordsManagementPanel(), "recordsmanagement");
        content.add(new PersonnelAdminPanel(), "personneladmin");
        content.add(new ViolationFineManagementPanel(), "violationfine");
        violationsPanel = new ViolationsPanel();
        content.add(violationsPanel, "violationrecords");
        auditLogsPanel = new AuditLogsPanel();
        content.add(auditLogsPanel, "auditlogs");

        root.add(content, BorderLayout.CENTER);

        add(root);

        dashboard.setNavigator(this::navigateTo);

        showDashboard();
        startClock(clockLabel);
    }

    private String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) {
            sb.append(parts[i].charAt(0));
        }
        return sb.toString().toUpperCase();
    }

    private JButton navButton(String text, String target, Icon icon) {
        NavButton b = new NavButton(text, target, icon);
        b.setAlignmentX(0.0f);
        b.putClientProperty("target", target);
        b.addActionListener(e -> navigateTo(target));
        navButtons.put(target, b);
        return b;
    }

    private Icons.Kind iconKindFor(String target) {
        switch (target) {
            case "dashboard": return Icons.Kind.DASHBOARD;
            case "unifiedviolators": return Icons.Kind.APPREHENSION;
            case "digitop": return Icons.Kind.TOP_PERMIT;
            case "digitoprecords": return Icons.Kind.DOCUMENT;
            case "personneladmin": return Icons.Kind.PERSONNEL;
            case "violationfine": return Icons.Kind.FINE;
            case "violationrecords": return Icons.Kind.DOCUMENT;
            case "auditlogs": return Icons.Kind.ARCHIVE;
            default: return Icons.Kind.DASHBOARD;
        }
    }

    private boolean isAllowed(String target) {
        Session s = Session.getInstance();
        switch (target) {
            case "dashboard": return true;
            case "unifiedviolators": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer();
            case "digitop": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer();
            case "digitoprecords": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer() || s.isRegionalPersonnel();
            case "recordsmanagement": return s.isAdministrator();
            case "personneladmin": return s.isAdministrator();
            case "violationfine": return s.isAdministrator();
            case "violationrecords": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer();
            case "auditlogs": return s.isAdministrator();
            case "logout": return true;
            default: return true;
        }
    }

    private void showDashboard() {
        navigateTo("dashboard");
    }

    /** Switches the content card and updates the header breadcrumb/title. */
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
        if ("auditlogs".equals(target)) {
            auditLogsPanel.refresh(); // reload logs for the active admin
        }
        pageTitle.setText(displayName(target));
        breadcrumbLabel.setText(breadcrumbName(target));
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            UiKit.setSidebarActive(entry.getValue(), entry.getKey().equals(target));
        }
    }

    private String breadcrumbName(String target) {
        switch (target) {
            case "dashboard": return "Dashboard";
            case "unifiedviolators": return "Traffic Apprehension";
            case "digitop": return "Digital T.O.P. Generation";
            case "digitoprecords": return "Digital T.O.P. Records";
            case "personneladmin": return "Personnel Administration";
            case "violationfine": return "Violation & Fine Schedule";
            case "violationrecords": return "Violation Records";
            case "auditlogs": return "Audit Logs";
            default: return target;
        }
    }

    private String displayName(String target) {
        switch (target) {
            case "digitop": return "Official Digital T.O.P. Generator";
            case "dashboard": return "Executive Overview & Activity";
            case "unifiedviolators": return "Traffic Apprehension Management";
            case "digitoprecords": return "Issued Digital T.O.P. Registry";
            case "personneladmin": return "Personnel Administration — LTO Region XI";
            case "violationfine": return "Violation Types & Fine Schedule";
            case "violationrecords": return "Violation Records — LTO Region XI";
            case "auditlogs": return "System Security & Activity Audit Trail";
            default: return capitalize(target);
        }
    }

    private void startClock(JLabel label) {
        Timer t = new Timer(1000, e -> {
            LocalDateTime now = LocalDateTime.now();
            label.setText(now.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy | hh:mm a")));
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

    /**
     * Sidebar navigation button — professional LTO-inspired design.
     * Active state: bg #164E9A with light blue left indicator, soft white text.
     * Hover: slightly lighter navy background.
     */
    private static class NavButton extends JButton {

        private static final long serialVersionUID = 1L;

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
            setForeground(NAV_TEXT_MUTED);
            setFont(FONT_BASE);
            setHorizontalAlignment(SwingConstants.LEFT);
            setHorizontalTextPosition(SwingConstants.RIGHT);
            setIconTextGap(8);
            setBorder(new EmptyBorder(10, 12, 10, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    if (!active) {
                        hovering = true;
                        repaint();
                    }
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
            setForeground(active ? NAV_TEXT : NAV_TEXT_MUTED);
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
                g2.setColor(NAV_ACTIVE_BG);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
                g2.setColor(NAV_ACTIVE_IND);
                g2.fillRoundRect(0, 6, 4, h - 12, 4, 4);
            } else if (hovering) {
                g2.setColor(NAV_HOVER_BG);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static JButton zeroButton() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        return b;
    }

    /**
     * Badge used by the header branding — loads the official TVMIS badge from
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

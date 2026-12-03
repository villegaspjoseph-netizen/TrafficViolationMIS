package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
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
import java.awt.FlowLayout;
import tvmis_villegas.model.Session;
import tvmis_villegas.login;
import tvmis_villegas.service.ServiceFactory;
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
    private final Map<String, NavButton> navButtons = new java.util.HashMap<>();

    // HTML reference palette
    private static final Color NAVY_900  = UiKit.NAVY_900;   // #0B192C sidebar bg
    private static final Color NAVY_850  = UiKit.NAVY_850;   // #0F2342 sidebar border
    private static final Color SLATE_100 = UiKit.SLATE_100;   // #F1F5F9 page bg
    private static final Color SLATE_200 = UiKit.SLATE_200;   // #E2E8F0 borders
    private static final Color SLATE_400 = UiKit.SLATE_400;   // #94A3B8 nav idle text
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

        // ============ SIDEBAR (HTML: bg-navy-900 border-r border-slate-800 text-slate-300) ============
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(NAVY_900);
        sidebar.setPreferredSize(new Dimension(272, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, NAVY_850));

        // ---- Brand header (HTML: LTO badge + TVMIS XI) ----
        JPanel brandBar = new JPanel(new BorderLayout(10, 0));
        brandBar.setBackground(NAVY_900);
        brandBar.setBorder(new EmptyBorder(12, 16, 12, 16));
        brandBar.setAlignmentX(0.0f);

        JLabel brandIcon = new JLabel(DashboardPanel.ltoBadge(40));
        JLabel brandText = new JLabel("<html><div style='font-weight:bold;font-size:14px;color:#ffffff;line-height:1.2'>TVMIS <span style='color:#60a5fa'>XI</span></div><div style='font-size:10px;color:#94a3b8;margin-top:1px'>Region XI Enforcement</div></html>");
        brandText.setAlignmentX(0.0f);
        brandBar.add(brandIcon, BorderLayout.WEST);
        brandBar.add(brandText, BorderLayout.CENTER);
        sidebar.add(brandBar);

        sidebar.add(Box.createRigidArea(new Dimension(0, 12)));

        // ---- Logged-in personnel card (HTML: p-4 bg-navy-850/90 rounded-2xl border border-slate-700/60) ----
        JPanel personnelCard = new JPanel(new BorderLayout(8, 0));
        personnelCard.setBackground(new Color(15, 35, 66, 200));
        personnelCard.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(148, 163, 184, 120), 1),
            new EmptyBorder(10, 12, 10, 12)));
        personnelCard.setAlignmentX(0.0f);
        personnelCard.setMaximumSize(new Dimension(240, 96));

        JLabel avatar = new JLabel();
        avatar.setFont(UiKit.lato(Font.BOLD, 14f));
        avatar.setForeground(new Color(191, 223, 255));
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        avatar.setVerticalAlignment(SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(30, 30));
        avatar.setMinimumSize(new Dimension(30, 30));
        avatar.setMaximumSize(new Dimension(30, 30));
        avatar.setOpaque(true);
        avatar.setBackground(new Color(0, 56, 168, 120));
        avatar.setBorder(BorderFactory.createLineBorder(new Color(96, 165, 250, 160), 1));
        String initials = initials(Session.getInstance().getFullName());
        avatar.setText(initials);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel userName = new JLabel(Session.getInstance().getFullName());
        userName.setFont(UiKit.lato(Font.BOLD, 12f));
        userName.setForeground(WHITE);
        userName.setAlignmentX(0.0f);

        JLabel userRole = new JLabel(Session.getInstance().getRoleName());
        userRole.setFont(UiKit.lato(Font.BOLD, 9f));
        userRole.setForeground(new Color(96, 165, 250));
        userRole.setBorder(new EmptyBorder(2, 6, 2, 6));
        userRole.setOpaque(true);
        userRole.setBackground(new Color(0, 56, 168, 60));
        userRole.setAlignmentX(0.0f);

        info.add(userName);
        info.add(Box.createRigidArea(new Dimension(0, 2)));
        info.add(userRole);

        JLabel personnelId = new JLabel("ID: " + Session.getInstance().getPersonnelId());
        personnelId.setFont(UiKit.lato(Font.PLAIN, 9f));
        personnelId.setForeground(new Color(148, 163, 184));
        personnelId.setAlignmentX(0.0f);
        personnelId.setBorder(new EmptyBorder(6, 0, 0, 0));

        personnelCard.add(avatar, BorderLayout.WEST);
        JPanel personnelRight = new JPanel(new BorderLayout(0, 2));
        personnelRight.setOpaque(false);
        personnelRight.add(info, BorderLayout.NORTH);
        personnelRight.add(personnelId, BorderLayout.SOUTH);
        personnelCard.add(personnelRight, BorderLayout.CENTER);

        sidebar.add(personnelCard);
        sidebar.add(Box.createRigidArea(new Dimension(0, 12)));

        // ---- Role-gated navigation (HTML: nav-btn with icons, active = bg-blue-600 text-white) ----
        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);
        navList.setBorder(new EmptyBorder(0, 4, 0, 4));
        navList.setAlignmentX(0.0f);

        Object[][] navItems = {
            {"Dashboard", "dashboard"},
            {"Traffic Apprehension", "unifiedviolators"},
            {"Digital T.O.P. Generation", "digitop"},
            {"Digital T.O.P. Records", "digitoprecords"},
            {"Personnel Management", "personnelmanagement"},
            {"Violation & Fine Management", "violationfine"},
            {"Audit Logs", "auditlogs"},
        };

        for (Object[] item : navItems) {
            String label = (String) item[0];
            String target = (String) item[1];

            if (!isAllowed(target)) continue;

            Icon navIcon = Icons.get(iconKindFor(target), 16, UiKit.SLATE_400);
            JButton btn = navButton(label, target, navIcon);
            btn.setAlignmentX(0.0f);
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            navList.add(btn);
            navList.add(Box.createRigidArea(new Dimension(0, 2)));
        }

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

        // ---- Bottom: sign-out (HTML: logout button at bottom) ----
        sidebar.add(Box.createRigidArea(new Dimension(0, 20)));
        JButton btnLogout = UiKit.sidebarButton("Sign out", Icons.get(Icons.Kind.LOGOUT, 16, UiKit.SLATE_400));
        btnLogout.setAlignmentX(0.0f);
        btnLogout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btnLogout.addActionListener(e -> navigateTo("logout"));
        sidebar.add(btnLogout);

        sidebar.add(Box.createGlue());
        root.add(sidebar, BorderLayout.WEST);

        // ============ HERO STRIP — dashboard-style brand + title (top) ============
        // Sidebar logo + TVMIS branding moved here, following the DashboardPanel hero.
        JPanel hero = new JPanel(new BorderLayout(16, 0));
        hero.setBackground(WHITE);
        hero.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, SLATE_200),
            new EmptyBorder(10, 16, 10, 16)));

        // Brand (west): LTO badge + agency / portal text
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(DashboardPanel.ltoBadge(44)));

        JPanel brandTextCol = new JPanel();
        brandTextCol.setLayout(new BoxLayout(brandTextCol, BoxLayout.Y_AXIS));
        brandTextCol.setOpaque(false);
        brandTextCol.add(UiKit.label("Republic of the Philippines"));
        brandTextCol.add(UiKit.label("Land Transportation Office"));
        brandTextCol.add(Box.createRigidArea(new Dimension(0, 4)));
        JLabel portal = new JLabel("TVMIS Official Portal");
        portal.setFont(UiKit.F_TITLE);
        portal.setForeground(UiKit.SLATE_900);
        brandTextCol.add(portal);

        brand.add(brandTextCol);

        // Title column (center): page title + breadcrumb subtitle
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

        hero.add(brand, BorderLayout.WEST);
        hero.add(titleCol, BorderLayout.CENTER);

        // Right: office badge + clock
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
        hero.add(right, BorderLayout.EAST);

        root.add(hero, BorderLayout.NORTH);

        // ============ CONTENT (HTML: flex-1 p-4 sm:p-7 max-w-[1440px] w-full mx-auto) ============
        content = new JPanel(new java.awt.CardLayout());
        content.setBackground(SLATE_100);
        content.setBorder(new EmptyBorder(12, 12, 12, 12));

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
            case "personnelmanagement": return Icons.Kind.PERSONNEL;
            case "violationfine": return Icons.Kind.FINE;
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
            case "personnelmanagement": return "Personnel Management";
            case "violationfine": return "Violation & Fine Schedule";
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
            case "personnelmanagement": return "LTO Region XI Authorized Personnel";
            case "violationfine": return "Violation Types & Fine Schedule";
            case "auditlogs": return "System Security & Activity Audit Trail";
            default: return capitalize(target);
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

    /**
     * Sidebar navigation button — HTML: nav-btn w-full flex items-center gap-3
     * px-3.5 py-2.5 rounded-xl text-sm font-medium transition.
     * Active state: bg-blue-600 text-white shadow-md.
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
            setForeground(UiKit.SLATE_400);
            setFont(FONT_BASE);
            setHorizontalAlignment(SwingConstants.LEFT);
            setHorizontalTextPosition(SwingConstants.RIGHT);
            setIconTextGap(8);
            setBorder(new EmptyBorder(8, 12, 8, 12));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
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
            setForeground(active ? WHITE : UiKit.SLATE_400);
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
                g2.setColor(new Color(0, 56, 168, 160));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
                g2.setColor(new Color(0, 56, 168));
                g2.fillRoundRect(0, 6, 3, h - 12, 3, 3);
            } else if (hovering) {
                g2.setColor(new Color(255, 255, 255, 8));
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
}

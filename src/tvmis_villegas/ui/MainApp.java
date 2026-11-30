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
import javax.swing.border.EmptyBorder;
import tvmis_villegas.model.Session;
import tvmis_villegas.login;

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

    private static final Color NAVY = new Color(14, 42, 71);
    private static final Color NAVY_DARK = new Color(9, 28, 48);
    private static final Color SLATE = new Color(15, 23, 42);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color ROYAL_HOVER = new Color(29, 78, 216);
    private static final Color WHITE = Color.WHITE;
    private static final Color OFFICIAL_PAPER = Color.WHITE;
    private static final Color GRAY_BG = new Color(240, 243, 248);
    private static final Color GRAY_LINE = new Color(222, 226, 232);
    private static final Color TEXT_DARK = new Color(31, 41, 55);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color GREEN = new Color(16, 185, 129);
    private static final Color RED = new Color(239, 68, 68);
    private static final Color AMBER = new Color(245, 158, 11);

    private static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 20);
    private static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_SMALL_B = new Font("Segoe UI", Font.BOLD, 12);

    public MainApp() {
        setTitle("TVMIS - Traffic Violation Management Information System");
        setSize(1250, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(GRAY_BG);

        // ============ SIDEBAR ============
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(250, 0));
        sidebar.setBorder(new EmptyBorder(16, 12, 16, 12));

        JLabel appTitle = new JLabel("TVMIS");
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        appTitle.setForeground(WHITE);
        appTitle.setAlignmentX(0.5f);
        sidebar.add(appTitle);
        sidebar.add(Box.createRigidArea(new Dimension(0, 6)));
        JLabel appSub = new JLabel("LTO Violation System");
        appSub.setFont(FONT_SMALL);
        appSub.setForeground(new Color(165, 180, 200));
        appSub.setAlignmentX(0.5f);
        sidebar.add(appSub);
        sidebar.add(Box.createRigidArea(new Dimension(0, 26)));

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

        sidebar.add(Box.createRigidArea(new Dimension(0, 24)));

        Object[][] navItems = {
            {"Dashboard", "dashboard"},
            {"Digital T.O.P", "digitop"},
            {"Violators", "violators"},
            {"Vehicles", "vehicles"},
            {"Violations", "violations"},
            {"Payments", "payments"},
            {"Records", "records"},
            {"Archives", "archives"},
            {"Personnel", "personnel"},
            {"Reports", "reports"},
            {"Settings", "settings"},
            {"Logout", "logout"},
        };

        for (Object[] item : navItems) {
            String label = (String) item[0];
            String target = (String) item[1];

            if (!isAllowed(target)) continue;

            JButton btn = navButton(label, target);
            sidebar.add(btn);
            sidebar.add(Box.createRigidArea(new Dimension(0, 6)));
        }

        root.add(sidebar, BorderLayout.WEST);

        // ============ HEADER (top TVMIS toolbar) ============
        JPanel top = new JPanel(new BorderLayout(12, 8));
        top.setBackground(SLATE);
        top.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel brand = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 0));
        brand.setBackground(SLATE);
        JLabel tvmisMark = new JLabel("TVMIS");
        tvmisMark.setFont(new Font("Segoe UI", Font.BOLD, 18));
        tvmisMark.setForeground(WHITE);
        brand.add(tvmisMark);

        pageTitle = new JLabel("Dashboard");
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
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

        content.add(new DashboardPanel(), "dashboard");
        content.add(new DigitalTopPanel(), "digitop");
        content.add(new ViolatorsPanel(), "violators");
        content.add(new VehiclePanel(), "vehicles");
        content.add(new ViolationsPanel(), "violations");
        content.add(new PaymentsPanel(), "payments");
        content.add(new RecordsPanel(), "records");
        content.add(new ArchivesPanel(), "archives");
        content.add(new PersonnelPanel(), "personnel");
        content.add(new ReportsPanel(), "reports");
        content.add(new SettingsPanel(), "settings");

        root.add(content, BorderLayout.CENTER);

        add(root);

        for (int i = 0; i < sidebar.getComponentCount(); i++) {
            if (sidebar.getComponent(i) instanceof JButton) {
                JButton btn = (JButton) sidebar.getComponent(i);
                btn.addActionListener(e -> {
                    String target = (String) btn.getClientProperty("target");
                    if ("logout".equals(target)) {
                        Session.getInstance().logout();
                        new login().setVisible(true);
                        dispose();
                        return;
                    }
                    java.awt.CardLayout cl = (java.awt.CardLayout) content.getLayout();
                    cl.show(content, target);
                    pageTitle.setText(capitalize(target));
                });
            }
        }

        showDashboard();
        startClock(clockLabel);
    }

    private JButton navButton(String text, String target) {
        JButton b = new JButton(text);
        b.setAlignmentX(0.5f);
        b.setMaximumSize(new Dimension(220, 40));
        b.setPreferredSize(new Dimension(220, 40));
        b.setFont(FONT_BASE);
        b.setForeground(WHITE);
        b.setBackground(NAVY);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setHorizontalAlignment(SwingConstants.LEFT);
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

    private boolean isAllowed(String target) {
        Session s = Session.getInstance();
        switch (target) {
            case "dashboard": return true;
            case "digitop": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer() || s.isPoliceDeputizedAgent();
            case "violators": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer() || s.isPoliceDeputizedAgent();
            case "vehicles":  return s.isAdministrator() || s.isFieldOfficer();
            case "violations": return s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer() || s.isPoliceDeputizedAgent();
            case "payments": return s.isAdministrator() || s.isFieldOfficer();
            case "records": return true;
            case "archives": return s.isAdministrator();
            case "personnel": return s.isAdministrator();
            case "reports": return s.isAdministrator();
            case "settings": return s.isAdministrator();
            case "logout": return true;
            default: return true;
        }
    }

    private void showDashboard() {
        java.awt.CardLayout cl = (java.awt.CardLayout) content.getLayout();
        cl.show(content, "dashboard");
    }

    private void startClock(JLabel label) {
        Timer t = new Timer(1000, e -> {
            LocalDateTime now = LocalDateTime.now();
            label.setText(now.format(DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy  hh:mm:ss a")));
        });
        t.start();
    }

    private String capitalize(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}

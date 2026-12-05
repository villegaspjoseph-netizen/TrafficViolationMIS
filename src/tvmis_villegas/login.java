package tvmis_villegas;

import tvmis_villegas.images.Images;
import tvmis_villegas.ui.MainApp;
import tvmis_villegas.ui.UiKit;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.Random;

/**
 * TVMIS portal authentication screen.
 *
 * The design is a full-bleed night checkpoint scene with an official LTO header,
 * a dark title band, and a translucent form card on the left. If you want to use
 * a real photograph as the backdrop, drop it at:
 *
 *     src/tvmis_villegas/resources/login_bg.jpg
 *
 * (or .png). The form falls back to a painted night-checkpoint scene when no
 * photo is present.
 *
 * @author Dell
 */
public class login extends javax.swing.JFrame {

    private static final long serialVersionUID = 1L;

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(login.class.getName());

    private javax.swing.JComboBox<String> jComboBox1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JPasswordField jPasswordField1;
    private javax.swing.JButton jButton2;
    private javax.swing.JLabel jLabel16;

    private static final int W = 900;
    private static final int H = 800;

    private static final Color CREAM = new Color(242, 227, 196);
    private static final Color MUTED = new Color(198, 210, 223);
    private static final Color FIELD_BG = new Color(30, 38, 49, 215);
    private static final Color FIELD_LINE = new Color(255, 255, 255, 48);
    private static final Color FOCUS_LINE = new Color(110, 165, 255, 205);
    private static final Color LINK = new Color(226, 235, 245);

    // Typography — Lato via UiKit, matching the rest of the app. The dark
    // checkpoint scene stays as the product's entry identity.
    private static final Font F_LABEL = UiKit.lato(Font.BOLD, 16f);
    private static final Font F_INPUT = UiKit.lato(Font.PLAIN, 15f);
    private static final Font F_HEAD = UiKit.lato(Font.BOLD, 28f);

    /**
     * Creates new form login.
     */
    public login() {
        initComponents();
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("TVMIS - Login");
        setIconImage(makeWindowIcon());
        setResizable(false);

        LoginBackground background = new LoginBackground();
        background.setLayout(null);
        background.setPreferredSize(new Dimension(W, H));
        setContentPane(background);

        // ================= OFFICIAL HEADER =================
        background.add(label("Republic of The Philippines",
                UiKit.lato(Font.BOLD, 17f), Color.WHITE, 94, 21, 430, 24));
        background.add(label("Land Transportation Office",
                UiKit.lato(Font.ITALIC, 14f), new Color(224, 232, 240), 94, 45, 430, 22));

        // ================= TITLE BAND =================
        background.add(label("Traffic Violation Management Information System",
                UiKit.lato(Font.BOLD, 27f), Color.WHITE, 30, 119, 840, 40));

        JLabel subtitle = new JLabel("<html>Authorized portal for traffic law enforcement, citation recording,<br>"
                + "adjudications, and official clearance verification.</html>");
        subtitle.setFont(UiKit.lato(Font.PLAIN, 13f));
        subtitle.setForeground(MUTED);
        subtitle.setBounds(32, 164, 730, 44);
        background.add(subtitle);
        background.add(label("Exclusive access: LTO Region XI \u2013 Davao Region",
                UiKit.lato(Font.BOLD, 12f), new Color(150, 190, 255),
                30, 210, 640, 20));

        // ================= PORTAL AUTHENTICATION =================
        background.add(label("Portal Authentication", F_HEAD, Color.WHITE, 28, 249, 540, 42));
        background.add(label("Please select your assigned role and proceed.",
                UiKit.lato(Font.PLAIN, 12f), MUTED, 30, 294, 540, 20));

        // ================= FORM =================
        background.add(label("System User Role", F_LABEL, CREAM, 45, 346, 460, 24));

        jComboBox1 = new JComboBox<>(new String[]{
            "", "LTO Field Officer", "LTO Traffic Enforcer",
            "Administrator personnel"
        });
        styleCombo(jComboBox1);
        jComboBox1.setToolTipText("Select the role assigned to your account");
        jComboBox1.getAccessibleContext().setAccessibleName("System user role");
        FieldBox roleBox = wrap(jComboBox1);
        roleBox.setBounds(45, 372, 480, 42);
        background.add(roleBox);

        background.add(label("User name/email:", F_LABEL, CREAM, 45, 446, 460, 24));

        jTextField1 = new GhostTextField("e.g. juan.delacruz or juan@lto.gov.ph");
        jTextField1.setUI(new BasicTextFieldUI());
        jTextField1.setToolTipText("Enter your assigned username or email address");
        jTextField1.getAccessibleContext().setAccessibleName("User name or email");
        FieldBox userBox = wrap(jTextField1);
        userBox.setBounds(45, 472, 480, 42);
        background.add(userBox);

        background.add(label("Security Password:", F_LABEL, CREAM, 45, 544, 460, 24));

        jPasswordField1 = new GhostPasswordField("Enter your security password");
        jPasswordField1.setUI(new BasicPasswordFieldUI());
        jPasswordField1.setToolTipText("Enter your security password");
        jPasswordField1.getAccessibleContext().setAccessibleName("Security password");
        FieldBox passBox = wrap(jPasswordField1);
        passBox.setBounds(45, 570, 480, 42);
        background.add(passBox);

        jButton2 = new LoginButton("Sign in.");
        jButton2.setBounds(405, 632, 120, 38);
        background.add(jButton2);

        jLabel16 = new LinkLabel("Click to Register");
        jLabel16.setHorizontalAlignment(SwingConstants.RIGHT);
        jLabel16.setBounds(650, 742, 228, 24);
        background.add(jLabel16);

        // ================= ACTIONS =================
        ActionListener doLogin = e -> attemptLogin();
        jButton2.addActionListener(doLogin);
        jPasswordField1.addActionListener(doLogin);
        jTextField1.addActionListener(doLogin);
        jLabel16.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                dispose();                      // close login frame so it doesn't linger behind
                new SignUp().setVisible(true);
            }
        });

        getRootPane().setDefaultButton(jButton2);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                jComboBox1.requestFocusInWindow();
            }
        });

        pack();
    }

    private void attemptLogin() {
        String username = jTextField1.getText().trim();
        String password = new String(jPasswordField1.getPassword());
        Object roleObj = jComboBox1.getSelectedItem();
        String role = roleObj == null ? "" : roleObj.toString();

        if (username.isEmpty() || password.isEmpty() || role.isEmpty()) {
            showMsg("Please select a role and fill in username and password.", false);
            return;
        }

        try {
            tvmis_villegas.db.DatabaseConnection.bootstrapDefaultAdmin();
        } catch (Exception e) {
            showMsg("Database not available: " + e.getMessage(), false);
            return;
        }

        java.util.Optional<Integer[]> result = tvmis_villegas.service.ServiceFactory.getUserService().authenticate(username, password);
        if (result.isEmpty()) {
            String ltoState = tvmis_villegas.region.RegionXiService.accountStatus(username);
            if ("PENDING".equalsIgnoreCase(ltoState)) {
                showMsg("Your registration is awaiting administrator approval.\n"
                        + "Please sign in again once an LTO Region XI administrator approves it.", false);
            } else if ("REJECTED".equalsIgnoreCase(ltoState)) {
                showMsg("This registration was rejected by the administrator.", false);
            } else if ("INACTIVE".equalsIgnoreCase(ltoState)) {
                showMsg("This account is inactive. Contact an LTO Region XI administrator.", false);
            } else if ("SUSPENDED".equalsIgnoreCase(ltoState)) {
                showMsg("Your account is temporarily suspended. Contact the Administrator.", false);
            } else {
                showMsg("Invalid username or password.", false);
            }
            return;
        }

        Integer[] creds = result.get();
        int userId = creds[0];
        int personnelId = creds[1];

        if (!tvmis_villegas.region.RegionXiService.isPersonnelAuthorized(personnelId)) {
            showMsg("Access denied. TVMIS is exclusive to approved LTO Region XI personnel.", false);
            return;
        }
        tvmis_villegas.service.UserService udao = tvmis_villegas.service.ServiceFactory.getUserService();
        String fullName = udao.getFullName(personnelId);
        String roleName = udao.getRoleName(userId);

        // Enforce that the selected role matches the user's registered role so an
        // enforcer cannot log in by posing as an administrator (or vice versa).
        if (!normalizeRole(role).equals(roleName)) {
            showMsg("The selected role does not match your registered role.\n"
                    + "Please select the role assigned to your account and try again.", false);
            return;
        }

        tvmis_villegas.model.Session.getInstance().login(userId, personnelId, username, fullName, roleName);

        // Record last login timestamp for personnel audit trail
        try {
            tvmis_villegas.db.DatabaseConnection.getConnection();
            java.sql.PreparedStatement ps = tvmis_villegas.db.DatabaseConnection.getConnection().prepareStatement(
                "UPDATE personnel SET last_login = NOW() WHERE personnel_id = ?");
            ps.setInt(1, personnelId);
            ps.executeUpdate();
            ps.close();
        } catch (Exception ignored) {
            // last_login is best-effort; must not block login
        }

        tvmis_villegas.service.ServiceFactory.getActivityLogService().log(personnelId, "LOGIN", "users", userId, null, "User logged in: " + username);

        new MainApp().setVisible(true);
        dispose();
    }

    /**
     * Maps the role as shown in the login dropdown to the role name stored in
     * the database so the two can be compared. The dropdown label
     * "Administrator personnel" corresponds to the DB role "Administrator".
     */
    private static String normalizeRole(String role) {
        if (role == null) return "";
        return switch (role) {
            case "Administrator personnel" -> "Administrator";
            default -> role;
        };
    }

    private void showMsg(String msg, boolean success) {
        javax.swing.JOptionPane.showMessageDialog(this, msg,
            success ? "Success" : "Error",
            success ? javax.swing.JOptionPane.INFORMATION_MESSAGE : javax.swing.JOptionPane.ERROR_MESSAGE);
    }

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        java.awt.EventQueue.invokeLater(() -> new login().setVisible(true));
    }

    // ================= SMALL UI HELPERS =================

    private static BufferedImage makeWindowIcon() {
        BufferedImage icon = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintPhSeal(g, 4, 4, 56);
        g.dispose();
        return icon;
    }

    static JLabel label(String text, Font font, Color color, int x, int y, int w, int h) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        l.setBounds(x, y, w, h);
        return l;
    }

    static FieldBox wrap(JComponent field) {
        FieldBox box = new FieldBox();
        box.add(field, BorderLayout.CENTER);

        field.setOpaque(false);
        field.setBorder(null);
        field.setForeground(Color.WHITE);
        field.setFont(F_INPUT);

        if (field instanceof JTextComponent) {
            JTextComponent text = (JTextComponent) field;
            text.setCaretColor(Color.WHITE);
            text.setSelectionColor(new Color(30, 64, 175));
            text.setSelectedTextColor(Color.WHITE);
        }

        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                box.setFocused(true);
            }

            @Override
            public void focusLost(FocusEvent e) {
                box.setFocused(false);
            }
        });
        return box;
    }

    /**
     * Translucent rounded box that holds a single borderless input.
     */
    static class FieldBox extends JPanel {

        private static final long serialVersionUID = 1L;

        private boolean focused;

        FieldBox() {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(0, 14, 0, 14));
        }

        void setFocused(boolean value) {
            if (focused != value) {
                focused = value;
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(FIELD_BG);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 4, 4);
            g2.setColor(focused ? FOCUS_LINE : FIELD_LINE);
            g2.setStroke(new BasicStroke(focused ? 1.4f : 1.0f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 4, 4);
            g2.dispose();
        }
    }

    /**
     * Text field that paints a subtle hint while empty and unfocused.
     */
    private static class GhostTextField extends JTextField {

        private static final long serialVersionUID = 1L;

        private final String ghost;

        GhostTextField(String ghost) {
            this.ghost = ghost;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && !isFocusOwner()) {
                paintGhost(g, ghost);
            }
        }

        private void paintGhost(Graphics g, String text) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(178, 190, 204, 130));
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            Insets in = getInsets();
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, in.left + 1, y);
            g2.dispose();
        }
    }

    /**
     * Password field that paints a subtle hint while empty and unfocused.
     */
    private static class GhostPasswordField extends JPasswordField {

        private static final long serialVersionUID = 1L;

        private final String ghost;

        GhostPasswordField(String ghost) {
            this.ghost = ghost;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getPassword().length == 0 && !isFocusOwner()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(178, 190, 204, 130));
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                Insets in = getInsets();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(ghost, in.left + 1, y);
                g2.dispose();
            }
        }
    }

    // ================= CUSTOM CONTROLS =================

    /**
     * Flat, translucent sign-in button with a hover/pressed state.
     */
    static class LoginButton extends JButton {

        private static final long serialVersionUID = 1L;

        private boolean hover;

        LoginButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(UiKit.lato(Font.BOLD, 14f));
            setForeground(Color.WHITE);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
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

            boolean pressed = getModel().isPressed();
            Color fill = pressed
                    ? new Color(32, 40, 52, 245)
                    : hover ? new Color(64, 76, 92, 240) : new Color(47, 56, 69, 225);

            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 4, 4);
            g2.setColor(new Color(255, 255, 255, hover ? 125 : 80));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 4, 4);

            if (isFocusOwner()) {
                g2.setColor(new Color(110, 165, 255, 170));
                g2.drawRoundRect(2, 2, w - 5, h - 5, 3, 3);
            }

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            String text = getText();
            int tx = (w - fm.stringWidth(text)) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(getForeground());
            g2.drawString(text, tx, ty);
            g2.dispose();
        }
    }

    /**
     * Link-styled label that underlines itself on hover.
     */
    private static class LinkLabel extends JLabel {

        private static final long serialVersionUID = 1L;

        private boolean hover;

        LinkLabel(String text) {
            super(text);
            setForeground(LINK);
            setFont(UiKit.lato(Font.PLAIN, 14f));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!hover) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(getText());
            int x;
            if (getHorizontalAlignment() == SwingConstants.RIGHT) {
                x = getWidth() - getInsets().right - tw;
            } else if (getHorizontalAlignment() == SwingConstants.CENTER) {
                x = (getWidth() - tw) / 2;
            } else {
                x = getInsets().left;
            }
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent() + 2;
            g2.drawLine(x, y, x + tw, y);
            g2.dispose();
        }
    }

    /**
     * Styles a JComboBox as a transparent, dark-glass control with a cream caret.
     */
    static void styleCombo(JComboBox<String> combo) {
        styleCombo(combo, "Select your assigned role");
    }

    /**
     * Same styling, with a caller-supplied placeholder shown while the value is empty.
     */
    static void styleCombo(JComboBox<String> combo, String placeholderText) {
        combo.setOpaque(false);
        combo.setForeground(Color.WHITE);
        combo.setFont(F_INPUT);
        combo.setBorder(null);
        combo.setFocusable(true);

        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(CREAM);
                        int w = 9;
                        int h = 5;
                        int x = (getWidth() - w) / 2;
                        int y = (getHeight() - h) / 2;
                        g2.fillPolygon(new int[]{x, x + w, x + w / 2}, new int[]{y, y, y + h}, 3);
                        g2.dispose();
                    }
                };
                arrow.setOpaque(false);
                arrow.setContentAreaFilled(false);
                arrow.setBorderPainted(false);
                arrow.setFocusPainted(false);
                arrow.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                arrow.setPreferredSize(new Dimension(34, 0));
                return arrow;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                // The FieldBox wrapper paints the glass background.
            }

            @Override
            public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
                // Keep the renderer's own foreground. The default implementation
                // replaces it with the list selection color, which is dark under
                // some look-and-feels (Metal) and makes the placeholder unreadable.
                ListCellRenderer<Object> renderer = comboBox.getRenderer();
                Component c = renderer.getListCellRendererComponent(
                        listBox, comboBox.getSelectedItem(), -1, false, false);
                if (c instanceof JComponent) {
                    ((JComponent) c).setOpaque(false);
                }
                c.setFont(comboBox.getFont());
                currentValuePane.paintComponent(g, c, comboBox,
                        bounds.x, bounds.y, bounds.width, bounds.height, c instanceof JPanel);
            }

            @Override
            protected ComboPopup createPopup() {
                BasicComboPopup popup = new BasicComboPopup(comboBox) {
                    @Override
                    protected JList<Object> createList() {
                        JList<Object> list = super.createList();
                        list.setBackground(new Color(18, 25, 34));
                        list.setSelectionBackground(new Color(30, 64, 175));
                        list.setSelectionForeground(Color.WHITE);
                        list.setBorder(new EmptyBorder(4, 0, 4, 0));
                        return list;
                    }
                };
                popup.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 45)));
                return popup;
            }
        });

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                String text = value == null ? "" : value.toString();
                boolean placeholder = text.trim().isEmpty();
                setText(placeholder
                        ? (index < 0 ? placeholderText : "\u2014  " + placeholderText + "  \u2014")
                        : text);
                setFont(F_INPUT);

                if (index < 0) {
                    setBorder(new EmptyBorder(0, 0, 0, 0));
                    setOpaque(false);
                    setBackground(new Color(0, 0, 0, 0));
                    setForeground(placeholder ? new Color(178, 190, 204, 140) : Color.WHITE);
                } else {
                    setBorder(new EmptyBorder(10, 12, 10, 12));
                    setOpaque(true);
                    setBackground(isSelected && !placeholder ? new Color(30, 64, 175) : new Color(20, 28, 38));
                    setForeground(placeholder ? new Color(178, 190, 204, 140) : Color.WHITE);
                }
                return this;
            }
        });
    }

    // ================= BACKGROUND =================

    /**
     * Full-bleed backdrop: a painted night checkpoint scene (or an optional
     * photograph) with the header, title band and form shading layered on top.
     */
    static class LoginBackground extends JPanel {

        private static final long serialVersionUID = 1L;

        private BufferedImage canvas;

        LoginBackground() {
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            if (canvas == null || canvas.getWidth() != w || canvas.getHeight() != h) {
                canvas = build(w, h);
            }
            g.drawImage(canvas, 0, 0, null);
        }

        private static BufferedImage build(int w, int h) {
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.scale(w / (double) W, h / (double) H);

            BufferedImage photo = loadBackgroundPhoto();
            if (photo != null) {
                drawCover(g, photo, W, H);
                g.setColor(new Color(4, 10, 18, 120));
                g.fillRect(0, 0, W, H);
            } else {
                g.drawImage(buildScene(), 0, 0, null);
                g.setColor(new Color(4, 10, 18, 55));
                g.fillRect(0, 0, W, H);
            }

            // Dark header band.
            g.setColor(new Color(3, 9, 16, 155));
            g.fillRect(0, 0, W, 96);

            // Title band.
            g.setPaint(new GradientPaint(0, 96, new Color(3, 9, 16, 210), 0, 232, new Color(3, 9, 16, 120)));
            g.fillRect(0, 96, W, 136);

            // Shade the left half so the form reads clearly.
            g.setPaint(new LinearGradientPaint(0, 0, W, 0,
                    new float[]{0f, 0.55f, 0.78f, 1f},
                    new Color[]{new Color(2, 7, 13, 175), new Color(2, 7, 13, 140),
                                new Color(2, 7, 13, 35), new Color(2, 7, 13, 0)}));
            g.fillRect(0, 232, W, H - 232);

            // Bottom shade behind the register link.
            g.setPaint(new GradientPaint(0, H - 140, new Color(2, 7, 13, 0), 0, H, new Color(2, 7, 13, 150)));
            g.fillRect(0, H - 140, W, 140);

            // Vignette.
            g.setPaint(new RadialGradientPaint(new Point2D.Float(450, 380), 700,
                    new float[]{0.4f, 1f},
                    new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 115)}));
            g.fillRect(0, 0, W, H);

            // Divider lines between the header, title and form.
            g.setColor(new Color(255, 255, 255, 28));
            g.drawLine(0, 96, W, 96);
            g.drawLine(0, 232, W, 232);

            paintStars(g);

            // TVMIS exclusive logo — circular badge from the image package.
            BufferedImage badgeImg = Images.load(Images.BADGE);
            if (badgeImg != null) {
                int badgeH = 56;
                int badgeW = Math.round(badgeImg.getWidth() * (badgeH / (float) badgeImg.getHeight()));
                g.drawImage(badgeImg, 24, 20, badgeW, badgeH, null);
            } else {
                paintPhSeal(g, 24, 20, 56);
            }

            // Official LTO / DOTr seals at the top-right of the header. Uses the
            // artwork in src/tvmis_villegas/resources/lto_seals.png when present.
            BufferedImage seals = ltoSeals();
            if (seals != null) {
                int sealH = 62;
                int sealW = Math.round(seals.getWidth() * (sealH / (float) seals.getHeight()));
                int sealX = W - 12 - sealW;
                int sealY = 17;
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(seals, sealX, sealY, sealW, sealH, null);
            } else {
                BufferedImage badgeImg2 = Images.load(Images.BADGE);
                if (badgeImg2 != null) {
                    int badgeH = 52;
                    int badgeW = Math.round(badgeImg2.getWidth() * (badgeH / (float) badgeImg2.getHeight()));
                    g.drawImage(badgeImg2, 788, 21, badgeW, badgeH, null);
                    g.drawImage(badgeImg2, 846, 21, badgeW, badgeH, null);
                } else {
                    paintBadgeOne(g, 788, 21, 52);
                    paintBadgeTwo(g, 846, 21, 52);
                }
            }

            g.dispose();
            return img;
        }

        private static BufferedImage ltoSeals;
        private static boolean ltoSealsChecked;

        /** Loads the official two-seal artwork, or null when it is not installed. */
        private static BufferedImage ltoSeals() {
            if (!ltoSealsChecked) {
                ltoSealsChecked = true;
                String[] paths = {
                    "src/tvmis_villegas/resources/lto_seals.png",
                    "src/resources/lto_seals.png"
                };
                for (String path : paths) {
                    File file = new File(path);
                    if (file.isFile()) {
                        try {
                            ltoSeals = ImageIO.read(file);
                            break;
                        } catch (Exception ignored) {
                            // Try the next candidate.
                        }
                    }
                }
                if (ltoSeals == null) {
                    try (InputStream in = login.class.getResourceAsStream(
                            "/tvmis_villegas/resources/lto_seals.png")) {
                        if (in != null) {
                            ltoSeals = ImageIO.read(in);
                        }
                    } catch (Exception ignored) {
                        // Keep the painted fallback.
                    }
                }
            }
            return ltoSeals;
        }

        private static BufferedImage loadBackgroundPhoto() {
            // Preferred source: the image package (easy to swap).
            BufferedImage packaged = Images.loginBackground();
            if (packaged != null) {
                return packaged;
            }
            String[] paths = {
                "src/tvmis_villegas/resources/login_bg.jpg",
                "src/tvmis_villegas/resources/login_bg.png",
                "src/resources/login_bg.jpg",
                "src/resources/login_bg.png"
            };
            for (String path : paths) {
                File file = new File(path);
                if (file.isFile()) {
                    try {
                        return ImageIO.read(file);
                    } catch (Exception ignored) {
                        // Try the next candidate.
                    }
                }
            }
            String[] resources = {
                "/tvmis_villegas/resources/login_bg.jpg",
                "/tvmis_villegas/resources/login_bg.png"
            };
            for (String resource : resources) {
                try (InputStream in = login.class.getResourceAsStream(resource)) {
                    if (in != null) {
                        return ImageIO.read(in);
                    }
                } catch (Exception ignored) {
                    // Try the next candidate.
                }
            }
            return null;
        }

        private static void drawCover(Graphics2D g, BufferedImage img, int w, int h) {
            double scale = Math.max(w / (double) img.getWidth(), h / (double) img.getHeight());
            int dw = (int) Math.ceil(img.getWidth() * scale);
            int dh = (int) Math.ceil(img.getHeight() * scale);
            g.drawImage(img, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        }
    }

    private static void paintStars(Graphics2D g) {
        Random r = new Random(2024);
        for (int i = 0; i < 240; i++) {
            int x = r.nextInt(W);
            int y = r.nextInt(130);
            int alpha = 18 + r.nextInt(70);
            int size = r.nextFloat() < 0.85f ? 1 : 2;
            g.setColor(new Color(225, 235, 248, alpha));
            g.fillRect(x, y, size, size);
        }
        for (int i = 0; i < 12; i++) {
            int x = 40 + r.nextInt(W - 80);
            int y = 8 + r.nextInt(70);
            g.setColor(new Color(240, 246, 255, 150));
            g.fillRect(x, y, 1, 1);
            g.setColor(new Color(200, 220, 255, 40));
            g.fillRect(x - 2, y, 5, 1);
            g.fillRect(x, y - 2, 1, 5);
        }
    }

    private static void paintPhSeal(Graphics2D g, int x, int y, int d) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape circle = new Ellipse2D.Float(x, y, d, d);
        g2.clip(circle);

        g2.setColor(new Color(0, 56, 168));
        g2.fillRect(x, y, d, d);
        g2.setColor(new Color(206, 17, 38));
        g2.fillRect(x + d / 2, y, d - d / 2, d);
        g2.setColor(Color.WHITE);
        g2.fillPolygon(new int[]{x, x, x + d * 3 / 5}, new int[]{y, y + d, y + d / 2}, 3);

        int cx = x + d / 4;
        int cy = y + d / 2;
        g2.setColor(new Color(252, 209, 22));
        g2.fillOval(cx - d / 16, cy - d / 16, d / 8, d / 8);
        g2.setStroke(new BasicStroke(1.2f));
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int x1 = cx + (int) (Math.cos(a) * d / 13);
            int y1 = cy + (int) (Math.sin(a) * d / 13);
            int x2 = cx + (int) (Math.cos(a) * d / 8);
            int y2 = cy + (int) (Math.sin(a) * d / 8);
            g2.drawLine(x1, y1, x2, y2);
        }

        Color star = new Color(252, 209, 22);
        drawStar(g2, x + d / 8f, y + d / 8f, d / 20f, d / 50f, star);
        drawStar(g2, x + d / 8f, y + d * 7 / 8f, d / 20f, d / 50f, star);
        drawStar(g2, x + d / 2f, y + d / 2f, d / 20f, d / 50f, star);
        g2.dispose();

        Graphics2D ring = (Graphics2D) g.create();
        ring.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        ring.setColor(new Color(255, 255, 255, 225));
        ring.setStroke(new BasicStroke(2f));
        ring.drawOval(x, y, d, d);
        ring.setColor(new Color(252, 209, 22, 160));
        ring.setStroke(new BasicStroke(1f));
        ring.drawOval(x + 2, y + 2, d - 4, d - 4);
        ring.dispose();
    }

    private static void paintBadgeOne(Graphics2D g, int x, int y, int d) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape circle = new Ellipse2D.Float(x, y, d, d);
        g2.clip(circle);
        g2.setColor(new Color(206, 17, 38));
        g2.fill(circle);
        g2.setColor(new Color(0, 56, 168));
        g2.fillPolygon(new int[]{x + d, x + d, x}, new int[]{y, y + d, y + d}, 3);
        g2.setColor(new Color(255, 255, 255, 220));
        g2.setStroke(new BasicStroke(d * 0.10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawArc(x + d / 8, y + d / 5, d * 3 / 4, d * 3 / 4, 200, 140);
        drawStar(g2, x + d / 2f, y + d / 2f, d * 0.24f, d * 0.10f, Color.WHITE);
        g2.dispose();

        Graphics2D ring = (Graphics2D) g.create();
        ring.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        ring.setColor(new Color(255, 255, 255, 210));
        ring.setStroke(new BasicStroke(2f));
        ring.drawOval(x, y, d, d);
        ring.dispose();
    }

    private static void paintBadgeTwo(Graphics2D g, int x, int y, int d) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(8, 38, 82));
        g2.fillOval(x, y, d, d);
        g2.setColor(Color.WHITE);
        g2.fillOval(x + 4, y + 4, d - 8, d - 8);
        g2.setColor(new Color(0, 56, 168));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval(x + 4, y + 4, d - 8, d - 8);
        g2.setColor(new Color(206, 17, 38));
        g2.setStroke(new BasicStroke(2f));
        g2.drawArc(x + 6, y + 6, d - 12, d - 12, 30, 90);
        g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(9, d / 4)));
        g2.setColor(new Color(8, 38, 82));
        drawCentered(g2, "LTO", x, y + d / 3, d, d / 4);
        g2.setColor(new Color(206, 17, 38));
        g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(7, d / 6)));
        drawCentered(g2, "PH", x, y + d / 2, d, d / 5);
        g2.dispose();

        Graphics2D ring = (Graphics2D) g.create();
        ring.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        ring.setColor(new Color(255, 255, 255, 220));
        ring.setStroke(new BasicStroke(2f));
        ring.drawOval(x, y, d, d);
        ring.dispose();
    }

    private static void drawStar(Graphics2D g, float cx, float cy, float outer, float inner, Color color) {
        Path2D.Float star = new Path2D.Float();
        for (int i = 0; i < 10; i++) {
            double radius = (i % 2 == 0) ? outer : inner;
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            float px = (float) (cx + Math.cos(angle) * radius);
            float py = (float) (cy + Math.sin(angle) * radius);
            if (i == 0) {
                star.moveTo(px, py);
            } else {
                star.lineTo(px, py);
            }
        }
        star.closePath();
        g.setColor(color);
        g.fill(star);
    }

    // ================= PAINTED NIGHT CHECKPOINT =================

    /**
     * Draws the scene at 1/3 scale, then scales it up with bilinear filtering so
     * the shapes read as a soft, defocused photograph rather than flat vector art.
     */
    private static BufferedImage buildScene() {
        int sw = 300;
        int sh = 267;
        BufferedImage small = new BufferedImage(sw, sh, BufferedImage.TYPE_INT_RGB);
        Graphics2D sg = small.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        sg.scale(sw / (double) W, sh / (double) H);
        drawScene(sg);
        sg.dispose();

        BufferedImage big = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D bg = big.createGraphics();
        bg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        bg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        bg.drawImage(small, 0, 0, W, H, null);
        bg.dispose();
        return big;
    }

    private static void drawScene(Graphics2D g) {
        // Night sky.
        g.setPaint(new GradientPaint(0, 0, new Color(5, 15, 28), 0, 340, new Color(28, 54, 78)));
        g.fillRect(0, 0, W, 340);

        // Horizon haze and distant light.
        glow(g, 640, 330, 360, new Color(90, 140, 180, 55));
        glow(g, 320, 335, 260, new Color(70, 110, 145, 35));

        // Distant tree line.
        Random r = new Random(21);
        Path2D trees = new Path2D.Float();
        trees.moveTo(0, 340);
        for (int x = 0; x <= W; x += 24) {
            double y = 310 + Math.sin(x * 0.013) * 8 + r.nextInt(12);
            trees.lineTo(x, y);
        }
        trees.lineTo(W, 340);
        trees.closePath();
        g.setColor(new Color(7, 18, 29));
        g.fill(trees);

        // Ground.
        g.setPaint(new GradientPaint(0, 330, new Color(10, 20, 30), 0, H, new Color(3, 6, 10)));
        g.fillRect(0, 330, W, H - 330);

        // Road sweeping in from the bottom left.
        Path2D road = new Path2D.Float();
        road.moveTo(520, 330);
        road.lineTo(900, 800);
        road.lineTo(0, 800);
        road.lineTo(300, 330);
        road.closePath();
        g.setColor(new Color(11, 17, 24));
        g.fill(road);

        // Road edges.
        g.setColor(new Color(190, 200, 210, 35));
        g.setStroke(new BasicStroke(3f));
        g.draw(new Line2D.Float(300, 330, 0, 800));
        g.draw(new Line2D.Float(520, 330, 900, 800));

        // Center line dashes.
        g.setColor(new Color(220, 225, 230, 45));
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                1f, new float[]{20f, 28f}, 0f));
        g.draw(new Line2D.Float(520, 330, 420, 800));

        // Wet-road reflections.
        g.setColor(new Color(150, 180, 205, 22));
        for (int i = 0; i < 9; i++) {
            int x = 470 + i * 18;
            g.fillRect(x, 350, 2 + i / 3, 220 + i * 12);
        }

        // Police cars.
        drawCar(g, 180, 320, 1.0f);
        drawCar(g, 300, 328, 0.8f);

        // Approaching headlights.
        glow(g, 545, 322, 55, new Color(255, 246, 220, 150));
        glow(g, 590, 318, 40, new Color(210, 230, 255, 120));
        g.setColor(new Color(5, 9, 14));
        g.fillRoundRect(520, 316, 60, 22, 8, 8);
        g.fillRoundRect(575, 312, 45, 18, 7, 7);

        // Checkpoint sign (drawn after the cars so it reads cleanly).
        drawSign(g, 552, 288, 92, 76);

        // Traffic cones.
        drawCone(g, 360, 520, 1.0f);
        drawCone(g, 395, 565, 1.1f);
        drawCone(g, 330, 620, 1.2f);

        // Foreground officer.
        drawOfficer(g);

        // Soft vignette.
        g.setPaint(new RadialGradientPaint(new Point2D.Float(450, 400), 640,
                new float[]{0.45f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 150)}));
        g.fillRect(0, 0, W, H);
    }

    private static void drawCar(Graphics2D g, int x, int y, float s) {
        int w = (int) (90 * s);
        int h = (int) (30 * s);

        glow(g, x + w, y + h / 2f, 40, new Color(255, 240, 200, 90));
        glow(g, x + w / 2f, y - h / 3f, 28, new Color(80, 140, 255, 60));
        glow(g, x + w / 2f, y - h / 3f, 22, new Color(255, 60, 60, 50));

        g.setColor(new Color(4, 8, 13));
        g.fillRoundRect(x, y, w, h, 10, 10);
        g.fillRoundRect(x + w / 4, y - h / 3, w / 2, h / 2, 8, 8);

        g.setColor(new Color(255, 255, 255, 180));
        g.fillRoundRect(x + w / 3, y - h / 3 - 3, w / 4, 4, 2, 2);

        g.setColor(new Color(255, 248, 220, 220));
        g.fillOval(x + w - 8, y + h / 3, 6, 6);
        g.fillOval(x + w - 8, y + h / 2, 6, 6);
    }

    private static void drawSign(Graphics2D g, int x, int y, int w, int h) {
        glow(g, x + w / 2f, y - 20, 90, new Color(255, 235, 190, 45));

        g.setColor(new Color(6, 10, 15));
        g.fillRect(x + 10, y + h, 5, 40);
        g.fillRect(x + w - 15, y + h, 5, 40);

        g.setColor(new Color(8, 24, 42));
        g.fillRoundRect(x, y, w, h, 6, 6);
        g.setColor(new Color(210, 225, 240, 110));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, 6, 6);

        g.setColor(new Color(225, 236, 246, 180));
        g.setFont(new Font("Segoe UI", Font.BOLD, 24));
        drawCentered(g, "LTO", x, y + 6, w, 32);
        g.setFont(new Font("Segoe UI", Font.BOLD, 9));
        g.setColor(new Color(200, 215, 230, 150));
        drawCentered(g, "CHECKPOINT", x, y + 38, w, 18);
    }

    private static void drawCone(Graphics2D g, int x, int y, float s) {
        int w = (int) (18 * s);
        int h = (int) (30 * s);
        glow(g, x + w / 2f, y + h / 2f, 22, new Color(255, 140, 40, 35));
        g.setColor(new Color(180, 85, 20, 210));
        g.fillPolygon(new int[]{x, x + w, x + w / 2}, new int[]{y + h, y + h, y}, 3);
        g.setColor(new Color(240, 235, 225, 170));
        g.fillRect(x + w / 5, y + h / 2, w - 2 * (w / 5), 4);
    }

    private static void drawOfficer(Graphics2D g) {
        Color body = new Color(3, 6, 10);
        Color rim = new Color(105, 140, 175, 110);

        // Legs.
        g.setColor(body);
        g.fillPolygon(new int[]{704, 758, 744, 694}, new int[]{556, 556, 800, 800}, 4);
        g.fillPolygon(new int[]{768, 824, 854, 796}, new int[]{556, 556, 800, 800}, 4);

        // Torso.
        g.fillPolygon(new int[]{700, 822, 850, 840, 690}, new int[]{382, 376, 548, 574, 566}, 5);

        // Neck and head.
        g.fillRect(750, 348, 44, 38);
        g.fillOval(734, 272, 78, 92);
        g.setColor(new Color(6, 11, 17));
        g.fillArc(732, 266, 82, 70, 0, 180);

        // Faint light catching the side of the face.
        glow(g, 746, 320, 40, new Color(255, 235, 205, 32));

        // Right arm.
        g.setColor(body);
        g.setStroke(new BasicStroke(30f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(812, 402, 842, 520));

        // Left arm holding the clipboard.
        g.setStroke(new BasicStroke(28f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(714, 404, 674, 486));
        g.draw(new Line2D.Float(674, 486, 704, 534));

        // Belt.
        g.setColor(new Color(12, 18, 26));
        g.fillRoundRect(690, 548, 160, 20, 6, 6);
        g.setColor(new Color(150, 165, 180, 150));
        g.fillRect(760, 552, 20, 12);

        // Chest details.
        g.setColor(new Color(180, 195, 210, 120));
        g.fillOval(778, 424, 12, 12);
        g.setColor(new Color(206, 17, 38, 140));
        g.fillRect(716, 410, 14, 8);

        // Shoulder radio and antenna.
        g.setColor(new Color(8, 12, 18));
        g.fillRoundRect(800, 382, 20, 34, 4, 4);
        g.setStroke(new BasicStroke(2f));
        g.draw(new Line2D.Float(810, 382, 824, 318));

        // Warm bounce light from the clipboard onto the uniform.
        glow(g, 690, 505, 115, new Color(255, 240, 210, 30));

        // Clipboard.
        AffineTransform old = g.getTransform();
        g.rotate(Math.toRadians(-14), 690, 500);
        g.setColor(new Color(12, 18, 26));
        g.fillRoundRect(638, 448, 96, 126, 6, 6);
        g.setColor(new Color(196, 208, 218, 220));
        g.fillRoundRect(646, 456, 80, 110, 3, 3);
        g.setColor(new Color(70, 85, 100, 160));
        for (int i = 0; i < 6; i++) {
            g.fillRect(658, 474 + i * 14, 56, 2);
        }
        g.setColor(new Color(150, 40, 40, 200));
        g.fillRect(656, 460, 12, 8);
        g.setTransform(old);

        // Hand gripping the clipboard.
        g.setColor(body);
        g.fillOval(692, 516, 34, 26);
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(702, 524, 728, 514));
        g.draw(new Line2D.Float(704, 532, 732, 523));

        // Rim light on the left contour.
        g.setColor(rim);
        g.setStroke(new BasicStroke(2.2f));
        g.draw(new Line2D.Float(734, 300, 728, 352));
        g.draw(new Line2D.Float(704, 390, 690, 520));
        g.draw(new Line2D.Float(744, 566, 700, 790));
    }

    private static void glow(Graphics2D g, float cx, float cy, float radius, Color color) {
        if (radius <= 0) {
            return;
        }
        RadialGradientPaint paint = new RadialGradientPaint(
                new Point2D.Float(cx, cy), radius,
                new float[]{0f, 1f},
                new Color[]{color, new Color(color.getRed(), color.getGreen(), color.getBlue(), 0)});
        g.setPaint(paint);
        g.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
    }

    private static void drawCentered(Graphics2D g, String text, int x, int y, int w, int h) {
        FontMetrics fm = g.getFontMetrics();
        int tx = x + (w - fm.stringWidth(text)) / 2;
        int ty = y + (h - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, tx, ty);
    }
}

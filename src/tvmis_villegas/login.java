package tvmis_villegas;

import tvmis_villegas.ui.MainApp;

/**
 *
 * @author Dell
 */
public class login extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(login.class.getName());

    private javax.swing.JComboBox<String> jComboBox1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JPasswordField jPasswordField1;
    private javax.swing.JButton jButton2;
    private javax.swing.JLabel jLabel16;

    /**
     * Creates new form login
     */
    public login() {
        initComponents();
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("TVMIS - Login");
        setSize(520, 620);
        setResizable(false);

        java.awt.Color NAVY = new java.awt.Color(14, 42, 71);
        java.awt.Color ROYAL = new java.awt.Color(37, 99, 235);
        java.awt.Color WHITE = java.awt.Color.WHITE;
        java.awt.Color TEXT_DARK = new java.awt.Color(31, 41, 55);
        java.awt.Color TEXT_MUTED = new java.awt.Color(100, 116, 139);
        java.awt.Font FONT_BASE = new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 14);
        java.awt.Font FONT_BOLD = new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 14);

        javax.swing.JPanel root = new javax.swing.JPanel(new java.awt.BorderLayout());
        root.setBackground(WHITE);
        root.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Header
        javax.swing.JPanel header = new javax.swing.JPanel();
        header.setBackground(NAVY);
        header.setPreferredSize(new java.awt.Dimension(0, 140));
        javax.swing.JLabel lblTitle = new javax.swing.JLabel("Traffic Violation Management Information System");
        lblTitle.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 17));
        lblTitle.setForeground(WHITE);
        javax.swing.JLabel lblSub = new javax.swing.JLabel("Republic of the Philippines  •  Land Transportation Office");
        lblSub.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12));
        lblSub.setForeground(new java.awt.Color(148, 163, 184));
        header.setLayout(new java.awt.BorderLayout(10, 10));
        header.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 20, 20, 20));
        header.add(lblTitle, java.awt.BorderLayout.NORTH);
        header.add(lblSub, java.awt.BorderLayout.SOUTH);
        root.add(header, java.awt.BorderLayout.NORTH);

        // Card
        javax.swing.JPanel card = new javax.swing.JPanel(new java.awt.GridBagLayout());
        card.setBackground(WHITE);
        card.setBorder(javax.swing.BorderFactory.createCompoundBorder(
            javax.swing.BorderFactory.createLineBorder(new java.awt.Color(222, 226, 232), 1),
            new javax.swing.border.EmptyBorder(24, 24, 24, 24)));

        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.insets = new java.awt.Insets(8, 0, 8, 0);
        gbc.fill = java.awt.GridBagConstraints.HORIZONTAL;

        javax.swing.JLabel welcome = new javax.swing.JLabel("Welcome back");
        welcome.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 18));
        welcome.setForeground(TEXT_DARK);
        gbc.gridwidth = 2;
        card.add(welcome, gbc);
        gbc.gridwidth = 1;

        javax.swing.JLabel lblRole = new javax.swing.JLabel("System User Role");
        lblRole.setFont(FONT_BASE);
        lblRole.setForeground(TEXT_MUTED);
        gbc.gridy = 1;
        card.add(lblRole, gbc);

        jComboBox1 = new javax.swing.JComboBox<>(new String[] {
            "", "LTO Field Officer", "LTO Traffic Enforcer", "Deputized Police Officer", "Administrator personnel"
        });
        jComboBox1.setFont(FONT_BASE);
        jComboBox1.setPreferredSize(new java.awt.Dimension(300, 40));
        gbc.gridy = 2;
        card.add(jComboBox1, gbc);

        javax.swing.JLabel lblUser = new javax.swing.JLabel("User name/email:");
        lblUser.setFont(FONT_BASE);
        lblUser.setForeground(TEXT_MUTED);
        gbc.gridy = 3;
        card.add(lblUser, gbc);

        jTextField1 = new javax.swing.JTextField();
        jTextField1.setFont(FONT_BASE);
        jTextField1.setPreferredSize(new java.awt.Dimension(300, 40));
        gbc.gridy = 4;
        card.add(jTextField1, gbc);

        javax.swing.JLabel lblPass = new javax.swing.JLabel("Security Password:");
        lblPass.setFont(FONT_BASE);
        lblPass.setForeground(TEXT_MUTED);
        gbc.gridy = 5;
        card.add(lblPass, gbc);

        jPasswordField1 = new javax.swing.JPasswordField();
        jPasswordField1.setFont(FONT_BASE);
        jPasswordField1.setPreferredSize(new java.awt.Dimension(300, 40));
        gbc.gridy = 6;
        card.add(jPasswordField1, gbc);

        jButton2 = new javax.swing.JButton("Sign in.");
        jButton2.setBackground(ROYAL);
        jButton2.setForeground(WHITE);
        jButton2.setFont(FONT_BOLD);
        jButton2.setFocusPainted(false);
        jButton2.setBorderPainted(false);
        jButton2.setPreferredSize(new java.awt.Dimension(300, 44));
        gbc.gridy = 7;
        gbc.anchor = java.awt.GridBagConstraints.CENTER;
        card.add(jButton2, gbc);

        javax.swing.JLabel sep = new javax.swing.JLabel("  or  ");
        sep.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12));
        sep.setForeground(TEXT_MUTED);
        gbc.gridy = 8;
        card.add(sep, gbc);

        jLabel16 = new javax.swing.JLabel("Click to Register ");
        jLabel16.setFont(FONT_BASE);
        jLabel16.setForeground(ROYAL);
        jLabel16.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        gbc.gridy = 9;
        card.add(jLabel16, gbc);

        root.add(card, java.awt.BorderLayout.CENTER);

        javax.swing.JPanel footer = new javax.swing.JPanel();
        footer.setBackground(WHITE);
        javax.swing.JLabel foot = new javax.swing.JLabel("LTO Traffic Violation Management Information System");
        foot.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 11));
        foot.setForeground(TEXT_MUTED);
        footer.add(foot);
        footer.setBorder(new javax.swing.border.EmptyBorder(12, 20, 12, 20));
        root.add(footer, java.awt.BorderLayout.SOUTH);

        add(root);

        // Actions
        java.awt.event.ActionListener doLogin = e -> attemptLogin();
        jButton2.addActionListener(doLogin);
        jPasswordField1.addActionListener(doLogin);
        jTextField1.addActionListener(doLogin);
        jLabel16.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                new SignUp().setVisible(true);
            }
        });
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

        int[] result = new tvmis_villegas.dao.UserDAO().authenticate(username, password);
        if (result == null) {
            showMsg("Invalid username or password.", false);
            return;
        }

        int userId = result[0];
        int personnelId = result[1];
        tvmis_villegas.dao.UserDAO udao = new tvmis_villegas.dao.UserDAO();
        String fullName = udao.getFullName(personnelId);
        String roleName = udao.getRoleName(userId);

        tvmis_villegas.model.Session.getInstance().login(userId, personnelId, username, fullName, roleName);

        new tvmis_villegas.dao.ActivityLogDAO().log(personnelId, "LOGIN", "users", userId, null, "User logged in: " + username);

        new MainApp().setVisible(true);
        dispose();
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
}

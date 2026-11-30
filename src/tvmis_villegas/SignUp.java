/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package tvmis_villegas;

/**
 *
 * @author Dell
 */
public class SignUp extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(SignUp.class.getName());

    private javax.swing.JTextField txtFullName;
    private javax.swing.JTextField txtContact;
    private javax.swing.JTextField txtAddress;
    private javax.swing.JTextField txtPosition;
    private javax.swing.JTextField txtUsername;
    private javax.swing.JPasswordField txtPassword;
    private javax.swing.JPasswordField txtConfirmPassword;
    private javax.swing.JComboBox<String> cmbRole;
    private javax.swing.JLabel lblPersonnelId;
    private javax.swing.JButton btnRegister;
    private javax.swing.JButton btnBack;

    /**
     * Creates new form SignUp
     */
    public SignUp() {
        initComponents();
        setLocationRelativeTo(null);
        loadRoles();
        generatePersonnelId();
    }

    private void loadRoles() {
        cmbRole.removeAllItems();
        try {
            java.util.List<tvmis_villegas.model.Role> roles = new tvmis_villegas.dao.RoleDAO().listAll();
            for (tvmis_villegas.model.Role r : roles) {
                cmbRole.addItem(r.getRoleName());
            }
        } catch (Exception e) {
            cmbRole.addItem("LTO Traffic Enforcer");
            cmbRole.addItem("LTO Field Officer");
            cmbRole.addItem("Deputized Police Officer");
        }
    }

    private void generatePersonnelId() {
        try {
            int nextId = new tvmis_villegas.dao.PersonnelDAO().listAll().size() + 1;
            lblPersonnelId.setText("P-" + String.format("%04d", nextId));
        } catch (Exception e) {
            lblPersonnelId.setText( "P-0001");
        }
    }

    private void initComponents() {

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("TVMIS - Personnel Registration");
        setSize(500, 620);
        setResizable(false);

        javax.swing.JPanel panel = new javax.swing.JPanel();
        panel.setBackground(new java.awt.Color(240, 243, 248));
        panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 20, 20, 20));

        javax.swing.JLabel title = new javax.swing.JLabel("Personnel Registration");
        title.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 20));
        title.setForeground(new java.awt.Color(14, 42, 71));

        javax.swing.JLabel subtitle = new javax.swing.JLabel("Create a new LTO personnel account");
        subtitle.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13));
        subtitle.setForeground(new java.awt.Color(100, 116, 139));

        javax.swing.JLabel lblPid = new javax.swing.JLabel("Personnel ID (auto):");
        lblPid.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        lblPid.setForeground(new java.awt.Color(31, 41, 55));
        lblPersonnelId = new javax.swing.JLabel("P-0001");
        lblPersonnelId.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13));
        lblPersonnelId.setForeground(new java.awt.Color(37, 99, 235));

        javax.swing.JLabel lblName = new javax.swing.JLabel("Full Name:");
        lblName.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        lblName.setForeground(new java.awt.Color(31, 41, 55));
        txtFullName = new javax.swing.JTextField();
        txtFullName.setPreferredSize(new java.awt.Dimension(400, 36));

        javax.swing.JLabel lblContact = new javax.swing.JLabel("Contact Number:");
        lblContact.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        lblContact.setForeground(new java.awt.Color(31, 41, 55));
        txtContact = new javax.swing.JTextField();
        txtContact.setPreferredSize(new java.awt.Dimension(400, 36));

        javax.swing.JLabel lblAddr = new javax.swing.JLabel("Address:");
        lblAddr.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        lblAddr.setForeground(new java.awt.Color(31, 41, 55));
        txtAddress = new javax.swing.JTextField();
        txtAddress.setPreferredSize(new java.awt.Dimension(400, 36));

        javax.swing.JLabel lblPos = new javax.swing.JLabel("Position:");
        lblPos.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        lblPos.setForeground(new java.awt.Color(31, 41, 55));
        txtPosition = new javax.swing.JTextField();
        txtPosition.setPreferredSize(new java.awt.Dimension(400, 36));

        javax.swing.JLabel lblUser = new javax.swing.JLabel("Username:");
        lblUser.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        lblUser.setForeground(new java.awt.Color(31, 41, 55));
        txtUsername = new javax.swing.JTextField();
        txtUsername.setPreferredSize(new java.awt.Dimension(400, 36));

        javax.swing.JLabel lblPass = new javax.swing.JLabel("Password:");
        lblPass.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        lblPass.setForeground(new java.awt.Color(31, 41, 55));
        txtPassword = new javax.swing.JPasswordField();
        txtPassword.setPreferredSize(new java.awt.Dimension(400, 36));

        javax.swing.JLabel lblConfirm = new javax.swing.JLabel("Confirm Password:");
        lblConfirm.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        lblConfirm.setForeground(new java.awt.Color(31, 41, 55));
        txtConfirmPassword = new javax.swing.JPasswordField();
        txtConfirmPassword.setPreferredSize(new java.awt.Dimension(400, 36));

        javax.swing.JLabel lblRole = new javax.swing.JLabel("Assign Role:");
        lblRole.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        lblRole.setForeground(new java.awt.Color(31, 41, 55));
        cmbRole = new javax.swing.JComboBox<>();
        cmbRole.setPreferredSize(new java.awt.Dimension(400, 36));

        btnRegister = new javax.swing.JButton("Register Account");
        btnRegister.setBackground(new java.awt.Color(37, 99, 235));
        btnRegister.setForeground(java.awt.Color.WHITE);
        btnRegister.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 14));
        btnRegister.setFocusPainted(false);
        btnRegister.setBorderPainted(false);
        btnRegister.setPreferredSize(new java.awt.Dimension(400, 40));
        btnRegister.addActionListener(this::btnRegisterActionPerformed);

        btnBack = new javax.swing.JButton("Back to Login");
        btnBack.setBackground(java.awt.Color.WHITE);
        btnBack.setForeground(new java.awt.Color(31, 41, 55));
        btnBack.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13));
        btnBack.setFocusPainted(false);
        btnBack.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(222, 226, 232), 1));
        btnBack.setPreferredSize(new java.awt.Dimension(400, 36));
        btnBack.addActionListener(this::btnBackActionPerformed);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(panel);
        panel.setLayout(layout);
        layout.setAutoCreateGaps(true);
        layout.setAutoCreateContainerGaps(true);

        layout.setHorizontalGroup(
            layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(title)
                    .addComponent(subtitle)
                    .addComponent(createFieldRow(lblPid, lblPersonnelId), 400, 400, 400)
                    .addComponent(createFieldRow(lblName, txtFullName), 400, 400, 400)
                    .addComponent(createFieldRow(lblContact, txtContact), 400, 400, 400)
                    .addComponent(createFieldRow(lblAddr, txtAddress), 400, 400, 400)
                    .addComponent(createFieldRow(lblPos, txtPosition), 400, 400, 400)
                    .addComponent(createFieldRow(lblUser, txtUsername), 400, 400, 400)
                    .addComponent(createFieldRow(lblPass, txtPassword), 400, 400, 400)
                    .addComponent(createFieldRow(lblConfirm, txtConfirmPassword), 400, 400, 400)
                    .addComponent(createFieldRow(lblRole, cmbRole), 400, 400, 400)
                    .addComponent(btnRegister)
                    .addComponent(btnBack)
                )
        );
        layout.setVerticalGroup(
            layout.createSequentialGroup()
                .addComponent(title)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(subtitle)
                .addGap(15, 15, 15)
                .addComponent(createFieldRow(lblPid, lblPersonnelId), 30, 30, 30)
                .addComponent(createFieldRow(lblName, txtFullName), 40, 40, 40)
                .addComponent(createFieldRow(lblContact, txtContact), 40, 40, 40)
                .addComponent(createFieldRow(lblAddr, txtAddress), 40, 40, 40)
                .addComponent(createFieldRow(lblPos, txtPosition), 40, 40, 40)
                .addComponent(createFieldRow(lblUser, txtUsername), 40, 40, 40)
                .addComponent(createFieldRow(lblPass, txtPassword), 40, 40, 40)
                .addComponent(createFieldRow(lblConfirm, txtConfirmPassword), 40, 40, 40)
                .addComponent(createFieldRow(lblRole, cmbRole), 40, 40, 40)
                .addGap(15, 15, 15)
                .addComponent(btnRegister)
                .addGap(10, 10, 10)
                .addComponent(btnBack)
        );

        getContentPane().add(panel);
        pack();
        setLocationRelativeTo(null);
    }

    private javax.swing.JPanel createFieldRow(javax.swing.JLabel label, javax.swing.JComponent field) {
        javax.swing.JPanel row = new javax.swing.JPanel(new java.awt.BorderLayout(8, 0));
        row.setBackground(new java.awt.Color(240, 243, 248));
        row.add(label, java.awt.BorderLayout.WEST);
        row.add(field, java.awt.BorderLayout.CENTER);
        return row;
    }

    private void btnRegisterActionPerformed(java.awt.event.ActionEvent evt) {
        String fullName = txtFullName.getText().trim();
        String contact = txtContact.getText().trim();
        String address = txtAddress.getText().trim();
        String position = txtPosition.getText().trim();
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        String confirm = new String(txtConfirmPassword.getPassword());
        String roleName = (String) cmbRole.getSelectedItem();

        if (fullName.isEmpty() || contact.isEmpty() || address.isEmpty() || position.isEmpty()
            || username.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            showMsg("Please fill in all fields.", false);
            return;
        }

        if (!password.equals(confirm)) {
            showMsg("Password and confirm password do not match.", false);
            return;
        }

        if (new tvmis_villegas.dao.UserDAO().usernameExists(username)) {
            showMsg("Username already taken. Please choose another.", false);
            return;
        }

        try {
            tvmis_villegas.db.DatabaseConnection.bootstrapDefaultAdmin();
        } catch (Exception e) {
            showMsg("Database not available: " + e.getMessage(), false);
            return;
        }

        tvmis_villegas.model.Personnel personnel = new tvmis_villegas.model.Personnel();
        personnel.setFullName(fullName);
        personnel.setContactNumber(contact);
        personnel.setAddress(address);
        personnel.setPosition(position);

        if (!new tvmis_villegas.dao.PersonnelDAO().create(personnel)) {
            showMsg("Failed to create personnel record.", false);
            return;
        }

        int roleId = new tvmis_villegas.dao.RoleDAO().getIdByName(roleName);
        if (roleId < 0) roleId = 3; // default to enforcer

        if (!new tvmis_villegas.dao.UserDAO().createUser(personnel.getPersonnelId(), username, password, roleId)) {
            showMsg("Failed to create user account.", false);
            return;
        }

        new tvmis_villegas.dao.ActivityLogDAO().log(personnel.getPersonnelId(), "CREATE_PERSONNEL", "users", personnel.getPersonnelId(), null, "Registered new personnel: " + fullName);

        showMsg("Account registered successfully! You can now log in.", true);
        clearFields();
    }

    private void btnBackActionPerformed(java.awt.event.ActionEvent evt) {
        new login().setVisible(true);
        dispose();
    }

    private void showMsg(String msg, boolean success) {
        javax.swing.JOptionPane.showMessageDialog(this, msg,
            success ? "Success" : "Error",
            success ? javax.swing.JOptionPane.INFORMATION_MESSAGE : javax.swing.JOptionPane.ERROR_MESSAGE);
    }

    private void clearFields() {
        txtFullName.setText("");
        txtContact.setText("");
        txtAddress.setText("");
        txtPosition.setText("");
        txtUsername.setText("");
        txtPassword.setText("");
        txtConfirmPassword.setText("");
        generatePersonnelId();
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
        java.awt.EventQueue.invokeLater(() -> new SignUp().setVisible(true));
    }

    // End of variables declaration
}

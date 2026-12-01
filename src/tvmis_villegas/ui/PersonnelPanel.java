package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.PersonnelService;
import tvmis_villegas.service.RoleService;
import tvmis_villegas.service.UserService;
import tvmis_villegas.model.Role;

public class PersonnelPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(14, 42, 71);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color WHITE = Color.WHITE;
    private static final Color OFFICIAL_PAPER = Color.WHITE;
    private static final Color GRAY_BG = new Color(240, 243, 248);
    private static final Color GRAY_LINE = new Color(222, 226, 232);
    private static final Color TEXT_DARK = new Color(31, 41, 55);
    private static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);

    private JTable table;
    private DefaultTableModel model;
    private PersonnelService pdao = ServiceFactory.getPersonnelService();
    private UserService udao = ServiceFactory.getUserService();
    private RoleService rdao = ServiceFactory.getRoleService();
    private JTextField txtName, txtContact, txtAddress, txtPosition, txtUsername, txtPassword;
    private JComboBox<String> cmbRole;
    private int editingPersonnelId = -1;

    public PersonnelPanel() {
        if (!Session.getInstance().isAdministrator()) {
            add(new JLabel("Administrator access required."));
            return;
        }

        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Personnel Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        JPanel form = card();
        form.setLayout(new java.awt.GridLayout(2, 6, 8, 8));

        txtName = field("Full Name");
        txtContact = field("Contact Number");
        txtAddress = field("Address");
        txtPosition = field("Position");
        txtUsername = field("Username");
        txtPassword = field("Password");

        cmbRole = new JComboBox<>();
        try {
            List<tvmis_villegas.model.Role> roles = rdao.findAll();
            for (tvmis_villegas.model.Role r : roles) cmbRole.addItem(r.getRoleName());
        } catch (Exception e) {}

        JButton btnSave = primaryButton("Save Personnel");
        JButton btnClear = ghostButton("Clear");
        JButton btnToggle = dangerButton("Deactivate");
        JButton btnReset = ghostButton("Reset Password");

        form.add(txtName);
        form.add(txtContact);
        form.add(txtAddress);
        form.add(txtPosition);
        form.add(txtUsername);
        form.add(txtPassword);
        form.add(new JLabel("Role:"));
        form.add(cmbRole);
        form.add(btnSave);
        form.add(btnClear);
        form.add(btnToggle);
        form.add(btnReset);
        form.add(new JLabel()); form.add(new JLabel());

        add(form, BorderLayout.NORTH);

        String[] cols = {"ID", "Full Name", "Contact", "Address", "Position", "Username", "Role", "Active"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        styleTable(table);
        add(new JScrollPane(table), BorderLayout.SOUTH);

        loadTable();

        btnSave.addActionListener(e -> save());
        btnClear.addActionListener(e -> clear());
        btnToggle.addActionListener(e -> toggleActive());
        btnReset.addActionListener(e -> resetPassword());
        table.getSelectionModel().addListSelectionListener(e -> loadSelected());
    }

    private JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(OFFICIAL_PAPER);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1), new EmptyBorder(14, 14, 14, 14)));
        return p;
    }

    private JTextField field(String placeholder) {
        PlaceholderTextField f = new PlaceholderTextField(placeholder);
        f.setFont(FONT_BASE);
        return f;
    }

    private JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(ROYAL);
        b.setForeground(WHITE);
        b.setFont(FONT_BOLD);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new java.awt.Insets(6, 16, 6, 16));
        return b;
    }

    private JButton ghostButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(WHITE);
        b.setForeground(TEXT_DARK);
        b.setFont(FONT_BASE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(GRAY_LINE, 1));
        b.setMargin(new java.awt.Insets(6, 16, 6, 16));
        return b;
    }

    private JButton dangerButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(new Color(239, 68, 68));
        b.setForeground(WHITE);
        b.setFont(FONT_BASE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new java.awt.Insets(6, 16, 6, 16));
        return b;
    }

    private void styleTable(JTable table) {
        table.setFont(FONT_BASE);
        table.setRowHeight(30);
        table.getTableHeader().setBackground(NAVY);
        table.getTableHeader().setForeground(WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Personnel> list = pdao.findAll();
        for (Personnel p : list) {
            String roleName = "";
            String active = "";
            try {
                int userId = udao.getUserIdByPersonnel(p.getPersonnelId());
                if (userId > 0) {
                    roleName = udao.getRoleName(userId);
                    active = udao.isActiveByPersonnel(p.getPersonnelId()) ? "Yes" : "No";
                }
            } catch (Exception ex) {}
            model.addRow(new Object[] {
                p.getPersonnelId(), p.getFullName(), p.getContactNumber(),
                p.getAddress(), p.getPosition(),
                udao.getUserIdByPersonnel(p.getPersonnelId()) > 0 ? udao.getUserIdByPersonnel(p.getPersonnelId()) + "" : "-",
                roleName, active
            });
        }
    }

    private void loadSelected() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        editingPersonnelId = (Integer) model.getValueAt(row, 0);
        txtName.setText((String) model.getValueAt(row, 1));
        txtContact.setText((String) model.getValueAt(row, 2));
        txtAddress.setText((String) model.getValueAt(row, 3));
        txtPosition.setText((String) model.getValueAt(row, 4));
        txtUsername.setText((String) model.getValueAt(row, 5));
        txtPassword.setText("");
        cmbRole.setSelectedItem(model.getValueAt(row, 6));
    }

    private void save() {
        String name = txtName.getText().trim();
        String contact = txtContact.getText().trim();
        String address = txtAddress.getText().trim();
        String position = txtPosition.getText().trim();
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText().trim();
        String roleName = (String) cmbRole.getSelectedItem();

        if (name.isEmpty() || username.isEmpty()) {
            showMsg("Full Name and Username are required.", false);
            return;
        }

        Personnel p = new Personnel();
        p.setPersonnelId(editingPersonnelId >= 0 ? editingPersonnelId : 0);
        p.setFullName(name);
        p.setContactNumber(contact);
        p.setAddress(address);
        p.setPosition(position);

        boolean created = false;
        if (editingPersonnelId < 0) {
            created = pdao.save(name, contact, address, position);
        } else {
            created = pdao.update(editingPersonnelId, name, contact, address, position);
        }
        if (!created) { showMsg("Save failed.", false); return; }

        int personnelId = editingPersonnelId >= 0 ? editingPersonnelId : pdao.findAll().stream()
            .filter(per -> per.getFullName().equals(name) && per.getContactNumber().equals(contact))
            .findFirst().map(Personnel::getPersonnelId).orElse(-1);
        int userId = udao.getUserIdByPersonnel(personnelId);
        int roleId = rdao.getIdByName(roleName);

        if (userId < 0) {
            if (!udao.createUser(personnelId, username, password.isEmpty() ? "password123" : password, roleId)) {
                showMsg("User account creation failed.", false);
                return;
            }
        } else {
            udao.setRole(userId, roleId);
            if (!password.isEmpty()) udao.updatePassword(userId, password);
        }

        showMsg("Personnel saved.", true);
        clear();
        loadTable();
    }

    private void clear() {
        txtName.setText(""); txtContact.setText(""); txtAddress.setText("");
        txtPosition.setText(""); txtUsername.setText(""); txtPassword.setText("");
        editingPersonnelId = -1;
        table.clearSelection();
    }

    private void toggleActive() {
        int row = table.getSelectedRow();
        if (row < 0) { showMsg("Select a personnel.", false); return; }
        int pid = (Integer) model.getValueAt(row, 0);
        int userId = udao.getUserIdByPersonnel(pid);
        boolean active = "Yes".equals(model.getValueAt(row, 7));
        if (udao.setActive(userId, !active)) {
            showMsg(active ? "Personnel deactivated." : "Personnel activated.", true);
            loadTable();
        }
    }

    private void resetPassword() {
        int row = table.getSelectedRow();
        if (row < 0) { showMsg("Select a personnel.", false); return; }
        int pid = (Integer) model.getValueAt(row, 0);
        int userId = udao.getUserIdByPersonnel(pid);
        String newPass = javax.swing.JOptionPane.showInputDialog(this, "New password:");
        if (newPass == null) return;
        if (udao.updatePassword(userId, newPass)) {
            showMsg("Password reset.", true);
        }
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}

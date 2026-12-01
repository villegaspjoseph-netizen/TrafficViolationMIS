package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.UserService;

public class SettingsPanel extends JPanel {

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

    private PlaceholderTextField txtCurrent, txtNew, txtConfirm;

    public SettingsPanel() {
        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Settings");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        JPanel form = card();
        form.setLayout(new GridLayout(4, 2, 8, 8));

        txtCurrent = new PlaceholderTextField("Current Password");
        txtNew = new PlaceholderTextField("New Password");
        txtConfirm = new PlaceholderTextField("Confirm New Password");

        JButton btnChange = primaryButton("Change Password");

        form.add(new JLabel("Change Your Password"));
        form.add(new JLabel());
        form.add(txtCurrent);
        form.add(txtNew);
        form.add(txtConfirm);
        form.add(btnChange);
        form.add(new JLabel());
        form.add(new JLabel());

        add(form, BorderLayout.NORTH);

        JLabel info = new JLabel("Role-based access is enforced by your assigned role. Contact an Administrator for role changes.");
        info.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        info.setForeground(new Color(100, 116, 139));
        info.setBorder(new EmptyBorder(20, 0, 0, 0));
        add(info, BorderLayout.SOUTH);

        btnChange.addActionListener(e -> changePassword());
    }

    private JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(OFFICIAL_PAPER);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1), new EmptyBorder(14, 14, 14, 14)));
        return p;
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

    private void changePassword() {
        String current = txtCurrent.getText().trim();
        String newPass = txtNew.getText().trim();
        String confirm = txtConfirm.getText().trim();

        if (current.isEmpty() || newPass.isEmpty() || confirm.isEmpty()) {
            showMsg("Please fill in all password fields.", false);
            return;
        }
        if (!newPass.equals(confirm)) {
            showMsg("New password and confirm do not match.", false);
            return;
        }

        int userId = Session.getInstance().getUserId();
        UserService udao = ServiceFactory.getUserService();
        if (!udao.verifyPassword(userId, current)) {
            showMsg("Current password is incorrect.", false);
            return;
        }
        if (udao.updatePassword(userId, newPass)) {
            showMsg("Password changed successfully.", true);
            txtCurrent.setText(""); txtNew.setText(""); txtConfirm.setText("");
        } else {
            showMsg("Password change failed.", false);
        }
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}

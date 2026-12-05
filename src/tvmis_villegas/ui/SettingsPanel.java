package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.PendingAccount;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.UserService;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.AutoTableLoader;
import tvmis_villegas.util.ErrorReporter;

/**
 * Settings screen.
 *
 * <p>Besides the password change form, administrators get the Region XI
 * approval queue: every registration starts PENDING and can only sign in
 * after an administrator approves it here.</p>
 */
public class SettingsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private PlaceholderTextField txtCurrent, txtNew, txtConfirm;
    private DefaultTableModel pendingModel;
    private JTable pendingTable;
    private JLabel pendingCount;

    private AutoTableLoader tableLoader;

    public SettingsPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Settings");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);

        body.add(passwordCard(), BorderLayout.NORTH);
        if (Session.getInstance().isAdministrator()) {
            body.add(pendingCard(), BorderLayout.CENTER);
        }

        JLabel info = new JLabel("Role-based access is enforced by your assigned role. "
                + "TVMIS is exclusive to LTO Region XI \u2013 Davao Region.");
        info.setFont(UiKit.F_SECTION);
        info.setForeground(UiKit.TEXT_MUTED);
        info.setBorder(new EmptyBorder(4, 0, 0, 0));
        body.add(info, BorderLayout.PAGE_END);

        add(body, BorderLayout.CENTER);

        if (Session.getInstance().isAdministrator()) {
            try {
                loadPending();
            } catch (Exception ex) {
                showMsg("Could not load pending registrations.\n" + ex.getMessage(), false);
            }
        }
    }

    private JPanel passwordCard() {
        JPanel form = UiKit.card();
        form.setLayout(new GridLayout(2, 4, 8, 8));

        txtCurrent = UiKit.field("Current Password");
        txtNew = UiKit.field("New Password");
        txtConfirm = UiKit.field("Confirm New Password");
        JButton btnChange = UiKit.primaryButton("Change Password",
            Icons.get(Icons.Kind.SAVE, 16, UiKit.WHITE));
        btnChange.addActionListener(e -> changePassword());

        form.add(UiKit.label("Current Password"));
        form.add(UiKit.label("New Password"));
        form.add(UiKit.label("Confirm New Password"));
        form.add(new JLabel());
        form.add(txtCurrent);
        form.add(txtNew);
        form.add(txtConfirm);
        form.add(btnChange);
        return form;
    }

    private JPanel pendingCard() {
        JPanel card = UiKit.card();
        card.setLayout(new BorderLayout(0, 8));

        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setOpaque(false);
        JPanel headingRow = new JPanel(new BorderLayout(8, 0));
        headingRow.setOpaque(false);
        JLabel heading = new JLabel("Pending Registrations \u2014 LTO Region XI");
        heading.setFont(UiKit.F_SECTION);
        heading.setForeground(UiKit.TEXT_DARK);
        pendingCount = new JLabel("(0)");
        pendingCount.setFont(UiKit.F_FIELD);
        pendingCount.setForeground(UiKit.TEXT_MUTED);
        headingRow.add(new JLabel(Icons.get(Icons.Kind.PERSONNEL, 16, UiKit.NAVY)), BorderLayout.WEST);
        headingRow.add(heading, BorderLayout.CENTER);
        header.add(headingRow, BorderLayout.WEST);
        header.add(pendingCount, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        String[] cols = {"ID", "Full Name", "Employee ID", "Office",
                "Province / City", "Username", "Email", "Registered"};
        pendingModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        pendingTable = new JTable(pendingModel);
        UiKit.styleTable(pendingTable);
        JScrollPane pscroll = new JScrollPane(pendingTable);
        UiKit.styleScroll(pscroll);
        card.add(pscroll, BorderLayout.CENTER);

        // ================= AUTO TABLE LOADER =================
        tableLoader = new AutoTableLoader(this, card, pendingTable, pscroll);
        tableLoader.emptyIcon(Icons.get(Icons.Kind.PERSONNEL, 48, UiKit.SLATE_500))
                .emptyTitle("No pending registrations")
                .emptySubtitle("New account registrations will appear here for approval.")
                .load(() -> {
                    loadPending();
                    return null;
                })
                .refresh();

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnApprove = UiKit.primaryButton("Approve",
            Icons.get(Icons.Kind.SUCCESS, 16, UiKit.WHITE));
        JButton btnReject = UiKit.dangerButton("Reject",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        JButton btnRefresh = UiKit.ghostButton("Refresh",
            Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));
        btnApprove.addActionListener(e -> decide(true));
        btnReject.addActionListener(e -> decide(false));
        btnRefresh.addActionListener(e -> tableLoader.refresh());
        actions.add(btnRefresh);
        actions.add(btnReject);
        actions.add(btnApprove);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private void loadPending() {
        if (pendingModel == null) {
            return;
        }
        pendingModel.setRowCount(0);
        try {
            List<PendingAccount> pending = RegionXiService.listPendingAccounts();
            for (PendingAccount account : pending) {
                String registered = account.getCreatedAt() == null
                        ? "\u2014" : account.getCreatedAt().toString();
                pendingModel.addRow(new Object[]{
                    account.getAccountId(),
                    account.getFullName(),
                    account.getEmployeeNumber(),
                    account.getOfficeName(),
                    account.getLocation(),
                    account.getUsername(),
                    account.getEmail(),
                    registered
                });
            }
            pendingCount.setText("(" + pending.size() + ")");
        } catch (SQLException e) {
            pendingCount.setText("(unavailable)");
            ErrorReporter.unexpected("UI", e);
        }
    }

    private void decide(boolean approve) {
        int row = pendingTable.getSelectedRow();
        if (row < 0) {
            showMsg("Select a pending registration first.", false);
            return;
        }
        int accountId = (Integer) pendingModel.getValueAt(row, 0);
        String name = String.valueOf(pendingModel.getValueAt(row, 1));
        int answer = JOptionPane.showConfirmDialog(this,
                (approve ? "Approve " : "Reject ") + name + "?",
                approve ? "Approve Registration" : "Reject Registration",
                JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        if (approve) {
            RegistrationResult result = RegionXiService.approve(
                accountId, Session.getInstance().getPersonnelId());
            showMsg(result.getMessage(), result.isSuccess());
        } else {
            String reason = JOptionPane.showInputDialog(this,
                "Enter a rejection reason for \"" + name + "\":",
                "Reject Registration", JOptionPane.QUESTION_MESSAGE);
            if (reason == null) return;
            if (reason.trim().isEmpty()) {
                showMsg("A rejection reason is required.", false);
                return;
            }
            RegistrationResult result = RegionXiService.reject(
                accountId, Session.getInstance().getPersonnelId(), reason.trim());
            showMsg(result.getMessage(), result.isSuccess());
        }
        try {
            loadPending();
        } catch (Exception ex) {
            showMsg("Could not reload pending registrations.\n" + ex.getMessage(), false);
        }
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

package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Archive;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ArchiveService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.AutoTableLoader;
import tvmis_villegas.util.ErrorReporter;

public class ArchivesPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private JTable table;
    private DefaultTableModel model;
    private ArchiveService adao = ServiceFactory.getArchiveService();
    private ViolationService vdao = ServiceFactory.getViolationService();

    private AutoTableLoader tableLoader;

    public ArchivesPanel() {
        if (!Session.getInstance().isAdministrator()) {
            add(new JLabel("Administrator access required."));
            return;
        }

        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Archives Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        String[] cols = {"Archive ID", "Violation ID", "Archived At", "Archived By", "Reason", "Restored At"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        add(scroll, BorderLayout.CENTER);

        // ================= AUTO TABLE LOADER =================
        tableLoader = new AutoTableLoader(this, this, table, scroll);
        tableLoader.emptyIcon(Icons.get(Icons.Kind.ARCHIVE, 48, UiKit.SLATE_500))
                .emptyTitle("No archived records found")
                .emptySubtitle("Archive violations from the Violations or Records panels.")
                .load(() -> {
                    loadTable();
                    return null;
                })
                .refresh();

        JPanel btns = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        btns.setBackground(UiKit.GRAY_BG);
        JButton btnArchive = UiKit.primaryButton("Archive Selected Violation");
        JButton btnRestore = UiKit.primaryButton("Restore Selected");
        JButton btnRefresh = UiKit.ghostButton("Refresh");
        btns.add(btnArchive);
        btns.add(btnRestore);
        btns.add(btnRefresh);
        add(btns, BorderLayout.SOUTH);

        // Table load is handled by tableLoader.refresh() above.

        btnArchive.addActionListener(e -> archiveSelected());
        btnRestore.addActionListener(e -> restoreSelected());
        btnRefresh.addActionListener(e -> tableLoader.refresh());
    }


    private void loadTable() {
        model.setRowCount(0);
        try {
            List<Archive> list = adao.findAll();
            if (list != null) {
                for (Archive a : list) {
                    model.addRow(new Object[] {
                        a.getArchiveId(), a.getViolationId(),
                        a.getArchivedAt() != null ? a.getArchivedAt().toString() : "-",
                        a.getArchivedBy() != null ? a.getArchivedBy() : "-",
                        a.getReason() != null ? a.getReason() : "-",
                        a.getRestoredAt() != null ? a.getRestoredAt().toString() : "-"
                    });
                }
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private void archiveSelected() {
        // Get violation from Records/Violations - simplified: prompt for ID
        String idStr = javax.swing.JOptionPane.showInputDialog(this, "Enter Violation ID to archive:");
        if (idStr == null) return;
        try {
            int vid = Integer.parseInt(idStr.trim());
            if (adao.isArchived(vid)) { showMsg("Already archived.", false); return; }
            String reason = javax.swing.JOptionPane.showInputDialog(this, "Archive reason:");
            if (reason == null) return;
            if (adao.archive(vid, Session.getInstance().getPersonnelId(), reason)) {
                vdao.setPaymentStatus(vid, "ARCHIVED");
                showMsg("Violation archived.", true);
                loadTable();
            } else { showMsg("Archive failed.", false); }
        } catch (NumberFormatException e) { showMsg("Invalid ID.", false); }
    }

    private void restoreSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { showMsg("Select an archive to restore.", false); return; }
        int vid = (Integer) model.getValueAt(row, 1);
        if (JOptionPane.showConfirmDialog(this, "Restore this archived violation?") == JOptionPane.YES_OPTION) {
            if (adao.restore(vid, Session.getInstance().getPersonnelId())) {
                vdao.setPaymentStatus(vid, "UNPAID");
                showMsg("Violation restored.", true);
                loadTable();
            } else { showMsg("Restore failed.", false); }
        }
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}

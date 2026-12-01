package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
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

public class ArchivesPanel extends JPanel {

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
    private ArchiveService adao = ServiceFactory.getArchiveService();
    private ViolationService vdao = ServiceFactory.getViolationService();

    public ArchivesPanel() {
        if (!Session.getInstance().isAdministrator()) {
            add(new JLabel("Administrator access required."));
            return;
        }

        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Archives Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        String[] cols = {"Archive ID", "Violation ID", "Archived At", "Archived By", "Reason", "Restored At"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        styleTable(table);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel btns = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        btns.setBackground(GRAY_BG);
        JButton btnArchive = primaryButton("Archive Selected Violation");
        JButton btnRestore = primaryButton("Restore Selected");
        JButton btnRefresh = ghostButton("Refresh");
        btns.add(btnArchive);
        btns.add(btnRestore);
        btns.add(btnRefresh);
        add(btns, BorderLayout.SOUTH);

        loadTable();

        btnArchive.addActionListener(e -> archiveSelected());
        btnRestore.addActionListener(e -> restoreSelected());
        btnRefresh.addActionListener(e -> loadTable());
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

    private void styleTable(JTable table) {
        table.setFont(FONT_BASE);
        table.setRowHeight(30);
        table.getTableHeader().setBackground(NAVY);
        table.getTableHeader().setForeground(WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Archive> list = adao.findAll();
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

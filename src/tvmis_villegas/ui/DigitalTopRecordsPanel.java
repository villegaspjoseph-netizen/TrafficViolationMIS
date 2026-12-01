package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.TopPermitService;

/**
 * Digital T.O.P Records panel.
 * Shows all saved Temporary Operator's Permit records sorted by created date
 * descending (newest first), with a live search field.
 */
public class DigitalTopRecordsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final Color NAVY = new Color(14, 42, 71);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color WHITE = Color.WHITE;
    private static final Color OFFICIAL_PAPER = Color.WHITE;
    private static final Color GRAY_BG = new Color(240, 243, 248);
    private static final Color GRAY_LINE = new Color(222, 226, 232);
    private static final Color TEXT_DARK = new Color(31, 41, 55);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color SLATE_800 = new Color(30, 41, 59);
    private static final Color GREEN = new Color(16, 185, 129);
    private static final Color RED = new Color(239, 68, 68);
    private static final Color AMBER = new Color(245, 158, 11);

    private static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_SMALL_B = new Font("Segoe UI", Font.BOLD, 11);

    private TopPermitService dao = ServiceFactory.getTopPermitService();
    private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private JTextField txtSearch;
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;

    public DigitalTopRecordsPanel() {
        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ============ HEADER ============
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(GRAY_BG);
        header.setBorder(new EmptyBorder(0, 0, 10, 0));

        JLabel title = new JLabel("Digital T.O.P Records");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        header.add(title, BorderLayout.WEST);

        JLabel subtitle = new JLabel("All saved Temporary Operator's Permit records");
        subtitle.setFont(FONT_SMALL);
        subtitle.setForeground(TEXT_MUTED);
        header.add(subtitle, BorderLayout.SOUTH);

        add(header, BorderLayout.NORTH);

        // ============ SEARCH BAR ============
        JPanel searchBar = new JPanel(new BorderLayout(8, 0));
        searchBar.setBackground(GRAY_BG);
        searchBar.setBorder(new EmptyBorder(0, 0, 10, 0));

        JLabel searchIcon = new JLabel("⌕"); // magnifying glass-ish
        searchIcon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 14));
        searchIcon.setForeground(TEXT_MUTED);
        searchBar.add(searchIcon, BorderLayout.WEST);

        txtSearch = new JTextField();
        txtSearch.setFont(FONT_BASE);
        txtSearch.setPreferredSize(new Dimension(320, 34));
        txtSearch.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1),
            new EmptyBorder(4, 8, 4, 8)));
        txtSearch.setToolTipText("Search by permit number, violator name, license no., or plate no.");
        searchBar.add(txtSearch, BorderLayout.CENTER);

        JButton btnRefresh = styleBtn("Refresh", false);
        btnRefresh.setPreferredSize(new Dimension(100, 34));
        searchBar.add(btnRefresh, BorderLayout.EAST);

        add(searchBar, BorderLayout.CENTER);

        // ============ TABLE ============
        String[] cols = {"Permit No.", "Violator", "License No.", "Plate No.", "File No.",
                         "Apprehension Date", "Time", "Redemption Office", "Created"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        table.setFont(FONT_BASE);
        table.setRowHeight(30);
        table.getTableHeader().setFont(FONT_SMALL_B);
        table.getTableHeader().setBackground(NAVY);
        table.getTableHeader().setForeground(WHITE);
        table.setSelectionBackground(new Color(226, 239, 255));
        table.setSelectionForeground(TEXT_DARK);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(false);
        table.setRowSelectionAllowed(true);

        // Center align numeric/date columns
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(
                new CenteredRenderer());
        }

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1),
            new EmptyBorder(2, 2, 2, 2)));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        // ============ ACTIONS ============
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actions.setBackground(GRAY_BG);
        actions.setBorder(new EmptyBorder(8, 0, 0, 0));

        JButton btnDelete = styleBtn("Delete Selected", true);
        btnDelete.setPreferredSize(new Dimension(120, 34));
        btnDelete.addActionListener(e -> deleteSelected());

        JButton btnView = styleBtn("View Details", false);
        btnView.setPreferredSize(new Dimension(110, 34));
        btnView.addActionListener(e -> viewSelected());

        actions.add(btnView);
        actions.add(btnDelete);
        add(actions, BorderLayout.SOUTH);

        // ============ LISTENERS ============
        btnRefresh.addActionListener(e -> loadTable());
        txtSearch.addActionListener(e -> applyFilter());
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
        });

        loadTable();
    }

    private void loadTable() {
        model.setRowCount(0);
        List<TopPermit> list = dao.findAll(); // already ordered by created_at DESC
        for (TopPermit p : list) {
            String dateStr = p.getApprehensionDate() != null
                ? sdf.format(p.getApprehensionDate()) : "-";
            String timeStr = p.getApprehensionTime() != null
                ? p.getApprehensionTime().toString() : "-";
            String createdStr = p.getCreatedAt() != null
                ? sdf.format(p.getCreatedAt()) : "-";

            model.addRow(new Object[] {
                p.getPermitNumber(),
                p.getLastName() + ", " + p.getFirstName()
                    + (p.getMiddleName() != null && !p.getMiddleName().isEmpty()
                        ? " " + p.getMiddleName() : ""),
                p.getLicenseNumber(),
                p.getPlateNo(),
                p.getFileNo(),
                dateStr,
                timeStr,
                p.getRedemptionOffice(),
                createdStr
            });
        }
    }

    private void applyFilter() {
        String text = txtSearch.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(
                javax.swing.RowFilter.regexFilter("(?i)" + text, 0, 1, 2, 3, 4, 7));
        }
    }

    private int getSelectedRow() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return -1;
        }
        return table.convertRowIndexToModel(row);
    }

    private void viewSelected() {
        int modelRow = getSelectedRow();
        if (modelRow < 0) {
            JOptionPane.showMessageDialog(this,
                "Please select a record to view.", "No Selection",
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String permitNo = (String) model.getValueAt(modelRow, 0);
        TopPermit p = dao.findByPermitNumber(permitNo);
        if (p == null) {
            JOptionPane.showMessageDialog(this,
                "Record not found.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style='font-family:Segoe UI;font-size:13px;'>");
        sb.append("<b>Permit No.:</b> ").append(p.getPermitNumber()).append("<br>");
        sb.append("<b>Violator:</b> ").append(p.getLastName()).append(", ")
            .append(p.getFirstName());
        if (p.getMiddleName() != null && !p.getMiddleName().isEmpty()) {
            sb.append(" ").append(p.getMiddleName());
        }
        sb.append("<br>");
        sb.append("<b>Address:</b> ").append(p.getAddress()).append("<br>");
        sb.append("<b>License Type:</b> ").append(p.getLicenseType()).append("<br>");
        sb.append("<b>License No.:</b> ").append(p.getLicenseNumber()).append("<br>");
        sb.append("<b>License Other:</b> ").append(p.getLicenseOther()).append("<br>");
        sb.append("<b>Plate No.:</b> ").append(p.getPlateNo()).append("<br>");
        sb.append("<b>File No.:</b> ").append(p.getFileNo()).append("<br>");
        sb.append("<b>Make and Type:</b> ").append(p.getMakeAndType()).append("<br>");
        sb.append("<b>Engine No.:</b> ").append(p.getEngineNo()).append("<br>");
        sb.append("<b>Chassis No.:</b> ").append(p.getChassisNo()).append("<br>");
        sb.append("<b>Registered Owner:</b> ").append(p.getRegisteredOwner()).append("<br>");
        sb.append("<b>Owner Address:</b> ").append(p.getOwnerAddress()).append("<br>");
        sb.append("<b>Place of Apprehension:</b> ").append(p.getPlaceApprehension()).append("<br>");
        sb.append("<b>Date:</b> ").append(p.getApprehensionDate()).append("<br>");
        sb.append("<b>Time:</b> ").append(p.getApprehensionTime()).append("<br>");
        sb.append("<b>Confiscated Items:</b> ").append(p.getConfiscatedItems()).append("<br>");
        sb.append("<b>Redemption Office:</b> ").append(p.getRedemptionOffice()).append("<br>");
        sb.append("<b>Officer:</b> ").append(p.getOfficerName()).append("<br>");
        sb.append("<b>Dep. ID No.:</b> ").append(p.getDepIdNo()).append("<br>");
        sb.append("<b>Unit/Station:</b> ").append(p.getUnitStation()).append("<br>");
        sb.append("<b>Notes:</b> ").append(p.getNotesRemarks()).append("<br>");
        sb.append("<b>Created:</b> ").append(p.getCreatedAt()).append("<br>");
        sb.append("</body></html>");

        JTextArea area = new JTextArea(sb.toString().replace("<html><body style='font-family:Segoe UI;font-size:13px;'>", ""));
        area.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(WHITE);
        area.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane areaScroll = new JScrollPane(area);
        areaScroll.setPreferredSize(new Dimension(560, 420));
        JOptionPane.showMessageDialog(this, areaScroll,
            "T.O.P Record Details - " + p.getPermitNumber(),
            JOptionPane.PLAIN_MESSAGE);
    }

    private void deleteSelected() {
        int modelRow = getSelectedRow();
        if (modelRow < 0) {
            JOptionPane.showMessageDialog(this,
                "Please select a record to delete.", "No Selection",
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String permitNo = (String) model.getValueAt(modelRow, 0);
        String violator = (String) model.getValueAt(modelRow, 1);

        int confirm = JOptionPane.showConfirmDialog(this,
            "Delete T.O.P record " + permitNo + " (" + violator + ")?\n" +
            "This cannot be undone.",
            "Confirm Delete", JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        TopPermit p = dao.findByPermitNumber(permitNo);
        if (p != null) {
            // Delete violations first (FK), then permit
            try {
                java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
                java.sql.PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM top_violations WHERE top_permit_id = ?");
                ps.setInt(1, p.getTopPermitId());
                ps.executeUpdate();
                ps = conn.prepareStatement(
                    "DELETE FROM top_permits WHERE top_permit_id = ?");
                ps.setInt(1, p.getTopPermitId());
                ps.executeUpdate();
                conn.close();
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this,
                    "Delete failed: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            loadTable();
            applyFilter();
            JOptionPane.showMessageDialog(this,
                "Record deleted successfully.", "Deleted",
                JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private JButton styleBtn(String text, boolean primary) {
        JButton b = new JButton(text);
        b.setFont(FONT_SMALL_B);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new java.awt.Insets(5, 14, 5, 14));
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        if (primary) {
            b.setBackground(ROYAL);
            b.setForeground(WHITE);
        } else {
            b.setBackground(new Color(30, 41, 59, 120));
            b.setForeground(WHITE);
            b.setBorder(BorderFactory.createLineBorder(new Color(30, 41, 59), 1));
        }
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                b.setBackground(primary ? new Color(29, 78, 216) : new Color(30, 41, 59));
            }
            public void mouseExited(java.awt.event.MouseEvent e) {
                b.setBackground(primary ? ROYAL : new Color(30, 41, 59, 120));
            }
        });
        return b;
    }

    /**
     * Centered cell renderer.
     */
    private static class CenteredRenderer extends javax.swing.table.DefaultTableCellRenderer {
        CenteredRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }
    }
}

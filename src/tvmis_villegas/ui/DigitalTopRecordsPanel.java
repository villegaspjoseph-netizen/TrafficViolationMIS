package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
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
import javax.swing.JTextPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.TopPermitService;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.ui.UiKit;
import tvmis_villegas.ui.Icons;

/**
 * Digital T.O.P Records panel.
 * Shows all saved Temporary Operator's Permit records sorted by created date
 * descending (newest first), with a live search field.
 */
import tvmis_villegas.util.ErrorReporter;
public class DigitalTopRecordsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private TopPermitService dao = ServiceFactory.getTopPermitService();
    private final VehicleService vehDao = ServiceFactory.getVehicleService();
    private final ViolationService vioDao = ServiceFactory.getViolationService();
    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private JTextField txtSearch;
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;

    /** Callback from MainApp to navigate to the Digital T.O.P. card. */
    private java.lang.Runnable onGenerateTop;

    public DigitalTopRecordsPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ============ HEADER ============
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(UiKit.SLATE_100);
        header.setBorder(new EmptyBorder(0, 0, 10, 0));

        JLabel title = new JLabel("Digital T.O.P Records");
        title.setFont(UiKit.lato(Font.BOLD, 18f));
        title.setForeground(UiKit.TEXT_DARK);
        header.add(title, BorderLayout.WEST);

        JLabel subtitle = new JLabel("All saved Temporary Operator's Permit records");
        subtitle.setFont(UiKit.lato(Font.PLAIN, 11f));
        subtitle.setForeground(UiKit.TEXT_MUTED);
        header.add(subtitle, BorderLayout.SOUTH);

        // ============ SEARCH BAR (fixed-height row) ============
        JPanel searchBar = new JPanel(new BorderLayout(8, 0));
        searchBar.setBackground(UiKit.SLATE_100);
        searchBar.setBorder(new EmptyBorder(0, 0, 6, 0));

        txtSearch = UiKit.field("Search by permit number, violator, license, or plate...");
        txtSearch.setColumns(30);
        txtSearch.setToolTipText("Search by permit number, violator name, license no., or plate no.");

        JButton btnRefresh = UiKit.ghostButton("Refresh");
        searchBar.add(txtSearch, BorderLayout.CENTER);
        searchBar.add(btnRefresh, BorderLayout.EAST);

        // ============ SUMMARY STAT CARDS ============
        JPanel statsPanel = new JPanel(new java.awt.GridLayout(1, 5, 12, 12));
        statsPanel.setBackground(UiKit.SLATE_100);
        statsPanel.setBorder(new EmptyBorder(0, 0, 12, 0));

        Object[] card1 = UiKit.statCardWithValue("Total Registered Violators",
            String.valueOf(violDao.findAll().size()), UiKit.SLATE_900);
        Object[] card2 = UiKit.statCardWithValue("Total Registered Vehicles",
            String.valueOf(vehDao.findAll().size()), UiKit.SLATE_700);
        Object[] card3 = UiKit.statCardWithValue("Total Recorded Violations",
            String.valueOf(vioDao.findAll().size()), UiKit.LTO_BLUE);
        Object[] card4 = UiKit.statCardWithValue("Total Generated T.O.P.s",
            String.valueOf(dao.findAll().size()), UiKit.EMERALD_700);
        Object[] card5 = UiKit.statCardWithValue("Archived Records",
            String.valueOf(vioDao.getArchivedViolationsCount()), UiKit.RED_800);

        statsPanel.add((JPanel) card1[0]);
        statsPanel.add((JPanel) card2[0]);
        statsPanel.add((JPanel) card3[0]);
        statsPanel.add((JPanel) card4[0]);
        statsPanel.add((JPanel) card5[0]);

        // Header + search stack below stat cards
        JPanel top = new JPanel(new BorderLayout(0, 0));
        top.setBackground(UiKit.SLATE_100);
        top.add(header, BorderLayout.NORTH);
        top.add(searchBar, BorderLayout.CENTER);

        // Combine stats + header/search into north container
        JPanel northContainer = new JPanel(new BorderLayout(0, 0));
        northContainer.setBackground(UiKit.SLATE_100);
        northContainer.add(statsPanel, BorderLayout.NORTH);
        northContainer.add(top, BorderLayout.SOUTH);
        add(northContainer, BorderLayout.NORTH);

        // ============ TABLE ============
        String[] cols = {"T.O.P. Reference", "Apprehension ID", "Violator Name", "License Number",
                         "Plate Number", "Violation", "Fine Amount", "Date Issued", "T.O.P. Status",
                         "Issuing Officer", "LTO Office"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        UiKit.styleTable(table);   // Lato 13, rowHeight 32, navy header, zebra striping, center-aligned cells
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(2, 2, 2, 2)));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        // ============ ACTIONS ============
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actions.setBackground(UiKit.SLATE_100);
        actions.setBorder(new EmptyBorder(8, 0, 0, 0));

        JButton btnView = UiKit.ghostButton("View Details",
            Icons.get(Icons.Kind.DOCUMENT, 16, UiKit.TEXT_DARK));
        btnView.addActionListener(e -> viewSelected());

        JButton btnGenerateTop = UiKit.primaryButton("Generate T.O.P.",
            Icons.get(Icons.Kind.TOP_PERMIT, 16, UiKit.WHITE));
        btnGenerateTop.addActionListener(e -> generateTopFromSelected());

        JButton btnDelete = UiKit.dangerButton("Delete Selected",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnDelete.addActionListener(e -> deleteSelected());

        actions.add(btnView);
        actions.add(btnGenerateTop);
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

    /** Sets the navigation callback used by the "Generate T.O.P." button. */
    public void setNavigator(java.lang.Runnable navigate) {
        this.onGenerateTop = navigate;
    }

    /** (Re)loads the T.O.P. records table from the database. Public so the
     *  Digital T.O.P. Generator panel can refresh it after generating a new T.O.P. */
    public void loadTable() {
        model.setRowCount(0);
        List<TopPermit> list = dao.findAll(); // already ordered by created_at DESC
        for (TopPermit p : list) {
            String dateStr = p.getApprehensionDate() != null
                ? sdf.format(p.getApprehensionDate()) : "-";

            // Resolve the first linked violation to pull in offense, violator and fine details
            String violationIdStr = "\u2014";
            String violationDesc = "\u2014";
            double fineAmount = 0;
            String licenseNumber = "\u2014";
            String violatorName = "\u2014";

            List<Object[]> vios = dao.listViolations(p.getTopPermitId());
            if (!vios.isEmpty()) {
                Object[] v = vios.get(0);
                violationIdStr = String.valueOf(v[0]);
                violationDesc = v[1] == null ? "\u2014" : String.valueOf(v[1]);
                if (v[2] != null) fineAmount = ((java.math.BigDecimal) v[2]).doubleValue();

                try {
                    int vid = Integer.parseInt(violationIdStr);
                    Violation violation = vioDao.findById(vid);
                    if (violation != null) {
                        Violator viol = violDao.findById(violation.getViolatorId());
                        if (viol != null) {
                            licenseNumber = viol.getLicenseNumber();
                            if (licenseNumber.isEmpty()) licenseNumber = "\u2014";
                            violatorName = viol.getFullName();
                            if (violatorName.isEmpty()) violatorName = "\u2014";
                        }
                    }
                } catch (Exception ex) {
                    ErrorReporter.unexpected("UI", ex);
                }
            }

            String payStatus = p.getPaymentStatus();
            if (payStatus == null || payStatus.isEmpty()) payStatus = "UNPAID";

            model.addRow(new Object[] {
                p.getPermitNumber(),
                violationIdStr,
                violatorName,
                licenseNumber,
                p.getPlateNo(),
                violationDesc,
                fineAmount > 0 ? String.format("₱%.2f", fineAmount) : "₱0.00",
                dateStr,
                payStatus,
                p.getOfficerName() != null && !p.getOfficerName().isEmpty()
                    ? p.getOfficerName() : "\u2014",
                p.getRedemptionOffice() != null && !p.getRedemptionOffice().isEmpty()
                    ? p.getRedemptionOffice() : "\u2014"
            });
        }
    }

    private void applyFilter() {
        String text = txtSearch.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(
                javax.swing.RowFilter.regexFilter("(?i)" + text, 0, 1, 2, 3, 4, 5, 6, 7, 8));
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
        sb.append("<b>Permit No.:</b> ").append(nullSafe(p.getPermitNumber())).append("<br>");
        sb.append("<b>Violator:</b> ").append(nullSafe(p.getLastName())).append(", ")
            .append(nullSafe(p.getFirstName()));
        if (nullSafe(p.getMiddleName()).length() > 0) {
            sb.append(" ").append(nullSafe(p.getMiddleName()));
        }
        sb.append("<br>");
        sb.append("<b>Address:</b> ").append(nullSafe(p.getAddress())).append("<br>");
        sb.append("<b>License Type:</b> ").append(nullSafe(p.getLicenseType())).append("<br>");
        sb.append("<b>License No.:</b> ").append(nullSafe(p.getLicenseNumber())).append("<br>");
        sb.append("<b>License Other:</b> ").append(nullSafe(p.getLicenseOther())).append("<br>");
        sb.append("<b>Plate No.:</b> ").append(nullSafe(p.getPlateNo())).append("<br>");
        sb.append("<b>File No.:</b> ").append(nullSafe(p.getFileNo())).append("<br>");
        sb.append("<b>Make and Type:</b> ").append(nullSafe(p.getMakeAndType())).append("<br>");
        sb.append("<b>Engine No.:</b> ").append(nullSafe(p.getEngineNo())).append("<br>");
        sb.append("<b>Chassis No.:</b> ").append(nullSafe(p.getChassisNo())).append("<br>");
        sb.append("<b>Registered Owner:</b> ").append(nullSafe(p.getRegisteredOwner())).append("<br>");
        sb.append("<b>Owner Address:</b> ").append(nullSafe(p.getOwnerAddress())).append("<br>");
        sb.append("<b>Place of Apprehension:</b> ").append(nullSafe(p.getPlaceApprehension())).append("<br>");
        sb.append("<b>Date:</b> ").append(nullSafe(p.getApprehensionDate())).append("<br>");
        sb.append("<b>Time:</b> ").append(nullSafe(p.getApprehensionTime())).append("<br>");
        sb.append("<b>Confiscated Items:</b> ").append(nullSafe(p.getConfiscatedItems())).append("<br>");
        sb.append("<b>Redemption Office:</b> ").append(nullSafe(p.getRedemptionOffice())).append("<br>");
        sb.append("<b>Officer:</b> ").append(nullSafe(p.getOfficerName())).append("<br>");
        sb.append("<b>Dep. ID No.:</b> ").append(nullSafe(p.getDepIdNo())).append("<br>");
        sb.append("<b>Unit/Station:</b> ").append(nullSafe(p.getUnitStation())).append("<br>");
        sb.append("<b>Notes:</b> ").append(nullSafe(p.getNotesRemarks())).append("<br>");
        sb.append("<b>Created:</b> ").append(nullSafe(p.getCreatedAt())).append("<br>");
        sb.append("<b>Payment Reference:</b> ").append(nullSafe(p.getPaymentReference())).append("<br>");
        sb.append("<b>Payment Status:</b> ").append(nullSafe(p.getPaymentStatus())).append("<br>");
        sb.append("<br><b>Violations:</b><br>");
        List<Object[]> vios = dao.listViolations(p.getTopPermitId());
        if (vios.isEmpty()) {
            sb.append("None recorded.<br>");
        } else {
            sb.append("<table border='0' cellpadding='2' cellspacing='0'>");
            double total = 0;
            for (Object[] v : vios) {
                String code = String.valueOf(v[0]);
                String desc = v[1] == null ? "—" : String.valueOf(v[1]);
                double fine = v[2] == null ? 0 : ((java.math.BigDecimal) v[2]).doubleValue();
                total += fine;
                sb.append("<tr><td style='padding-right:10px'><b>").append(code).append("</b></td>")
                    .append("<td style='padding-right:10px'>").append(desc).append("</td>")
                    .append("<td style='text-align:right'>₱ ").append(String.format("%.2f", fine)).append("</td></tr>");
            }
            sb.append("<tr><td></td><td><b>Total</b></td><td style='text-align:right'><b>₱ ")
                .append(String.format("%.2f", total)).append("</b></td></tr>");
            sb.append("</table>");
        }
        sb.append("</body></html>");

        JTextPane pane = new JTextPane();
        pane.setContentType("text/html");
        pane.setText(sb.toString());
        pane.setEditable(false);
        pane.setBackground(UiKit.WHITE);
        pane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane areaScroll = new JScrollPane(pane);
        areaScroll.setPreferredSize(new Dimension(560, 420));
        JOptionPane.showMessageDialog(this, areaScroll,
            "T.O.P Record Details - " + nullSafe(p.getPermitNumber()),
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
            boolean ok = dao.deleteViolations(p.getTopPermitId())
                && dao.delete(p.getTopPermitId());
            if (!ok) {
                JOptionPane.showMessageDialog(this,
                    "Delete failed.", "Error",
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

    /** Generates a Digital T.O.P. from the selected violation record and navigates to Panel 4. */
    private void generateTopFromSelected() {
        int modelRow = getSelectedRow();
        if (modelRow < 0) {
            javax.swing.JOptionPane.showMessageDialog(this,
                "Please select a record to generate a T.O.P.", "No Selection",
                javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String permitNo = (String) model.getValueAt(modelRow, 0);
        TopPermit p = dao.findByPermitNumber(permitNo);
        if (p == null) {
            javax.swing.JOptionPane.showMessageDialog(this,
                "Record not found.", "Error",
                javax.swing.JOptionPane.ERROR_MESSAGE);
            return;
        }
        // Look up the violation(s) linked to this TopPermit record
        List<Object[]> vios = dao.listViolations(p.getTopPermitId());
        if (vios == null || vios.isEmpty()) {
            javax.swing.JOptionPane.showMessageDialog(this,
                "No violation linked to this record. Cannot generate T.O.P.", "No Violation",
                javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        // Use the first violation's ID to auto-populate Panel 4
        Integer violationId = null;
        try {
            violationId = ((java.math.BigDecimal) vios.get(0)[0]).intValue();
        } catch (Exception ex) {
            // Try as Integer directly
            violationId = ((Number) vios.get(0)[0]).intValue();
        }
        ViolationContext.selectedViolationId = violationId;
        if (onGenerateTop != null) {
            onGenerateTop.run();
        } else {
            javax.swing.JOptionPane.showMessageDialog(this,
                "Navigation not configured.", "Error",
                javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Returns "-" when value is null, otherwise the string value (null-safe). */
    private static String nullSafe(Object v) {
        return v == null ? "\u2014" : String.valueOf(v);
    }
}

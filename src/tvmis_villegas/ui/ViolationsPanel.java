package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violator;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.ViolationType;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.util.ErrorReporter;

/**
 * Violation Records — simple search bar + table view of issued violations.
 * Each authenticated user sees their own issued violations by default
 * (checkbox default-on); unchecking shows all violations across the system.
 */
public class ViolationsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ViolationService dao = ServiceFactory.getViolationService();
    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private final VehicleService vhDao = ServiceFactory.getVehicleService();
    private final ViolationTypeService vtDao = ServiceFactory.getViolationTypeService();

    // Show only violations issued by the logged-in user
    private boolean showMyIssuedOnly;

    // UI fields
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField txtSearch;
    private JCheckBox chkMyIssued;

    public ViolationsPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        boolean isEnforcer = Session.getInstance().isEnforcer()
            || Session.getInstance().isFieldOfficer();
        showMyIssuedOnly = isEnforcer;

        // Header
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel title = new JLabel("Violation Records");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.SLATE_900);
        JLabel subtitle = new JLabel("All issued traffic violation citations — LTO Region XI");
        subtitle.setFont(UiKit.F_PAGE_SUB);
        subtitle.setForeground(UiKit.SLATE_500);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // Search + filter row
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        txtSearch = UiKit.field("search violator, plate, type…");
        txtSearch.setPreferredSize(new Dimension(340, 36));

        chkMyIssued = new JCheckBox("Show only my issued violations");
        chkMyIssued.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 12f));
        chkMyIssued.setOpaque(false);
        chkMyIssued.setFocusPainted(false);
        chkMyIssued.setSelected(isEnforcer);
        chkMyIssued.addItemListener(e -> {
            showMyIssuedOnly = chkMyIssued.isSelected();
            loadTable();
        });

        toolbar.add(txtSearch);
        toolbar.add(chkMyIssued);
        add(toolbar, BorderLayout.NORTH);

        // Table: Violator info | Vehicle info | Violation info
        String[] cols = {"ID", "Violator", "License No.", "Vehicle Plate", "Type",
            "Offense", "Fine", "Date", "Location", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        UiKit.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(160);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(140);
        table.getColumnModel().getColumn(5).setPreferredWidth(70);
        table.getColumnModel().getColumn(5).setCellRenderer(new OffenseNumberRenderer());
        table.getColumnModel().getColumn(6).setPreferredWidth(100);
        table.getColumnModel().getColumn(7).setPreferredWidth(100);
        table.getColumnModel().getColumn(8).setPreferredWidth(180);
        table.getColumnModel().getColumn(9).setCellRenderer(new StatusBadgeRenderer());
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        add(scroll, BorderLayout.CENTER);

        // Search filter
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterTable(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterTable(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterTable(); }
        });

        loadTable();
    }

    /* ===================== Table Loading ===================== */

    private void loadTable() {
        model.setRowCount(0);
        int myPersonnelId = Session.getInstance().getPersonnelId();

        try {
            List<Violation> list = dao.findAll();
            for (Violation v : list) {
                if (showMyIssuedOnly && v.getPersonnelId() != myPersonnelId) {
                    continue;
                }

                String violatorName = resolveViolatorName(v.getViolatorId());
                String licenseNo = resolveViolatorLicense(v.getViolatorId());
                String plate = resolvePlate(v.getVehicleId() != null ? v.getVehicleId() : 0);
                String typeCode = resolveTypeCode(v.getViolationTypeId());
                int offenseNumber = v.getOffenseNumber();
                String offenseLabel = offenseNumber == 1 ? "1st"
                    : offenseNumber == 2 ? "2nd"
                    : offenseNumber == 3 ? "3rd"
                    : offenseNumber + "th";

                model.addRow(new Object[]{
                        v.getViolationId(), violatorName, licenseNo, plate, typeCode,
                        offenseLabel,
                        String.format("₱ %.2f", v.getFineAmount()),
                        v.getViolationDate().toString().substring(0, 10),
                        v.getViolationLocation(), v.getPaymentStatus()
                });
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private void filterTable() {
        String q = txtSearch.getText().trim();
        if (q.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
        }
        table.clearSelection();
    }

    /* ===================== Helpers ===================== */

    private String resolveViolatorName(int id) {
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                if (v.getViolatorId() == id) return v.getFullName();
            }
        } catch (Exception ignored) {}
        return "#" + id;
    }

    private String resolveViolatorLicense(int id) {
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                if (v.getViolatorId() == id) return v.getLicenseNumber();
            }
        } catch (Exception ignored) {}
        return "—";
    }

    private String resolvePlate(int vehicleId) {
        try {
            List<Vehicle> list = vhDao.findAll();
            for (Vehicle v : list) {
                if (v.getVehicleId() == vehicleId) return v.getPlateNumber();
            }
        } catch (Exception ignored) {}
        return "—";
    }

    private String resolveTypeCode(int typeId) {
        try {
            List<ViolationType> list = vtDao.findAll();
            for (ViolationType vt : list) {
                if (vt.getViolationTypeId() == typeId) return vt.getViolationCode();
            }
        } catch (Exception ignored) {}
        return "—";
    }

    /* ===================== Renderers ===================== */

    /**
     * Offense number as a bold pill — repeat offenses (2nd, 3rd+) in red.
     */
    private static class OffenseNumberRenderer extends javax.swing.table.DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value,
                    selected, focused, row, column);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(UiKit.F_TABLE.deriveFont(Font.BOLD, 12f));
            label.setBorder(new EmptyBorder(3, 10, 3, 10));
            String text = value == null ? "" : value.toString();
            if (text.startsWith("2") || text.startsWith("3")) {
                label.setForeground(UiKit.LTO_RED);
            } else {
                label.setForeground(UiKit.EMERALD_700);
            }
            if (selected) {
                label.setBackground(new Color(235, 245, 255));
            } else {
                label.setBackground(row % 2 == 0 ? UiKit.WHITE : UiKit.SLATE_50);
            }
            label.setOpaque(true);
            return label;
        }
    }

    /**
     * Status as a pill badge.
     */
    private static class StatusBadgeRenderer extends javax.swing.table.DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            String s = value == null ? "" : value.toString().toUpperCase();
            JLabel badge = UiKit.statusBadge(s);
            badge.setHorizontalAlignment(SwingConstants.CENTER);
            badge.setOpaque(true);
            badge.setBorder(new EmptyBorder(3, 10, 3, 10));
            return badge;
        }
    }
}

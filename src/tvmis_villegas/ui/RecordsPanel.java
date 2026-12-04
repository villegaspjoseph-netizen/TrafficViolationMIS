package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.Violator;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.ViolationType;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.util.ErrorReporter;

public class RecordsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private PlaceholderTextField txtSearch;
    private JComboBox<String> cmbPaymentFilter;
    private JTable table;
    private DefaultTableModel model;
    private ViolationService vdao = ServiceFactory.getViolationService();
    private ViolatorService violDao = ServiceFactory.getViolatorService();
    private VehicleService vhdao = ServiceFactory.getVehicleService();
    private ViolationTypeService vtdao = ServiceFactory.getViolationTypeService();

    public RecordsPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Records Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // Search toolbar — fixed-height row; the table below absorbs the
        // remaining height (a CENTER-placed row was stretching the field).
        JPanel search = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        search.setBackground(UiKit.GRAY_BG);
        search.setBorder(new EmptyBorder(0, 0, 4, 0));
        txtSearch = UiKit.field("Search violations by ID, name, or license...");
        txtSearch.setColumns(28);
        JButton btnSearch = UiKit.primaryButton("Search");
        JButton btnShowAll = UiKit.ghostButton("Show All");
        search.add(UiKit.label("Search:"));
        search.add(txtSearch);
        search.add(btnSearch);
        search.add(btnShowAll);

        JPanel payFilterWrap = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        payFilterWrap.setBackground(UiKit.GRAY_BG);
        payFilterWrap.setBorder(new EmptyBorder(4, 0, 4, 0));
        payFilterWrap.add(UiKit.label("Filter by Payment Status:"));
        cmbPaymentFilter = new JComboBox<>(new String[]{"All", "UNPAID", "PARTIAL", "PAID"});
        cmbPaymentFilter.setFont(UiKit.F_FIELD);
        UiKit.setFieldHeight(cmbPaymentFilter);
        payFilterWrap.add(cmbPaymentFilter);
        search.add(payFilterWrap);

        cmbPaymentFilter.addActionListener(e -> applyFilters());
        txtSearch.addActionListener(e -> applyFilters());

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(UiKit.GRAY_BG);
        top.add(title, BorderLayout.NORTH);
        top.add(search, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        String[] cols = {"ID", "Violator", "Plate", "Type", "Fine", "Location", "Date", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        add(scroll, BorderLayout.CENTER);

        loadTable();

        btnSearch.addActionListener(e -> applyFilters());
        btnShowAll.addActionListener(e -> { txtSearch.setText(""); cmbPaymentFilter.setSelectedIndex(0); loadTable(); });
    }


    private String[] rowFor(Violation v) {
        String violator = "", plate = "", type = "";
        try {
            Violator vo = violDao.findById(v.getViolatorId());
            if (vo != null) violator = vo.getFullName();
            if (v.getVehicleId() != null) {
                Vehicle ve = vhdao.findById(v.getVehicleId());
                if (ve != null) plate = ve.getPlateNumber();
            }
            ViolationType vt = vtdao.findById(v.getViolationTypeId());
            if (vt != null) type = vt.getDescription();
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        return new String[] {
            String.valueOf(v.getViolationId()), violator, plate, type,
            String.format("₱%.2f", v.getFineAmount()),
            v.getViolationLocation(),
            v.getViolationDate() != null ? v.getViolationDate().toString() : "-",
            v.getPaymentStatus()
        };
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Violation> list = vdao.findAll();
        for (Violation v : list) model.addRow(rowFor(v));
    }

    private void search() {
        String kw = txtSearch.getText().trim();
        if (kw.isEmpty()) { loadTable(); return; }
        model.setRowCount(0);
        List<Violation> list = vdao.search(kw);
        for (Violation v : list) model.addRow(rowFor(v));
    }

    private void applyFilters() {
        String kw = txtSearch.getText().trim();
        String status = (String) cmbPaymentFilter.getSelectedItem();
        model.setRowCount(0);
        List<Violation> list;
        if (kw.isEmpty()) {
            list = vdao.findAll();
        } else {
            list = vdao.search(kw);
        }
        for (Violation v : list) {
            if (!"All".equals(status) && !status.equals(v.getPaymentStatus())) continue;
            model.addRow(rowFor(v));
        }
    }
}

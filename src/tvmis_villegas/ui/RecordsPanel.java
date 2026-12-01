package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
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

public class RecordsPanel extends JPanel {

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

    private PlaceholderTextField txtSearch;
    private JTable table;
    private DefaultTableModel model;
    private ViolationService vdao = ServiceFactory.getViolationService();
    private ViolatorService violDao = ServiceFactory.getViolatorService();
    private VehicleService vhdao = ServiceFactory.getVehicleService();
    private ViolationTypeService vtdao = ServiceFactory.getViolationTypeService();

    public RecordsPanel() {
        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Records Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        JPanel search = new JPanel(new BorderLayout(8, 0));
        search.setBackground(GRAY_BG);
        search.setBorder(new EmptyBorder(0, 0, 10, 0));
        txtSearch = new PlaceholderTextField("Search violations by ID, name, or license...");
        JButton btnSearch = primaryButton("Search");
        JButton btnShowAll = ghostButton("Show All");
        search.add(new JLabel("Search:"), BorderLayout.WEST);
        search.add(txtSearch, BorderLayout.CENTER);
        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));
        right.setBackground(GRAY_BG);
        right.add(btnSearch);
        right.add(btnShowAll);
        search.add(right, BorderLayout.EAST);
        add(search, BorderLayout.CENTER);

        String[] cols = {"ID", "Violator", "Plate", "Type", "Fine", "Location", "Date", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        styleTable(table);
        add(new JScrollPane(table), BorderLayout.SOUTH);

        loadTable();

        btnSearch.addActionListener(e -> search());
        btnShowAll.addActionListener(e -> { txtSearch.setText(""); loadTable(); });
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
        } catch (Exception e) {}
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
}

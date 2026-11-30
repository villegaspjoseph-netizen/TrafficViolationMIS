package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.dao.VehicleDAO;
import tvmis_villegas.dao.ViolatorDAO;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violator;

public class VehiclePanel extends JPanel {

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
    private JTextField txtPlate, txtType, txtBrand, txtModel, txtColor;
    private javax.swing.JComboBox<String> cmbViolator;
    private JTable table;
    private DefaultTableModel model;
    private VehicleDAO dao = new VehicleDAO();
    private ViolatorDAO vdao = new ViolatorDAO();
    private int editingId = -1;

    public VehiclePanel() {
        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Vehicle Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        JPanel form = card();
        form.setLayout(new GridLayout(2, 6, 8, 8));

        txtPlate = field("Plate Number");
        txtType = field("Vehicle Type (e.g. MC)");
        txtBrand = field("Brand");
        txtModel = field("Model");
        txtColor = field("Color");

        cmbViolator = new javax.swing.JComboBox<>();
        loadViolators();

        JButton btnSave = primaryButton("Save Vehicle");
        JButton btnClear = ghostButton("Clear");
        JButton btnDel = dangerButton("Deactivate");

        form.add(new JLabel("Owner:"));
        form.add(cmbViolator);
        form.add(txtPlate);
        form.add(txtType);
        form.add(txtBrand);
        form.add(txtModel);
        form.add(txtColor);
        form.add(btnSave);
        form.add(btnClear);
        form.add(btnDel);
        form.add(new JLabel()); form.add(new JLabel());

        add(form, BorderLayout.NORTH);

        JPanel search = new JPanel(new BorderLayout(8, 0));
        search.setBackground(GRAY_BG);
        search.setBorder(new EmptyBorder(10, 0, 0, 0));
        txtSearch = new PlaceholderTextField("Search by plate number...");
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

        String[] cols = {"ID", "Plate No.", "Type", "Brand", "Model", "Color", "Owner", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        styleTable(table);
        add(new JScrollPane(table), BorderLayout.SOUTH);

        loadTable();

        btnSave.addActionListener(e -> save());
        btnClear.addActionListener(e -> clear());
        btnDel.addActionListener(e -> deactivate());
        btnSearch.addActionListener(e -> search());
        btnShowAll.addActionListener(e -> { txtSearch.setText(""); loadTable(); });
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

    private void loadViolators() {
        cmbViolator.removeAllItems();
        try {
            List<Violator> list = vdao.listAll();
            for (Violator v : list) {
                cmbViolator.addItem(v.getViolatorId() + " - " + v.getFullName());
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Vehicle> list = dao.listAll();
        for (Vehicle v : list) {
            String owner = "";
            try {
                Violator vo = vdao.findById(v.getViolatorId());
                if (vo != null) owner = vo.getFullName();
            } catch (Exception e) {}
            model.addRow(new Object[] {
                v.getVehicleId(), v.getPlateNumber(), v.getVehicleType(),
                v.getBrand(), v.getModel(), v.getColor(), owner, v.isActive() ? "Active" : "Inactive"
            });
        }
    }

    private void search() {
        String kw = txtSearch.getText().trim();
        if (kw.isEmpty()) { loadTable(); return; }
        model.setRowCount(0);
        List<Vehicle> list = dao.search(kw);
        for (Vehicle v : list) {
            String owner = "";
            try {
                Violator vo = vdao.findById(v.getViolatorId());
                if (vo != null) owner = vo.getFullName();
            } catch (Exception e) {}
            model.addRow(new Object[] {
                v.getVehicleId(), v.getPlateNumber(), v.getVehicleType(),
                v.getBrand(), v.getModel(), v.getColor(), owner, v.isActive() ? "Active" : "Inactive"
            });
        }
    }

    private void save() {
        String plate = txtPlate.getText().trim();
        String type = txtType.getText().trim();
        String brand = txtBrand.getText().trim();
        String model = txtModel.getText().trim();
        String color = txtColor.getText().trim();

        if (plate.isEmpty()) {
            showMsg("Plate Number is required.", false);
            return;
        }

        int violatorId = 0;
        try {
            String sel = (String) cmbViolator.getSelectedItem();
            violatorId = Integer.parseInt(sel.split(" - ")[0]);
        } catch (Exception e) {
            showMsg("Please select a valid owner.", false);
            return;
        }

        if (editingId >= 0) {
            if (dao.plateExists(plate, editingId)) { showMsg("Plate number already exists.", false); return; }
            Vehicle v = new Vehicle();
            v.setVehicleId(editingId);
            v.setViolatorId(violatorId);
            v.setPlateNumber(plate);
            v.setVehicleType(type);
            v.setBrand(brand);
            v.setModel(model);
            v.setColor(color);
            v.setActive(true);
            if (dao.update(v)) { showMsg("Vehicle updated.", true); editingId = -1; clear(); loadTable(); }
            else { showMsg("Update failed.", false); }
        } else {
            if (dao.plateExists(plate, 0)) { showMsg("Plate number already exists.", false); return; }
            Vehicle v = new Vehicle();
            v.setViolatorId(violatorId);
            v.setPlateNumber(plate);
            v.setVehicleType(type);
            v.setBrand(brand);
            v.setModel(model);
            v.setColor(color);
            v.setActive(true);
            if (dao.create(v)) { showMsg("Vehicle added.", true); clear(); loadTable(); }
            else { showMsg("Add failed.", false); }
        }
    }

    private void clear() {
        txtPlate.setText(""); txtType.setText(""); txtBrand.setText(""); txtModel.setText(""); txtColor.setText("");
        editingId = -1;
    }

    private void deactivate() {
        int row = table.getSelectedRow();
        if (row < 0) { showMsg("Select a vehicle to deactivate.", false); return; }
        int id = (Integer) model.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this, "Deactivate this vehicle?") == JOptionPane.YES_OPTION) {
            if (dao.deactivate(id)) { showMsg("Vehicle deactivated.", true); loadTable(); }
        }
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}

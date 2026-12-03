package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolatorService;

public class VehiclePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private PlaceholderTextField txtSearch;
    private JTextField txtPlate, txtType, txtBrand, txtModel, txtColor;
    private JTextField txtBodyType, txtYearModel, txtEngineNo, txtChassisNo;
    private JTextField txtMvFileNo, txtFuelType, txtClassification;
    private javax.swing.JComboBox<String> cmbViolator;
    private JTable table;
    private DefaultTableModel model;
    private VehicleService dao = ServiceFactory.getVehicleService();
    private ViolatorService vdao = ServiceFactory.getViolatorService();
    private int editingId = -1;

    public VehiclePanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Vehicle Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        JPanel form = UiKit.card();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        txtPlate = UiKit.field("e.g. ABC 1234");
        txtType = UiKit.field("e.g. MC / Sedan");
        txtBrand = UiKit.field("e.g. Toyota");
        txtModel = UiKit.field("e.g. Vios");
        txtColor = UiKit.field("e.g. White");
        txtBodyType = UiKit.field("e.g. Passenger");
        txtYearModel = UiKit.field("e.g. 2020");
        txtEngineNo = UiKit.field("e.g. E123456");
        txtChassisNo = UiKit.field("e.g. C789012");
        txtMvFileNo = UiKit.field("e.g. MV12345");
        txtFuelType = UiKit.field("e.g. Gasoline");
        txtClassification = UiKit.field("e.g. Private");

        cmbViolator = new javax.swing.JComboBox<>();
        loadViolators();
        UiKit.setFieldHeight(cmbViolator);

        JButton btnSave = UiKit.primaryButton("Save Vehicle");
        JButton btnClear = UiKit.ghostButton("Clear");
        JButton btnDel = UiKit.dangerButton("Deactivate");

        // Row 1 — owner / plate / type
        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; form.add(UiKit.label("Owner:"), gc);
        gc.gridx = 1; gc.weightx = 1; form.add(cmbViolator, gc);
        gc.gridx = 2; gc.weightx = 0; form.add(UiKit.label("Plate Number:"), gc);
        gc.gridx = 3; gc.weightx = 1; form.add(txtPlate, gc);
        gc.gridx = 4; gc.weightx = 0; form.add(UiKit.label("Vehicle Type:"), gc);
        gc.gridx = 5; gc.weightx = 1; form.add(txtType, gc);

        // Row 2 — brand / model / color
        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; form.add(UiKit.label("Brand:"), gc);
        gc.gridx = 1; gc.weightx = 1; form.add(txtBrand, gc);
        gc.gridx = 2; gc.weightx = 0; form.add(UiKit.label("Model:"), gc);
        gc.gridx = 3; gc.weightx = 1; form.add(txtModel, gc);
        gc.gridx = 4; gc.weightx = 0; form.add(UiKit.label("Color:"), gc);
        gc.gridx = 5; gc.weightx = 1; form.add(txtColor, gc);

        // Row 3 — body type / year model / engine no
        gc.gridx = 0; gc.gridy = 2; gc.weightx = 0; form.add(UiKit.label("Body Type:"), gc);
        gc.gridx = 1; gc.weightx = 1; form.add(txtBodyType, gc);
        gc.gridx = 2; gc.weightx = 0; form.add(UiKit.label("Year Model:"), gc);
        gc.gridx = 3; gc.weightx = 1; form.add(txtYearModel, gc);
        gc.gridx = 4; gc.weightx = 0; form.add(UiKit.label("Engine No:"), gc);
        gc.gridx = 5; gc.weightx = 1; form.add(txtEngineNo, gc);

        // Row 4 — chassis no / mv file no / fuel type / classification
        gc.gridx = 0; gc.gridy = 3; gc.weightx = 0; form.add(UiKit.label("Chassis No:"), gc);
        gc.gridx = 1; gc.weightx = 1; form.add(txtChassisNo, gc);
        gc.gridx = 2; gc.weightx = 0; form.add(UiKit.label("MV File No:"), gc);
        gc.gridx = 3; gc.weightx = 1; form.add(txtMvFileNo, gc);
        gc.gridx = 4; gc.weightx = 0; form.add(UiKit.label("Fuel Type:"), gc);
        gc.gridx = 5; gc.weightx = 1; form.add(txtFuelType, gc);
        gc.gridx = 6; gc.weightx = 0; form.add(UiKit.label("Classification:"), gc);
        gc.gridx = 7; gc.weightx = 1; form.add(txtClassification, gc);

        // Row 5 — actions right-aligned
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnSave);
        actions.add(btnClear);
        actions.add(btnDel);
        gc.gridx = 0; gc.gridy = 4; gc.gridwidth = 8; gc.weightx = 1;
        gc.fill = GridBagConstraints.NONE; gc.anchor = GridBagConstraints.EAST;
        form.add(actions, gc);

        JPanel search = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        search.setBackground(UiKit.GRAY_BG);
        txtSearch = UiKit.field("Search by plate number...");
        txtSearch.setColumns(28);
        JButton btnSearch = UiKit.primaryButton("Search");
        JButton btnShowAll = UiKit.ghostButton("Show All");
        search.add(UiKit.label("Search:"));
        search.add(txtSearch);
        search.add(btnSearch);
        search.add(btnShowAll);

        // Title + form + search stack at NORTH; the table absorbs the remaining
        // height (a CENTER-placed search row was stretching the field).
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setBackground(UiKit.GRAY_BG);
        top.add(title, BorderLayout.NORTH);
        top.add(form, BorderLayout.CENTER);
        top.add(search, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        String[] cols = {"ID", "Plate No.", "Type", "Brand", "Model", "Color", "Owner", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        add(new JScrollPane(table), BorderLayout.CENTER);

        loadTable();

        btnSave.addActionListener(e -> save());
        btnClear.addActionListener(e -> clear());
        btnDel.addActionListener(e -> deactivate());
        btnSearch.addActionListener(e -> search());
        btnShowAll.addActionListener(e -> { txtSearch.setText(""); loadTable(); });
    }


    private void loadViolators() {
        cmbViolator.removeAllItems();
        try {
            List<Violator> list = vdao.findAll();
            for (Violator v : list) {
                cmbViolator.addItem(v.getViolatorId() + " - " + v.getFullName());
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Vehicle> list = dao.findAll();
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
        String bodyType = txtBodyType.getText().trim();
        String yearModel = txtYearModel.getText().trim();
        String engineNo = txtEngineNo.getText().trim();
        String chassisNo = txtChassisNo.getText().trim();
        String mvFileNo = txtMvFileNo.getText().trim();
        String fuelType = txtFuelType.getText().trim();
        String classification = txtClassification.getText().trim();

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
            if (dao.update(editingId, violatorId, plate, type, brand, model, color,
                bodyType, yearModel, engineNo, chassisNo, mvFileNo, fuelType, classification, true)) {
                showMsg("Vehicle updated.", true);
                editingId = -1; clear(); loadTable();
            } else { showMsg("Update failed.", false); }
        } else {
            if (dao.plateExists(plate, 0)) { showMsg("Plate number already exists.", false); return; }
            if (dao.save(violatorId, plate, type, brand, model, color,
                bodyType, yearModel, engineNo, chassisNo, mvFileNo, fuelType, classification)) {
                showMsg("Vehicle added.", true);
                clear(); loadTable();
            } else { showMsg("Add failed.", false); }
        }
    }

    private void clear() {
        txtPlate.setText(""); txtType.setText(""); txtBrand.setText(""); txtModel.setText(""); txtColor.setText("");
        txtBodyType.setText(""); txtYearModel.setText(""); txtEngineNo.setText(""); txtChassisNo.setText("");
        txtMvFileNo.setText(""); txtFuelType.setText(""); txtClassification.setText("");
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

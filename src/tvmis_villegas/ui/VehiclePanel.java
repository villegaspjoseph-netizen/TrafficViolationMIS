package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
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

import tvmis_villegas.util.ErrorReporter;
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
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(16, 16));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        // Header: title
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setBackground(UiKit.SLATE_100);
        JLabel title = new JLabel("Vehicle Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.SLATE_900);
        JLabel subtitle = new JLabel("Register and manage government vehicle records");
        subtitle.setFont(UiKit.F_PAGE_SUB);
        subtitle.setForeground(UiKit.SLATE_500);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // Content area: form card + search at top, table below
        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(UiKit.SLATE_100);

        // Form card — section header + labeled fields
        JPanel section = UiKit.sectionPanel("Vehicle Details");
        JPanel body = UiKit.sectionBodyOf(section);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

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
        cmbViolator.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(cmbViolator);

        JButton btnSave = UiKit.primaryButton("Save Vehicle");
        JButton btnClear = UiKit.ghostButton("Clear");
        JButton btnDel = UiKit.dangerButton("Deactivate");

        // Row 1 — owner / plate / type
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        row1.setOpaque(false);
        row1.add(UiKit.labeled("Owner", cmbViolator, true));
        row1.add(UiKit.labeled("Plate Number", txtPlate, true));
        row1.add(UiKit.labeled("Vehicle Type", txtType, true));
        body.add(row1);

        // Row 2 — brand / model / color
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        row2.setOpaque(false);
        row2.add(UiKit.labeled("Brand", txtBrand));
        row2.add(UiKit.labeled("Model", txtModel));
        row2.add(UiKit.labeled("Color", txtColor));
        body.add(row2);

        // Row 3 — body type / year model / engine no
        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        row3.setOpaque(false);
        row3.add(UiKit.labeled("Body Type", txtBodyType));
        row3.add(UiKit.labeled("Year Model", txtYearModel));
        row3.add(UiKit.labeled("Engine No", txtEngineNo));
        body.add(row3);

        // Row 4 — chassis no / mv file no / fuel type / classification
        JPanel row4 = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        row4.setOpaque(false);
        row4.add(UiKit.labeled("Chassis No", txtChassisNo));
        row4.add(UiKit.labeled("MV File No", txtMvFileNo));
        row4.add(UiKit.labeled("Fuel Type", txtFuelType));
        row4.add(UiKit.labeled("Classification", txtClassification));
        body.add(row4);

        // Row 5 — actions
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(8, 0, 0, 0));
        actions.add(btnSave);
        actions.add(btnClear);
        actions.add(btnDel);
        body.add(actions);

        btnSave.addActionListener(e -> save());
        btnClear.addActionListener(e -> clear());
        btnDel.addActionListener(e -> deactivate());

        // Search row
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        search.setBackground(UiKit.SLATE_100);
        txtSearch = UiKit.field("Search by plate number...");
        txtSearch.setColumns(28);
        JButton btnSearch = UiKit.primaryButton("Search");
        JButton btnShowAll = UiKit.ghostButton("Show All");
        search.add(UiKit.label("Search:"));
        search.add(txtSearch);
        search.add(btnSearch);
        search.add(btnShowAll);

        // Stack form + search vertically at NORTH; table absorbs remaining height in CENTER
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBackground(UiKit.SLATE_100);
        top.add(section);
        top.add(Box.createVerticalStrut(12));
        top.add(search);
        content.add(top, BorderLayout.NORTH);

        String[] cols = {"ID", "Plate No.", "Type", "Brand", "Model", "Color", "Owner", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        content.add(new JScrollPane(table), BorderLayout.CENTER);

        add(content, BorderLayout.CENTER);

        loadTable();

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
        } catch (Exception e) { ErrorReporter.unexpected("UI", e); }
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

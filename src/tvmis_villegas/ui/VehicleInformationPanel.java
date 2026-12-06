package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.JComponent;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.util.ErrorReporter;

/**
 * Panel 2 — Vehicle Information. Select a registered violator, view their
 * details, and manage their associated vehicles. Every vehicle is linked to
 * the selected violator through the violator_id foreign key.
 */
public class VehicleInformationPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final VehicleService vehDao = ServiceFactory.getVehicleService();
    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private final ApprehensionManagementPanel container;

    private JComboBox<String> cmbSelectViolator;   // "Select Registered Violator"
    private JPanel pViolatorId, pViolatorName, pViolatorLicense, pViolatorAddress;
    private JLabel valViolatorId, valViolatorName, valViolatorLicense, valViolatorAddress;
    private JComboBox<String> cmbSelectVehicle;    // "Select Registered Vehicle"
    private JLabel lblNoVehicles;
    private PlaceholderTextField txtVehicleId, txtVehiclePlate, txtVehicleBrand, txtVehicleModel,
            txtVehicleColor, txtVehicleBodyType, txtVehicleYearModel, txtVehicleEngineNo,
            txtVehicleChassisNo, txtVehicleMvFileNo, txtVehicleClassification;
    private JComboBox<String> cmbVehicleType, cmbVehicleFuelType;
    private JButton btnVehicleAddNew, btnVehicleAdd, btnVehicleUpdate, btnVehicleDelete, btnVehicleClear;
    private int selectedViolatorId = -1;
    private int selectedVehicleId = -1;
    private int editingVehicleId = -1;

    private JTable tblVehicles;
    private DefaultTableModel vehicleTableModel;

    public VehicleInformationPanel(ApprehensionManagementPanel container) {
        this.container = container;
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(0, 0, 0, 0));
        buildUI();
        wireEvents();
        loadInitialData();
    }

    /** Called by the container when Panel 1 saves a new violator. */
    public void refreshViolatorCombo() {
        loadViolatorsIntoCombo();
    }

    private void buildUI() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 0));
        wrapper.setBackground(UiKit.SLATE_100);

        JPanel card = UiKit.sectionPanel("B. Vehicle Information", Icons.get(Icons.Kind.VEHICLE, 16, UiKit.LTO_BLUE));
        JPanel body = UiKit.sectionBodyOf(card);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // ---- Select Registered Violator ----
        JPanel vWrap = new JPanel(new BorderLayout(0, 4));
        vWrap.setOpaque(false);
        vWrap.setBorder(new EmptyBorder(0, 0, 4, 0));
        JLabel vLabel = new JLabel("SELECT REGISTERED VIOLATOR");
        vLabel.setFont(UiKit.F_LABEL);
        vLabel.setForeground(UiKit.SLATE_700);
        vWrap.add(vLabel, BorderLayout.NORTH);
        JPanel vRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        vRow.setOpaque(false);
        cmbSelectViolator = new JComboBox<>();
        UiKit.setFieldHeight(cmbSelectViolator);
        cmbSelectViolator.setPreferredSize(new Dimension(420, 36));
        cmbSelectViolator.addActionListener(e -> onViolatorSelected());
        vRow.add(cmbSelectViolator);
        vRow.add(Box.createHorizontalGlue());
        vWrap.add(vRow, BorderLayout.CENTER);
        body.add(vWrap);

        // ---- Selected Violator Information (read-only summary) ----
        JPanel summary = new JPanel(new GridLayout(2, 4, 10, 6));
        summary.setOpaque(false);
        summary.setBorder(new EmptyBorder(4, 0, 10, 0));
        valViolatorId = new JLabel("—");
        valViolatorName = new JLabel("—");
        valViolatorLicense = new JLabel("—");
        valViolatorAddress = new JLabel("—");
        pViolatorId = summaryField("Violator ID", valViolatorId);
        pViolatorName = summaryField("Full Name", valViolatorName);
        pViolatorLicense = summaryField("License Number", valViolatorLicense);
        pViolatorAddress = summaryField("Complete Address", valViolatorAddress);
        summary.add(pViolatorId);
        summary.add(pViolatorName);
        summary.add(pViolatorLicense);
        summary.add(pViolatorAddress);
        body.add(summary);

        // ---- Select Registered Vehicle ----
        JPanel veWrap = new JPanel(new BorderLayout(0, 4));
        veWrap.setOpaque(false);
        veWrap.setBorder(new EmptyBorder(0, 0, 4, 0));
        JLabel veLabel = new JLabel("SELECT REGISTERED VEHICLE");
        veLabel.setFont(UiKit.F_LABEL);
        veLabel.setForeground(UiKit.SLATE_700);
        veWrap.add(veLabel, BorderLayout.NORTH);
        JPanel veRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        veRow.setOpaque(false);
        cmbSelectVehicle = new JComboBox<>();
        UiKit.setFieldHeight(cmbSelectVehicle);
        cmbSelectVehicle.setPreferredSize(new Dimension(420, 36));
        cmbSelectVehicle.addActionListener(e -> onVehicleSelected());
        veRow.add(cmbSelectVehicle);
        veRow.add(Box.createHorizontalGlue());
        veWrap.add(veRow, BorderLayout.CENTER);
        body.add(veWrap);

        lblNoVehicles = new JLabel("No registered vehicles found for this violator.");
        lblNoVehicles.setFont(UiKit.F_FIELD.deriveFont(Font.PLAIN, 12f));
        lblNoVehicles.setForeground(UiKit.SLATE_400);
        lblNoVehicles.setVisible(false);
        body.add(lblNoVehicles);

        // ---- Vehicle fields grid ----
        txtVehicleId = UiKit.displayField("Auto-generated");
        txtVehiclePlate = new PlaceholderTextField("e.g. ABC 1234");
        cmbVehicleType = new JComboBox<>(new String[]{"Select vehicle type", "MOTORCYCLE", "CAR", "TRUCK", "BUS", "VAN"});
        UiKit.setFieldHeight(cmbVehicleType);
        cmbVehicleType.setPreferredSize(new Dimension(180, 36));
        txtVehicleBrand = new PlaceholderTextField("e.g. Honda");
        txtVehicleModel = new PlaceholderTextField("e.g. Click 125");
        txtVehicleColor = new PlaceholderTextField("e.g. White");
        txtVehicleBodyType = new PlaceholderTextField("e.g. Motorcycle");
        txtVehicleYearModel = new PlaceholderTextField("e.g. 2024");
        txtVehicleEngineNo = new PlaceholderTextField("e.g. E123456789");
        txtVehicleChassisNo = new PlaceholderTextField("e.g. C987654321");
        txtVehicleMvFileNo = new PlaceholderTextField("e.g. MV123456");
        cmbVehicleFuelType = new JComboBox<>(new String[]{"Select fuel", "GASOLINE", "DIESEL", "ELECTRIC", "HYBRID"});
        UiKit.setFieldHeight(cmbVehicleFuelType);
        cmbVehicleFuelType.setPreferredSize(new Dimension(180, 36));
        txtVehicleClassification = new PlaceholderTextField("e.g. Private");
        UiKit.setFieldHeight(txtVehiclePlate);
        UiKit.setFieldHeight(txtVehicleBrand);
        UiKit.setFieldHeight(txtVehicleModel);
        UiKit.setFieldHeight(txtVehicleColor);
        UiKit.setFieldHeight(txtVehicleBodyType);
        UiKit.setFieldHeight(txtVehicleYearModel);
        UiKit.setFieldHeight(txtVehicleEngineNo);
        UiKit.setFieldHeight(txtVehicleChassisNo);
        UiKit.setFieldHeight(txtVehicleMvFileNo);
        UiKit.setFieldHeight(txtVehicleClassification);

        body.add(fieldRow(
            UiKit.labeled("Vehicle ID *", txtVehicleId, true),
            UiKit.labeled("Plate Number *", txtVehiclePlate, true),
            UiKit.labeled("Vehicle Type *", cmbVehicleType, true),
            UiKit.labeled("Make / Brand", txtVehicleBrand, false)
        ));
        body.add(fieldRow(
            UiKit.labeled("Model / Series", txtVehicleModel, false),
            UiKit.labeled("Vehicle Color", txtVehicleColor, false),
            UiKit.labeled("Body Type", txtVehicleBodyType, false),
            UiKit.labeled("Year Model", txtVehicleYearModel, false)
        ));
        body.add(fieldRow(
            UiKit.labeled("Engine Number", txtVehicleEngineNo, false),
            UiKit.labeled("Chassis Number", txtVehicleChassisNo, false),
            UiKit.labeled("MV File Number", txtVehicleMvFileNo, false),
            UiKit.labeled("Fuel Type *", cmbVehicleFuelType, true)
        ));
        body.add(fieldRow(
            UiKit.labeled("Classification", txtVehicleClassification, false)
        ));

        // ---- Prominent action bar ----
        JPanel actionBar = new JPanel(new BorderLayout(0, 0));
        actionBar.setOpaque(false);
        actionBar.setBorder(new EmptyBorder(14, 0, 10, 0));

        JPanel saveRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        saveRow.setOpaque(false);
        btnVehicleAddNew = UiKit.ghostButton("ADD NEW VEHICLE", Icons.get(Icons.Kind.ADD, 16, UiKit.TEXT_DARK));
        btnVehicleAddNew.setFont(UiKit.F_BTN.deriveFont(Font.BOLD, 13f));
        btnVehicleAdd = UiKit.primaryButton("SAVE VEHICLE", Icons.get(Icons.Kind.SAVE, 16, UiKit.WHITE));
        btnVehicleAdd.setFont(UiKit.F_BTN.deriveFont(Font.BOLD, 14f));
        btnVehicleAdd.setPreferredSize(new Dimension(200, 44));
        btnVehicleUpdate = UiKit.ghostButton("Update Vehicle", Icons.get(Icons.Kind.EDIT, 16, UiKit.TEXT_DARK));
        btnVehicleDelete = UiKit.dangerButton("Delete Vehicle", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnVehicleClear = UiKit.ghostButton("Clear Vehicle Form", Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));
        saveRow.add(btnVehicleAddNew);
        saveRow.add(btnVehicleAdd);
        saveRow.add(btnVehicleUpdate);
        saveRow.add(btnVehicleDelete);
        saveRow.add(btnVehicleClear);
        saveRow.add(Box.createHorizontalGlue());

        actionBar.add(saveRow, BorderLayout.NORTH);
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
        body.add(actionBar);

        // ---- Vehicles table for this violator ----
        JLabel tableLabel = new JLabel("Vehicles of Selected Violator");
        tableLabel.setFont(UiKit.F_SECTION);
        tableLabel.setForeground(UiKit.SLATE_900);
        tableLabel.setBorder(new EmptyBorder(12, 0, 6, 0));
        body.add(tableLabel);

        String[] cols = {"ID", "Plate No.", "Type", "Brand", "Model", "Color", "Status"};
        vehicleTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblVehicles = new JTable(vehicleTableModel);
        UiKit.styleTable(tblVehicles);
        tblVehicles.getSelectionModel().addListSelectionListener(e -> onVehicleTableSelected());
        JScrollPane scroll = new JScrollPane(tblVehicles);
        UiKit.styleScroll(scroll);
        scroll.setPreferredSize(new Dimension(0, 180));
        body.add(scroll);

        wrapper.add(card, BorderLayout.NORTH);
        add(wrapper, BorderLayout.CENTER);
    }

    private JPanel fieldRow(JComponent... cells) {
        JPanel row = new JPanel(new GridLayout(1, cells.length, 12, 0));
        row.setOpaque(false);
        for (JComponent c : cells) row.add(c);
        return row;
    }

    private JPanel summaryField(String labelText, JLabel value) {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setOpaque(false);
        JLabel lab = new JLabel(labelText);
        lab.setFont(UiKit.F_LABEL);
        lab.setForeground(UiKit.SLATE_500);
        value.setFont(UiKit.F_MONO_B);
        value.setForeground(UiKit.SLATE_900);
        p.add(lab, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private void wireEvents() {
        btnVehicleAddNew.addActionListener(e -> addNewVehicle());
        btnVehicleAdd.addActionListener(e -> saveVehicle());
        btnVehicleUpdate.addActionListener(e -> updateVehicle());
        btnVehicleDelete.addActionListener(e -> deactivateVehicle());
        btnVehicleClear.addActionListener(e -> clearVehicle());
    }

    /* ===================== Data ===================== */

    private void loadInitialData() {
        loadViolatorsIntoCombo();
    }

    private void loadViolatorsIntoCombo() {
        cmbSelectViolator.removeAllItems();
        cmbSelectViolator.addItem("0 | Select a Registered Violator");
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                if (!v.isActive()) continue;
                cmbSelectViolator.addItem(v.getViolatorId() + " | " + v.getFullName()
                        + " | " + v.getLicenseNumber());
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        resetLinking();
    }

    private void resetLinking() {
        selectedViolatorId = -1;
        selectedVehicleId = -1;
        editingVehicleId = -1;
        valViolatorId.setText("—");
        valViolatorName.setText("—");
        valViolatorLicense.setText("—");
        valViolatorAddress.setText("—");
        cmbSelectVehicle.removeAllItems();
        cmbSelectVehicle.addItem("-1 | Select Registered Vehicle");
        lblNoVehicles.setVisible(false);
        clearVehicle();
        vehicleTableModel.setRowCount(0);
        btnVehicleAdd.setEnabled(false);
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
    }

    private void onViolatorSelected() {
        Object sel = cmbSelectViolator.getSelectedItem();
        if (sel == null || sel.toString().startsWith("0 | Select")) {
            resetLinking();
            return;
        }
        try {
            selectedViolatorId = Integer.parseInt(sel.toString().split("\\|")[0].trim());
        } catch (NumberFormatException ex) {
            resetLinking();
            return;
        }
        try {
            Violator v = violDao.findById(selectedViolatorId);
            if (v != null) {
                valViolatorId.setText(String.valueOf(v.getViolatorId()));
                valViolatorName.setText(v.getFullName());
                valViolatorLicense.setText(v.getLicenseNumber());
                valViolatorAddress.setText(v.getAddress());
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        loadVehiclesForViolator(selectedViolatorId);
        btnVehicleAdd.setEnabled(true);
    }

    private void loadVehiclesForViolator(int violatorId) {
        cmbSelectVehicle.removeAllItems();
        cmbSelectVehicle.addItem("-1 | Select Registered Vehicle");
        vehicleTableModel.setRowCount(0);
        boolean any = false;
        try {
            List<Vehicle> list = vehDao.findByViolator(violatorId);
            for (Vehicle ve : list) {
                if (!ve.isActive()) continue;
                cmbSelectVehicle.addItem(ve.getVehicleId() + " | " + ve.getPlateNumber()
                        + " – " + ve.getVehicleType() + " – " + ve.getBrand() + " " + ve.getModel());
                vehicleTableModel.addRow(new Object[]{
                    ve.getVehicleId(), ve.getPlateNumber(), ve.getVehicleType(),
                    ve.getBrand(), ve.getModel(), ve.getColor(),
                    ve.isActive() ? "Active" : "Inactive"
                });
                any = true;
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        lblNoVehicles.setVisible(!any);
        cmbSelectVehicle.setEnabled(any);
        clearVehicle();
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
    }

    private void onVehicleSelected() {
        Object sel = cmbSelectVehicle.getSelectedItem();
        if (sel == null || sel.toString().startsWith("-1 | Select")) {
            selectedVehicleId = -1;
            editingVehicleId = -1;
            clearVehicle();
            btnVehicleUpdate.setEnabled(false);
            btnVehicleDelete.setEnabled(false);
            return;
        }
        try {
            int vehicleId = Integer.parseInt(sel.toString().split("\\|")[0].trim());
            selectedVehicleId = vehicleId;
            Vehicle v = vehDao.findById(vehicleId);
            if (v != null) {
                editingVehicleId = vehicleId;
                txtVehicleId.setText(String.valueOf(v.getVehicleId()));
                txtVehiclePlate.setText(v.getPlateNumber());
                cmbVehicleType.setSelectedItem(v.getVehicleType());
                txtVehicleBrand.setText(v.getBrand());
                txtVehicleModel.setText(v.getModel());
                txtVehicleBodyType.setText(v.getBodyType());
                txtVehicleColor.setText(v.getColor());
                txtVehicleYearModel.setText(v.getYearModel());
                txtVehicleEngineNo.setText(v.getEngineNo());
                txtVehicleChassisNo.setText(v.getChassisNo());
                txtVehicleMvFileNo.setText(v.getMvFileNo());
                cmbVehicleFuelType.setSelectedItem(v.getFuelType());
                txtVehicleClassification.setText(v.getClassification());
                btnVehicleAdd.setEnabled(false);
                btnVehicleUpdate.setEnabled(true);
                btnVehicleDelete.setEnabled(Session.getInstance().isAdministrator());
            }
        } catch (NumberFormatException ex) {
            clearVehicle();
        }
    }

    private void onVehicleTableSelected() {
        int row = tblVehicles.getSelectedRow();
        if (row < 0) return;
        int id;
        try {
            id = Integer.parseInt(String.valueOf(vehicleTableModel.getValueAt(row, 0)));
        } catch (NumberFormatException ex) {
            clearVehicle();
            return;
        }
        for (int i = 0; i < cmbSelectVehicle.getItemCount(); i++) {
            String item = cmbSelectVehicle.getItemAt(i);
            try {
                if (Integer.parseInt(item.split("\\|")[0].trim()) == id) {
                    cmbSelectVehicle.setSelectedIndex(i);
                    break;
                }
            } catch (Exception ignored) {}
        }
    }

    /* ===================== Operations ===================== */

    private void addNewVehicle() {
        clearVehicle();
        editingVehicleId = -1;
        selectedVehicleId = -1;
        btnVehicleAdd.setEnabled(true);
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
        cmbSelectVehicle.setSelectedIndex(0);
    }

    private void saveVehicle() {
        if (selectedViolatorId < 0) {
            showMsg("Please select a registered violator first.", false);
            return;
        }
        String plate = txtVehiclePlate.getText().trim();
        if (plate.isEmpty()) {
            showMsg("Plate Number is required.", false);
            return;
        }
        if (vehDao.plateExists(plate, editingVehicleId)) {
            showMsg("Plate number already exists.", false);
            return;
        }
        if (vehDao.save(selectedViolatorId, plate,
                String.valueOf(cmbVehicleType.getSelectedItem()),
                txtVehicleBrand.getText().trim(),
                txtVehicleModel.getText().trim(),
                txtVehicleColor.getText().trim(),
                txtVehicleBodyType.getText().trim(),
                txtVehicleYearModel.getText().trim(),
                txtVehicleEngineNo.getText().trim(),
                txtVehicleChassisNo.getText().trim(),
                txtVehicleMvFileNo.getText().trim(),
                String.valueOf(cmbVehicleFuelType.getSelectedItem()),
                txtVehicleClassification.getText().trim())) {
            showMsg("Vehicle saved.", true);
            Vehicle saved = vehDao.findByPlate(plate);
            if (saved != null) {
                editingVehicleId = saved.getVehicleId();
                txtVehicleId.setText(String.valueOf(saved.getVehicleId()));
                loadVehiclesForViolator(selectedViolatorId);
                selectVehicleInCombo(saved.getVehicleId());
                btnVehicleAdd.setEnabled(false);
                btnVehicleUpdate.setEnabled(true);
                btnVehicleDelete.setEnabled(Session.getInstance().isAdministrator());
            }
        } else {
            showMsg("Save failed.", false);
        }
    }

    private void selectVehicleInCombo(int id) {
        for (int i = 0; i < cmbSelectVehicle.getItemCount(); i++) {
            String item = cmbSelectVehicle.getItemAt(i);
            try {
                if (Integer.parseInt(item.split("\\|")[0].trim()) == id) {
                    cmbSelectVehicle.setSelectedIndex(i);
                    break;
                }
            } catch (Exception ignored) {}
        }
    }

    private void updateVehicle() {
        if (editingVehicleId < 0) {
            showMsg("No vehicle selected for update.", false);
            return;
        }
        if (selectedViolatorId < 0) {
            showMsg("Please select a registered violator.", false);
            return;
        }
        String plate = txtVehiclePlate.getText().trim();
        if (plate.isEmpty()) {
            showMsg("Plate Number is required.", false);
            return;
        }
        if (vehDao.plateExists(plate, editingVehicleId)) {
            showMsg("Plate number already exists.", false);
            return;
        }
        if (vehDao.update(editingVehicleId, selectedViolatorId, plate,
                String.valueOf(cmbVehicleType.getSelectedItem()),
                txtVehicleBrand.getText().trim(),
                txtVehicleModel.getText().trim(),
                txtVehicleColor.getText().trim(),
                txtVehicleBodyType.getText().trim(),
                txtVehicleYearModel.getText().trim(),
                txtVehicleEngineNo.getText().trim(),
                txtVehicleChassisNo.getText().trim(),
                txtVehicleMvFileNo.getText().trim(),
                String.valueOf(cmbVehicleFuelType.getSelectedItem()),
                txtVehicleClassification.getText().trim(),
                true)) {
            showMsg("Vehicle updated.", true);
            editingVehicleId = -1;
            loadVehiclesForViolator(selectedViolatorId);
            clearVehicle();
        } else {
            showMsg("Update failed.", false);
        }
    }

    private void deactivateVehicle() {
        if (editingVehicleId < 0) {
            showMsg("No vehicle selected to delete.", false);
            return;
        }
        if (!Session.getInstance().isAdministrator()) {
            showMsg("Delete is restricted to Administrator.", false);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Deactivate this vehicle?") == JOptionPane.YES_OPTION) {
            if (vehDao.deactivate(editingVehicleId)) {
                showMsg("Vehicle deactivated.", true);
                loadVehiclesForViolator(selectedViolatorId);
                clearVehicle();
            } else {
                showMsg("Deactivate failed.", false);
            }
        }
    }

    private void clearVehicle() {
        txtVehicleId.setText("");
        txtVehiclePlate.setText("");
        cmbVehicleType.setSelectedIndex(0);
        txtVehicleBrand.setText("");
        txtVehicleModel.setText("");
        txtVehicleColor.setText("");
        txtVehicleBodyType.setText("");
        txtVehicleYearModel.setText("");
        txtVehicleEngineNo.setText("");
        txtVehicleChassisNo.setText("");
        txtVehicleMvFileNo.setText("");
        cmbVehicleFuelType.setSelectedIndex(0);
        txtVehicleClassification.setText("");
        editingVehicleId = -1;
        selectedVehicleId = -1;
        btnVehicleAdd.setEnabled(selectedViolatorId >= 0);
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}

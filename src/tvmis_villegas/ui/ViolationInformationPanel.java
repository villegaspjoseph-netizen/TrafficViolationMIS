package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.JComponent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.ViolationType;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ActivityLogService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.util.ErrorReporter;

/**
 * Panel 3 — Violation Information. Select a registered violator, view their
 * details, select one of their vehicles, choose a violation type (fine and
 * offense number auto-populated), and record the apprehension.
 */
public class ViolationInformationPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private final VehicleService vehDao = ServiceFactory.getVehicleService();
    private final ViolationService vdao = ServiceFactory.getViolationService();
    private final ViolationTypeService vtypeDao = ServiceFactory.getViolationTypeService();
    private final ApprehensionManagementPanel container;

    private JComboBox<String> cmbSelectViolator;
    private JPanel pViolatorId, pViolatorName, pViolatorLicense, pViolatorAddress;
    private JLabel valViolatorId, valViolatorName, valViolatorLicense, valViolatorAddress;
    private JComboBox<String> cmbSelectVehicle;
    private JPanel pVehicleId, pVehiclePlate, pVehicleType, pVehicleBrandModel;
    private JLabel valVehicleId, valVehiclePlate, valVehicleType, valVehicleBrandModel;
    private JLabel lblNoVehicles;

    private PlaceholderTextField txtViolationId;
    private JComboBox<String> cmbViolationType;
    private JComboBox<String> cmbOffenseNumber;
    private PlaceholderTextField txtFineAmount;
    private JSpinner txtApprehensionDate;
    private JSpinner txtApprehensionTime;
    private PlaceholderTextField txtApprehensionLocation;
    private PlaceholderTextField txtApprehendingOfficer;
    private PlaceholderTextField txtAssignedOffice;
    private JTextArea txtRemarks;
    private JButton btnViolationSave, btnViolationUpdate, btnViolationClear;
    private JButton btnViolationArchive, btnViolationRestore;
    private int selectedViolatorId = -1;
    private int selectedVehicleId = -1;
    private int editingViolationId = -1;

    private final Map<String, ViolationType> violationTypeMap = new LinkedHashMap<>();

    private JTable tblViolations;
    private DefaultTableModel violationTableModel;

    public ViolationInformationPanel(ApprehensionManagementPanel container) {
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

        JPanel card = UiKit.sectionPanel("C. Violation Information", Icons.get(Icons.Kind.VIOLATION, 16, UiKit.LTO_BLUE));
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

        // ---- Violator Details (read-only) ----
        JPanel violatorDetails = new JPanel(new GridLayout(2, 4, 10, 6));
        violatorDetails.setOpaque(false);
        violatorDetails.setBorder(new EmptyBorder(4, 0, 10, 0));
        valViolatorId = new JLabel("—");
        valViolatorName = new JLabel("—");
        valViolatorLicense = new JLabel("—");
        valViolatorAddress = new JLabel("—");
        pViolatorId = summaryField("Violator ID", valViolatorId);
        pViolatorName = summaryField("Full Name", valViolatorName);
        pViolatorLicense = summaryField("License Number", valViolatorLicense);
        pViolatorAddress = summaryField("Complete Address", valViolatorAddress);
        violatorDetails.add(pViolatorId);
        violatorDetails.add(pViolatorName);
        violatorDetails.add(pViolatorLicense);
        violatorDetails.add(pViolatorAddress);
        body.add(violatorDetails);

        // ---- Select Registered Vehicle (dependent) ----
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

        // ---- Vehicle Details (read-only) ----
        JPanel vehicleDetails = new JPanel(new GridLayout(2, 4, 10, 6));
        vehicleDetails.setOpaque(false);
        vehicleDetails.setBorder(new EmptyBorder(4, 0, 10, 0));
        valVehicleId = new JLabel("—");
        valVehiclePlate = new JLabel("—");
        valVehicleType = new JLabel("—");
        valVehicleBrandModel = new JLabel("—");
        pVehicleId = summaryField("Vehicle ID", valVehicleId);
        pVehiclePlate = summaryField("Plate Number", valVehiclePlate);
        pVehicleType = summaryField("Vehicle Type", valVehicleType);
        pVehicleBrandModel = summaryField("Make / Model", valVehicleBrandModel);
        vehicleDetails.add(pVehicleId);
        vehicleDetails.add(pVehiclePlate);
        vehicleDetails.add(pVehicleType);
        vehicleDetails.add(pVehicleBrandModel);
        body.add(vehicleDetails);

        lblNoVehicles = new JLabel("No registered vehicles found for this violator.");
        lblNoVehicles.setFont(UiKit.F_FIELD.deriveFont(Font.PLAIN, 12f));
        lblNoVehicles.setForeground(UiKit.SLATE_400);
        lblNoVehicles.setVisible(false);
        body.add(lblNoVehicles);

        // ---- Violation fields ----
        txtViolationId = UiKit.displayField("Auto-generated");
        cmbViolationType = new JComboBox<>();
        UiKit.setFieldHeight(cmbViolationType);
        cmbViolationType.setPreferredSize(new Dimension(340, 36));
        cmbViolationType.addItem("Select violation type…");
        cmbViolationType.addActionListener(e -> onViolationTypeSelected());

        cmbOffenseNumber = new JComboBox<>(new String[]{"Select offense", "1st offense", "2nd offense", "3rd offense"});
        UiKit.setFieldHeight(cmbOffenseNumber);
        cmbOffenseNumber.setPreferredSize(new Dimension(200, 36));
        cmbOffenseNumber.addActionListener(e -> onOffenseNumberSelected());

        txtFineAmount = UiKit.displayField("Auto-computed");
        txtFineAmount = UiKit.displayField("Auto-computed");

        txtApprehensionDate = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor de = new JSpinner.DateEditor(txtApprehensionDate, "yyyy-MM-dd");
        txtApprehensionDate.setEditor(de);
        txtApprehensionDate.setValue(new Date());
        txtApprehensionDate.setPreferredSize(new Dimension(170, 36));

        txtApprehensionTime = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor te = new JSpinner.DateEditor(txtApprehensionTime, "hh:mm a");
        txtApprehensionTime.setEditor(te);
        txtApprehensionTime.setValue(new Date());
        txtApprehensionTime.setPreferredSize(new Dimension(130, 36));

        txtApprehensionLocation = new PlaceholderTextField("e.g. EDSA, Quezon City");
        txtApprehensionLocation.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(txtApprehensionLocation);

        txtApprehendingOfficer = UiKit.displayField(Session.getInstance().getFullName());
        txtApprehendingOfficer.setPreferredSize(new Dimension(340, 36));

        txtAssignedOffice = UiKit.displayField(Session.getInstance().getRoleName() + " — LTO Region XI");
        txtAssignedOffice.setPreferredSize(new Dimension(340, 36));

        txtRemarks = new JTextArea(3, 40);
        txtRemarks.setLineWrap(true);
        txtRemarks.setWrapStyleWord(true);
        txtRemarks.setToolTipText("e.g. Observed reckless driving, no helmet, expired registration");
        UiKit.setFieldHeight(txtRemarks);

        body.add(fieldRow(
            UiKit.labeled("Apprehension ID *", txtViolationId, true),
            UiKit.labeled("Violation Type *", cmbViolationType, true),
            UiKit.labeled("Offense Number *", cmbOffenseNumber, true),
            UiKit.labeled("Fine Amount", txtFineAmount, false)
        ));
        body.add(fieldRow(
            UiKit.labeled("Date", txtApprehensionDate, false),
            UiKit.labeled("Time", txtApprehensionTime, false),
            UiKit.labeled("Location *", txtApprehensionLocation, true),
            UiKit.labeled("Officer", txtApprehendingOfficer, false)
        ));
        body.add(fieldRow(
            UiKit.labeled("Office", txtAssignedOffice, false),
            UiKit.labeled("Remarks", txtRemarks, false)
        ));

        // ---- Prominent action bar ----
        JPanel actionBar = new JPanel(new BorderLayout(0, 0));
        actionBar.setOpaque(false);
        actionBar.setBorder(new EmptyBorder(14, 0, 10, 0));

        JPanel saveRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        saveRow.setOpaque(false);
        btnViolationSave = UiKit.primaryButton("SAVE VIOLATION", Icons.get(Icons.Kind.SAVE, 16, UiKit.WHITE));
        btnViolationSave.setFont(UiKit.F_BTN.deriveFont(Font.BOLD, 14f));
        btnViolationSave.setPreferredSize(new Dimension(200, 44));
        btnViolationUpdate = UiKit.ghostButton("Update Violation", Icons.get(Icons.Kind.EDIT, 16, UiKit.TEXT_DARK));
        btnViolationClear = UiKit.ghostButton("Clear Form", Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));
        btnViolationArchive = UiKit.dangerButton("Archive Violation", Icons.get(Icons.Kind.ARCHIVE, 16, UiKit.WHITE));
        btnViolationRestore = UiKit.primaryButton("Restore Violation", Icons.get(Icons.Kind.REFRESH, 16, UiKit.WHITE));
        saveRow.add(btnViolationSave);
        saveRow.add(btnViolationUpdate);
        saveRow.add(btnViolationClear);
        saveRow.add(btnViolationArchive);
        saveRow.add(btnViolationRestore);
        saveRow.add(Box.createHorizontalGlue());

        actionBar.add(saveRow, BorderLayout.NORTH);
        btnViolationUpdate.setEnabled(false);
        btnViolationArchive.setEnabled(Session.getInstance().isAdministrator());
        btnViolationRestore.setEnabled(Session.getInstance().isAdministrator());
        body.add(actionBar);

        // ---- Violations table ----
        JLabel tableLabel = new JLabel("Recorded Violations");
        tableLabel.setFont(UiKit.F_SECTION);
        tableLabel.setForeground(UiKit.SLATE_900);
        tableLabel.setBorder(new EmptyBorder(12, 0, 6, 0));
        body.add(tableLabel);

        String[] cols = {"Apprehension ID", "Violator", "License", "Vehicle", "Plate",
                         "Violation Type", "Offense #", "Fine", "Date", "Status", "Action"};
        violationTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblViolations = new JTable(violationTableModel);
        UiKit.styleTable(tblViolations);
        tblViolations.getColumnModel().getColumn(9).setCellRenderer(new StatusBadgeRenderer());
        tblViolations.getColumnModel().getColumn(7).setCellRenderer(new FineRenderer());
        tblViolations.getSelectionModel().addListSelectionListener(e -> onViolationTableSelected());
        JScrollPane scroll = new JScrollPane(tblViolations);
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
        btnViolationSave.addActionListener(e -> saveViolation());
        btnViolationUpdate.addActionListener(e -> updateViolation());
        btnViolationClear.addActionListener(e -> clearViolation());
        cmbOffenseNumber.addActionListener(e -> onOffenseNumberSelected());
        btnViolationArchive.addActionListener(e -> archiveViolation());
        btnViolationRestore.addActionListener(e -> restoreViolation());
    }

    /* ===================== Data ===================== */

    private void loadInitialData() {
        loadViolatorsIntoCombo();
        loadViolationTypesIntoCombo();
        loadViolationsTable();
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

    private void loadViolationTypesIntoCombo() {
        cmbViolationType.removeAllItems();
        cmbViolationType.addItem("Select violation type…");
        violationTypeMap.clear();
        try {
            List<ViolationType> types = vtypeDao.findAll();
            for (ViolationType t : types) {
                violationTypeMap.put(t.getViolationCode(), t);
                cmbViolationType.addItem(t.getViolationCode() + " - " + t.getDescription());
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
    }

    private void loadViolationsTable() {
        violationTableModel.setRowCount(0);
        try {
            List<ViolationSummary> list = vdao.findAllWithDetails();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            for (ViolationSummary s : list) {
                violationTableModel.addRow(new Object[]{
                    s.violationId,
                    s.violatorName != null ? s.violatorName : "N/A",
                    s.licenseNumber != null ? s.licenseNumber : "N/A",
                    s.vehicleId >= 0 ? s.vehicleId : "N/A",
                    s.plateNumber != null ? s.plateNumber : "N/A",
                    s.typeDescription,
                    s.offenseNumber,
                    String.format("%.2f", s.fineAmount),
                    sdf.format(s.violationDate),
                    s.paymentStatus != null ? s.paymentStatus : "UNPAID",
                    "View"
                });
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
    }

    /* ===================== Events ===================== */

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
    }

    private void resetLinking() {
        selectedViolatorId = -1;
        selectedVehicleId = -1;
        editingViolationId = -1;
        valViolatorId.setText("—");
        valViolatorName.setText("—");
        valViolatorLicense.setText("—");
        valViolatorAddress.setText("—");
        valVehicleId.setText("—");
        valVehiclePlate.setText("—");
        valVehicleType.setText("—");
        valVehicleBrandModel.setText("—");
        cmbSelectVehicle.removeAllItems();
        cmbSelectVehicle.addItem("-1 | Select Registered Vehicle");
        lblNoVehicles.setVisible(false);
        clearViolation();
    }

    private void loadVehiclesForViolator(int violatorId) {
        cmbSelectVehicle.removeAllItems();
        cmbSelectVehicle.addItem("-1 | Select Registered Vehicle");
        boolean any = false;
        try {
            List<Vehicle> list = vehDao.findByViolator(violatorId);
            for (Vehicle ve : list) {
                if (!ve.isActive()) continue;
                cmbSelectVehicle.addItem(ve.getVehicleId() + " | " + ve.getPlateNumber()
                        + " – " + ve.getVehicleType() + " – " + ve.getBrand() + " " + ve.getModel());
                any = true;
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        lblNoVehicles.setVisible(!any);
        cmbSelectVehicle.setEnabled(any);
        clearViolation();
    }

    private void onVehicleSelected() {
        Object sel = cmbSelectVehicle.getSelectedItem();
        if (sel == null || sel.toString().startsWith("-1 | Select")) {
            selectedVehicleId = -1;
            valVehicleId.setText("—");
            valVehiclePlate.setText("—");
            valVehicleType.setText("—");
            valVehicleBrandModel.setText("—");
            return;
        }
        try {
            int vehicleId = Integer.parseInt(sel.toString().split("\\|")[0].trim());
            selectedVehicleId = vehicleId;
            Vehicle v = vehDao.findById(vehicleId);
            if (v != null) {
                valVehicleId.setText(String.valueOf(v.getVehicleId()));
                valVehiclePlate.setText(v.getPlateNumber());
                valVehicleType.setText(v.getVehicleType());
                valVehicleBrandModel.setText(v.getBrand() + " " + v.getModel());
            }
        } catch (NumberFormatException ex) { /* ignore */ }
    }

    private void onViolationTypeSelected() {
        Object sel = cmbViolationType.getSelectedItem();
        if (sel == null || sel.toString().startsWith("Select")) {
            cmbOffenseNumber.setSelectedIndex(0);
            txtFineAmount.setText("—");
            return;
        }
        String code = sel.toString().split(" - ")[0].trim();
        ViolationType type = violationTypeMap.get(code);
        if (type == null) return;

        // Auto-suggest offense number: count prior violations for this violator + type
        int offenseNumber = 1;
        if (selectedViolatorId > 0) {
            try {
                offenseNumber = vdao.countPriorViolations(selectedViolatorId, type.getViolationTypeId()) + 1;
            } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        }
        // Cap at 3rd offense index
        int comboIndex = Math.min(Math.max(offenseNumber, 1), 3);
        cmbOffenseNumber.setSelectedIndex(comboIndex);
        recomputeFine(type);
    }

    /** Recompute fine from violation type + selected offense number. */
    private void onOffenseNumberSelected() {
        Object typeSel = cmbViolationType.getSelectedItem();
        if (typeSel == null || typeSel.toString().startsWith("Select")) {
            txtFineAmount.setText("—");
            return;
        }
        Object offenseSel = cmbOffenseNumber.getSelectedItem();
        if (offenseSel == null || offenseSel.toString().startsWith("Select")) {
            txtFineAmount.setText("—");
            return;
        }
        String code = typeSel.toString().split(" - ")[0].trim();
        ViolationType type = violationTypeMap.get(code);
        if (type == null) return;

        String offenseStr = offenseSel.toString().replace(" offense", "").replace("st", "").replace("nd", "").replace("rd", "").trim();
        int offenseNumber;
        try {
            offenseNumber = Integer.parseInt(offenseStr);
        } catch (NumberFormatException ex) {
            offenseNumber = 1;
        }
        recomputeFine(type, offenseNumber);
    }

    private void recomputeFine(ViolationType type) {
        int offenseNumber = 1;
        String sel = cmbOffenseNumber.getSelectedItem() == null ? "1st offense" : cmbOffenseNumber.getSelectedItem().toString();
        String numStr = sel.replace(" offense", "").replace("st", "").replace("nd", "").replace("rd", "").trim();
        try {
            offenseNumber = Integer.parseInt(numStr);
        } catch (NumberFormatException ex) { offenseNumber = 1; }
        recomputeFine(type, offenseNumber);
    }

    private void recomputeFine(ViolationType type, int offenseNumber) {
        Double fine = null;
        try {
            fine = vdao.getApplicableFine(type.getViolationTypeId(), offenseNumber);
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        txtFineAmount.setText(fine != null ? String.format("₱ %.2f", fine) : "—");
    }

    private void onViolationTableSelected() {
        int row = tblViolations.getSelectedRow();
        if (row < 0) return;
        int id;
        try {
            id = Integer.parseInt(String.valueOf(violationTableModel.getValueAt(row, 0)));
        } catch (NumberFormatException ex) {
            showMsg("Invalid violation record.", false);
            return;
        }
        try {
            Violation v = vdao.findById(id);
            if (v != null) {
                editingViolationId = v.getViolationId();
                txtViolationId.setText(String.valueOf(v.getViolationId()));
                selectedViolatorId = v.getViolatorId();
                selectedVehicleId = v.getVehicleId() != null ? v.getVehicleId() : -1;
                // Select violator in combo
                for (int i = 0; i < cmbSelectViolator.getItemCount(); i++) {
                    String item = cmbSelectViolator.getItemAt(i);
                    try {
                        if (Integer.parseInt(item.split("\\|")[0].trim()) == selectedViolatorId) {
                            cmbSelectViolator.setSelectedIndex(i);
                            break;
                        }
                    } catch (Exception ignored) {}
                }
                txtApprehensionLocation.setText(v.getViolationLocation());
                txtRemarks.setText(v.getDescription());
                // Set offense number combo from table
                int offenseNum = 1;
                try {
                    offenseNum = Integer.parseInt(String.valueOf(violationTableModel.getValueAt(row, 6)));
                } catch (Exception ignored) {}
                int comboIdx = Math.min(Math.max(offenseNum, 1), 3);
                cmbOffenseNumber.setSelectedIndex(comboIdx);
                btnViolationSave.setEnabled(false);
                btnViolationUpdate.setEnabled(Session.getInstance().isAdministrator());
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
    }

    /* ===================== Operations ===================== */

    private void saveViolation() {
        if (selectedViolatorId < 0) {
            showMsg("Please select a registered violator.", false);
            return;
        }
        if (selectedVehicleId < 0) {
            showMsg("Please select a registered vehicle.", false);
            return;
        }
        Object vtSel = cmbViolationType.getSelectedItem();
        if (vtSel == null || vtSel.toString().startsWith("Select")) {
            showMsg("Please select a violation type.", false);
            return;
        }
        String code = vtSel.toString().split(" - ")[0].trim();
        ViolationType type = violationTypeMap.get(code);
        if (type == null) {
            showMsg("Invalid violation type.", false);
            return;
        }

        String location = txtApprehensionLocation.getText().trim();
        String remarks = txtRemarks.getText().trim();
        if (location.isEmpty()) {
            showMsg("Apprehension Location is required.", false);
            return;
        }

        Object offenseSel = cmbOffenseNumber.getSelectedItem();
        if (offenseSel == null || offenseSel.toString().startsWith("Select")) {
            showMsg("Please select an offense number (1st/2nd/3rd).", false);
            return;
        }
        String offenseStr = offenseSel.toString().replace(" offense", "").replace("st", "").replace("nd", "").replace("rd", "").trim();
        int offenseNumber;
        try {
            offenseNumber = Integer.parseInt(offenseStr);
        } catch (NumberFormatException ex) {
            showMsg("Invalid offense number.", false);
            return;
        }

        Date date = combineDateTime((Date) txtApprehensionDate.getValue(), (Date) txtApprehensionTime.getValue());

        double fine = 0;
        try {
            String fineText = txtFineAmount.getText().replace("₱", "").trim();
            fine = Double.parseDouble(fineText);
        } catch (NumberFormatException ex) {
            showMsg("Invalid fine amount.", false);
            return;
        }

        if (vdao.save(selectedViolatorId, selectedVehicleId, Session.getInstance().getPersonnelId(),
                type.getViolationTypeId(), new Timestamp(date.getTime()), location, remarks, fine)) {
            showMsg("Violation saved.", true);
            loadViolationsTable();
            clearViolation();
            // Notify Digital T.O.P. Generator so the new violation appears in its combo box
            if (container != null) {
                container.notifyViolationSaved();
            }
        } else {
            showMsg("Save failed.", false);
        }
    }

    private void updateViolation() {
        if (editingViolationId < 0) {
            showMsg("No violation selected for update.", false);
            return;
        }
        if (!Session.getInstance().isAdministrator()) {
            showMsg("Update is restricted to Administrator.", false);
            return;
        }
        Object vtSel = cmbViolationType.getSelectedItem();
        if (vtSel == null || vtSel.toString().startsWith("Select")) {
            showMsg("Please select a violation type.", false);
            return;
        }
        String code = vtSel.toString().split(" - ")[0].trim();
        ViolationType type = violationTypeMap.get(code);
        if (type == null) return;

        String location = txtApprehensionLocation.getText().trim();
        if (location.isEmpty()) {
            showMsg("Apprehension Location is required.", false);
            return;
        }

        Object offenseSel = cmbOffenseNumber.getSelectedItem();
        if (offenseSel == null || offenseSel.toString().startsWith("Select")) {
            showMsg("Please select an offense number (1st/2nd/3rd).", false);
            return;
        }
        String offenseStr = offenseSel.toString().replace(" offense", "").replace("st", "").replace("nd", "").replace("rd", "").trim();
        int offenseNumber;
        try {
            offenseNumber = Integer.parseInt(offenseStr);
        } catch (NumberFormatException ex) {
            showMsg("Invalid offense number.", false);
            return;
        }

        Date date = combineDateTime((Date) txtApprehensionDate.getValue(), (Date) txtApprehensionTime.getValue());

        double fine = 0;
        try {
            String fineText = txtFineAmount.getText().replace("₱", "").trim();
            fine = Double.parseDouble(fineText);
        } catch (NumberFormatException ex) {
            showMsg("Invalid fine amount.", false);
            return;
        }

        if (vdao.update(editingViolationId, selectedViolatorId,
                selectedVehicleId >= 0 ? selectedVehicleId : null,
                Session.getInstance().getPersonnelId(),
                type.getViolationTypeId(), new Timestamp(date.getTime()),
                location, remarks(), fine)) {
            showMsg("Violation updated.", true);
            loadViolationsTable();
            clearViolation();
        } else {
            showMsg("Update failed.", false);
        }
    }

    private String remarks() {
        String r = txtRemarks.getText().trim();
        return r.isEmpty() ? "-" : r;
    }

    private void clearViolation() {
        txtViolationId.setText("");
        cmbViolationType.setSelectedIndex(0);
        cmbOffenseNumber.setSelectedIndex(0);
        txtFineAmount.setText("—");
        txtApprehensionDate.setValue(new Date());
        txtApprehensionTime.setValue(new Date());
        txtApprehensionLocation.setText("");
        txtApprehendingOfficer.setText(Session.getInstance().getFullName());
        txtAssignedOffice.setText(Session.getInstance().getRoleName() + " — LTO Region XI");
        txtRemarks.setText("");
        editingViolationId = -1;
        btnViolationSave.setEnabled(true);
        btnViolationUpdate.setEnabled(false);
    }

    private void archiveViolation() {
        if (editingViolationId < 0) {
            showMsg("No violation selected to archive.", false);
            return;
        }
        if (!Session.getInstance().isAdministrator()) {
            showMsg("Archive is restricted to Administrator.", false);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Archive violation #" + editingViolationId + "?") == JOptionPane.YES_OPTION) {
            int personnelId = Session.getInstance().getPersonnelId();
            ActivityLogService audit = ServiceFactory.getActivityLogService();
            audit.log(personnelId, "ARCHIVE_VIOLATION", "violations", editingViolationId, null, "Archived violation");
            if (vdao.setArchivedStatus(editingViolationId, "ARCHIVED")) {
                showMsg("Violation archived.", true);
                loadViolationsTable();
                clearViolation();
            } else {
                showMsg("Archive failed.", false);
            }
        }
    }

    private void restoreViolation() {
        if (editingViolationId < 0) {
            showMsg("No violation selected to restore.", false);
            return;
        }
        if (!Session.getInstance().isAdministrator()) {
            showMsg("Restore is restricted to Administrator.", false);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Restore violation #" + editingViolationId + "?") == JOptionPane.YES_OPTION) {
            int personnelId = Session.getInstance().getPersonnelId();
            ActivityLogService audit = ServiceFactory.getActivityLogService();
            audit.log(personnelId, "RESTORE_VIOLATION", "violations", editingViolationId, null, "Restored violation");
            if (vdao.setArchivedStatus(editingViolationId, "ACTIVE")) {
                showMsg("Violation restored.", true);
                loadViolationsTable();
                clearViolation();
            } else {
                showMsg("Restore failed.", false);
            }
        }
    }

    /* ===================== Helpers ===================== */

    private Date combineDateTime(Date datePart, Date timePart) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(datePart != null ? datePart : new Date());
        Calendar timeCal = Calendar.getInstance();
        timeCal.setTime(timePart != null ? timePart : new Date());
        cal.set(Calendar.HOUR_OF_DAY, timeCal.get(Calendar.HOUR_OF_DAY));
        cal.set(Calendar.MINUTE, timeCal.get(Calendar.MINUTE));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    /* ===================== Cell Renderers ===================== */

    private static class StatusBadgeRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            String s = value == null ? "" : value.toString().toUpperCase();
            JLabel badge = UiKit.statusBadge(s);
            badge.setHorizontalAlignment(SwingConstants.CENTER);
            badge.setOpaque(true);
            badge.setBorder(new EmptyBorder(3, 10, 3, 10));
            if (selected) badge.setBackground(new Color(235, 245, 255));
            return badge;
        }
    }

    private static class FineRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            c.setForeground(UiKit.SLATE_900);
            c.setFont(UiKit.F_MONO_B);
            if (value != null) c.setText("₱" + String.format("%.2f", Double.parseDouble(value.toString())));
            c.setBorder(new EmptyBorder(0, 12, 0, 12));
            return c;
        }
    }
}

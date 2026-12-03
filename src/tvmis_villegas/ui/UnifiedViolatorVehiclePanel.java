package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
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
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.service.ViolatorService;

/**
 * Traffic Apprehension Management — three-tab workflow:
 *   <b>Tab 1:</b> Violator &amp; Vehicle Information (encoding)
 *   <b>Tab 2:</b> Violation Information (record violation with fine)
 *   <b>Tab 3:</b> Violation Records (view/search all saved violations)
 *
 * <p>Saves violator → vehicle → violation chain. Every saved violation is
 * automatically available for Digital T.O.P. generation.</p>
 */
public class UnifiedViolatorVehiclePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private final VehicleService vehDao = ServiceFactory.getVehicleService();
    private final ViolationService vdao = ServiceFactory.getViolationService();
    private final ViolationTypeService vtypeDao = ServiceFactory.getViolationTypeService();

    // ---- Tab 1: Violator form ----
    private PlaceholderTextField txtViolatorId, txtViolatorName, txtLicenseNo, txtViolatorAddress;
    private JButton btnViolatorAdd, btnViolatorUpdate, btnViolatorDelete, btnViolatorClear;
    private int editingViolatorId = -1;

    // ---- Tab 1: Vehicle form ----
    private PlaceholderTextField txtVehiclePlate, txtVehicleBrand, txtVehicleModel,
            txtVehicleColor, txtVehicleBodyType, txtVehicleYearModel, txtVehicleEngineNo,
            txtVehicleChassisNo, txtVehicleMvFileNo, txtVehicleClassification;
    private JComboBox<String> cmbVehicleType, cmbVehicleFuelType, cmbVehicleViolator;
    private JComboBox<String> cmbVehicleViolatorLookup;
    private JPanel vehicleTabPanel;
    private JButton btnVehicleAdd, btnVehicleUpdate, btnVehicleDelete, btnVehicleClear;
    private int editingVehicleId = -1;

    // ---- Tab 2: Violation form ----
    private JTextField txtViolationId;
    private JComboBox<String> cmbViolationViolator;
    private JComboBox<String> cmbViolationVehicle;
    private JComboBox<String> cmbViolationType;
    private JTextField txtFineAmount;
    private JSpinner txtApprehensionDate;
    private JSpinner txtApprehensionTime;
    private JTextField txtLocation;
    private JTextArea txtRemarks;
    private JButton btnViolationSave, btnViolationUpdate, btnViolationDelete, btnViolationClear;
    private int editingViolationId = -1;

    // violation type code -> fine amount (loaded from DB)
    private final Map<String, Double> violationTypeMap = new LinkedHashMap<>();

    // ---- Tab 3: Records table ----
    private JTable tblViolations;

    private final boolean isAdmin;
    private final boolean isAgent;

    public UnifiedViolatorVehiclePanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        isAdmin = Session.getInstance().isAdministrator();
        isAgent = Session.getInstance().isAgent();

        // ============ TITLE ============
        JPanel titleBar = new JPanel(new BorderLayout(0, 0));
        titleBar.setOpaque(false);
        titleBar.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel title = new JLabel("TRAFFIC APPREHENSION MANAGEMENT");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.NAVY);
        titleBar.add(title, BorderLayout.WEST);
        // Role indicator badge
        JLabel roleBadge = UiKit.infoChip(
            isAgent ? "AGENT — Violator Information Only" : "ADMINISTRATOR — Full Access",
            isAgent ? UiKit.AMBER : UiKit.GREEN);
        titleBar.add(roleBadge, BorderLayout.EAST);
        add(titleBar, BorderLayout.NORTH);

        // ============ TABBED PANE ============
        JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
        tabs.setFont(UiKit.F_SECTION);

        tabs.addTab("Violator Information", Icons.get(Icons.Kind.ID_CARD, 16, UiKit.SLATE_500), buildTabViolator());
        vehicleTabPanel = buildTabVehicle();
        tabs.addTab("Vehicle Information", Icons.get(Icons.Kind.VEHICLE, 16, UiKit.SLATE_500), vehicleTabPanel);
        if (!isAgent) {
            tabs.addTab("Violation Information", Icons.get(Icons.Kind.APPREHENSION, 16, UiKit.SLATE_500), buildTab2());
        }
        tabs.addTab("Violation Records", Icons.get(Icons.Kind.ARCHIVE, 16, UiKit.SLATE_500), buildTab3());

        add(tabs, BorderLayout.CENTER);

        // ============ EVENTS ============
        btnViolatorAdd.addActionListener(e -> saveViolator());
        btnViolatorUpdate.addActionListener(e -> updateViolator());
        btnViolatorDelete.addActionListener(e -> deactivateViolator());
        btnViolatorClear.addActionListener(e -> clearViolator());

        if (!isAgent) {
            btnVehicleAdd.addActionListener(e -> saveVehicle());
            btnVehicleUpdate.addActionListener(e -> updateVehicle());
            btnVehicleDelete.addActionListener(e -> deactivateVehicle());
            btnVehicleClear.addActionListener(e -> clearVehicle());

            btnViolationSave.addActionListener(e -> saveViolation());
            btnViolationUpdate.addActionListener(e -> updateViolation());
            btnViolationDelete.addActionListener(e -> deleteViolation());
            btnViolationClear.addActionListener(e -> clearViolation());

            cmbViolationViolator.addActionListener(e -> onViolatorSelected());
            cmbViolationType.addActionListener(e -> onViolationTypeSelected());
        }

        loadViolatorComboTab1();
        refreshVehicleViolatorCombo();
        refreshVehicleLookupCombo();
        if (!isAgent) {
            loadViolationCombo();
        }
    }

    /* ================= Tab 1a: Violator Information ================= */

    private JPanel buildTabViolator() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UiKit.SLATE_100);

        // ---- Step navigation header ----
        JPanel stepBar = new JPanel(new BorderLayout(0, 0));
        stepBar.setOpaque(false);
        JLabel stepNum = new JLabel("01");
        stepNum.setFont(UiKit.lato(Font.BOLD, 13f));
        stepNum.setForeground(UiKit.SLATE_500);
        JLabel stepTitle = new JLabel("VIOLATOR INFORMATION");
        stepTitle.setFont(UiKit.lato(Font.BOLD, 15f));
        stepTitle.setForeground(UiKit.SLATE_900);
        JPanel stepLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        stepLeft.setOpaque(false);
        stepLeft.add(stepNum);
        stepLeft.add(stepTitle);
        stepBar.add(stepLeft, BorderLayout.WEST);
        stepBar.setBorder(new EmptyBorder(0, 0, 16, 0));
        panel.add(stepBar);

        // ---- Linked Vehicle indicator banner ----
        JPanel linkBanner = new JPanel(new BorderLayout(10, 0));
        linkBanner.setBackground(UiKit.WHITE);
        linkBanner.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(12, 16, 12, 16)));

        JLabel linkIcon = new JLabel(Icons.get(Icons.Kind.VEHICLE, 16, UiKit.LTO_BLUE));
        JLabel linkLabel = new JLabel("Linked Vehicle");
        linkLabel.setFont(UiKit.lato(Font.BOLD, 12f));
        linkLabel.setForeground(UiKit.SLATE_900);
        JLabel linkSub = new JLabel("Check whether this violator already has a registered vehicle before adding a new one.");
        linkSub.setFont(UiKit.lato(Font.PLAIN, 11f));
        linkSub.setForeground(UiKit.SLATE_500);

        JPanel leftCol = new JPanel(new BorderLayout(4, 4));
        leftCol.setOpaque(false);
        leftCol.add(linkIcon, BorderLayout.WEST);
        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);
        textCol.add(linkLabel);
        textCol.add(Box.createRigidArea(new Dimension(0, 2)));
        textCol.add(linkSub);
        leftCol.add(textCol, BorderLayout.CENTER);

        JPanel rightCol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightCol.setOpaque(false);
        rightCol.add(new JLabel("Vehicle:"));
        cmbVehicleViolatorLookup = new JComboBox<>();
        cmbVehicleViolatorLookup.setPreferredSize(new Dimension(300, 34));
        UiKit.setFieldHeight(cmbVehicleViolatorLookup);
        cmbVehicleViolatorLookup.addActionListener(e -> loadVehicleForSelectedViolatorLookup());
        rightCol.add(cmbVehicleViolatorLookup);

        linkBanner.add(leftCol, BorderLayout.WEST);
        linkBanner.add(rightCol, BorderLayout.EAST);
        panel.add(linkBanner);
        panel.add(Box.createRigidArea(new Dimension(0, 12)));

        // ---- Violator section card ----
        JPanel section = sectionCard(
            "Violator Details",
            Icons.get(Icons.Kind.ID_CARD, 16, UiKit.LTO_BLUE),
            new Object[][]{
                {"Violator ID", txtViolatorId = new PlaceholderTextField("Auto-generated"), true},
                {"Full Name *", txtViolatorName = new PlaceholderTextField("Enter full name"), true},
                {"Driver's License Number *", txtLicenseNo = new PlaceholderTextField("Enter license number"), true},
                {"Complete Address *", txtViolatorAddress = new PlaceholderTextField("House no., street, barangay, city"), true},
            });

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setBorder(new EmptyBorder(12, 16, 16, 16));
        btnViolatorAdd = UiKit.primaryButton("Save Violator",
            Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE));
        btnViolatorUpdate = UiKit.primaryButton("Update Violator",
            Icons.get(Icons.Kind.EDIT, 16, UiKit.WHITE));
        btnViolatorUpdate.setEnabled(false);
        btnViolatorDelete = UiKit.dangerButton("Delete Violator",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnViolatorDelete.setEnabled(isAdmin);
        btnViolatorClear = UiKit.ghostButton("Clear Form",
            Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));
        btnRow.add(btnViolatorAdd);
        btnRow.add(btnViolatorUpdate);
        btnRow.add(btnViolatorDelete);
        btnRow.add(btnViolatorClear);
        section.add(btnRow, BorderLayout.SOUTH);

        panel.add(section);
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    /** Refreshes the violator tab's vehicle lookup combo box. */
    private void refreshVehicleLookupCombo() {
        if (cmbVehicleViolatorLookup == null) return;
        cmbVehicleViolatorLookup.removeAllItems();
        cmbVehicleViolatorLookup.addItem("Select a violator...");
        try {
            List<Violator> violators = violDao.findAll();
            for (Violator v : violators) {
                cmbVehicleViolatorLookup.addItem(v.getViolatorId() + " | " + v.getFullName()
                        + " | " + v.getLicenseNumber());
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    /** Loads vehicle info for the violator selected in the violator tab's lookup combo. */
    private void loadVehicleForSelectedViolatorLookup() {
        Object sel = cmbVehicleViolatorLookup.getSelectedItem();
        if (sel == null || sel.toString().startsWith("Select")) {
            return;
        }
        try {
            int violatorId = Integer.parseInt(sel.toString().split("\\|")[0].trim());
            List<Vehicle> vehicles = vehDao.findByViolator(violatorId);
            if (vehicles != null && !vehicles.isEmpty()) {
                Vehicle v = vehicles.get(0);
                String info = String.format("%s | %s | %s | %s %s",
                    v.getPlateNumber(), v.getVehicleType(), v.getBrand(), v.getModel(), v.getYearModel());
                showMsg("Linked vehicle found: " + info, true);
            } else {
                showMsg("No vehicle registered for this violator.", true);
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    /* ================= Tab 1b: Vehicle Information ================= */

    private JPanel buildTabVehicle() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UiKit.SLATE_100);

        // ---- Step navigation header ----
        JPanel stepBar = new JPanel(new BorderLayout(0, 0));
        stepBar.setOpaque(false);
        JLabel stepNum = new JLabel("02");
        stepNum.setFont(UiKit.lato(Font.BOLD, 13f));
        stepNum.setForeground(UiKit.SLATE_500);
        JLabel stepTitle = new JLabel("VEHICLE INFORMATION");
        stepTitle.setFont(UiKit.lato(Font.BOLD, 15f));
        stepTitle.setForeground(UiKit.SLATE_900);
        JPanel stepLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        stepLeft.setOpaque(false);
        stepLeft.add(stepNum);
        stepLeft.add(stepTitle);
        stepBar.add(stepLeft, BorderLayout.WEST);
        stepBar.setBorder(new EmptyBorder(0, 0, 16, 0));
        panel.add(stepBar);

        // ---- Linked Violator selector (banner card) ----
        JPanel linkBanner = new JPanel(new BorderLayout(10, 0));
        linkBanner.setBackground(UiKit.WHITE);
        linkBanner.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(12, 16, 12, 16)));

        JLabel linkIcon = new JLabel(Icons.get(Icons.Kind.ID_CARD, 16, UiKit.LTO_BLUE));
        JLabel linkLabel = new JLabel("Link Vehicle to Violator");
        linkLabel.setFont(UiKit.lato(Font.BOLD, 12f));
        linkLabel.setForeground(UiKit.SLATE_900);
        JLabel linkSub = new JLabel("Select a registered violator to associate this vehicle with. "
            + "If the violator already has a vehicle, its details will be loaded automatically.");
        linkSub.setFont(UiKit.lato(Font.PLAIN, 11f));
        linkSub.setForeground(UiKit.SLATE_500);

        JPanel leftCol = new JPanel(new BorderLayout(4, 4));
        leftCol.setOpaque(false);
        leftCol.add(linkIcon, BorderLayout.WEST);
        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);
        textCol.add(linkLabel);
        textCol.add(Box.createRigidArea(new Dimension(0, 2)));
        textCol.add(linkSub);
        leftCol.add(textCol, BorderLayout.CENTER);

        JPanel rightCol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightCol.setOpaque(false);
        rightCol.add(new JLabel("Violator:"));
        cmbVehicleViolator = new JComboBox<>();
        cmbVehicleViolator.setPreferredSize(new Dimension(300, 34));
        UiKit.setFieldHeight(cmbVehicleViolator);
        cmbVehicleViolator.addActionListener(e -> loadVehicleForSelectedViolator());
        rightCol.add(cmbVehicleViolator);

        linkBanner.add(leftCol, BorderLayout.WEST);
        linkBanner.add(rightCol, BorderLayout.EAST);
        panel.add(linkBanner);
        panel.add(Box.createRigidArea(new Dimension(0, 12)));

        // ---- Vehicle section card ----
        JPanel section = sectionCard(
            "Vehicle Details",
            Icons.get(Icons.Kind.VEHICLE, 16, UiKit.LTO_BLUE),
            new Object[][]{
                {"Vehicle Type *", cmbVehicleType = new JComboBox<>(new String[]{"Select vehicle type", "MOTORCYCLE", "CAR", "TRUCK", "BUS", "VAN"}), true},
                {"Plate Number *", txtVehiclePlate = new PlaceholderTextField("e.g. ABC 1234"), true},
                {"Make / Brand", txtVehicleBrand = new PlaceholderTextField("e.g. Honda"), false},
                {"Model / Series", txtVehicleModel = new PlaceholderTextField("e.g. Click 125"), false},
                {"Body Type", txtVehicleBodyType = new PlaceholderTextField("e.g. Motorcycle"), false},
                {"Color", txtVehicleColor = new PlaceholderTextField("Vehicle color"), false},
                {"Year Model", txtVehicleYearModel = new PlaceholderTextField("e.g. 2024"), false},
                {"Engine Number", txtVehicleEngineNo = new PlaceholderTextField("Engine number"), false},
                {"Chassis Number", txtVehicleChassisNo = new PlaceholderTextField("Chassis number"), false},
                {"MV File Number", txtVehicleMvFileNo = new PlaceholderTextField("MV file number"), false},
                {"Fuel Type", cmbVehicleFuelType = new JComboBox<>(new String[]{"Select fuel", "GASOLINE", "DIESEL", "ELECTRIC", "HYBRID"}), true},
                {"Classification", txtVehicleClassification = new PlaceholderTextField("Vehicle classification"), false},
            });
        UiKit.setFieldHeight(cmbVehicleType);
        UiKit.setFieldHeight(cmbVehicleFuelType);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setBorder(new EmptyBorder(12, 16, 16, 16));
        btnVehicleAdd = UiKit.primaryButton("Add Vehicle",
            Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE));
        btnVehicleUpdate = UiKit.primaryButton("Update Vehicle",
            Icons.get(Icons.Kind.EDIT, 16, UiKit.WHITE));
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete = UiKit.dangerButton("Delete Vehicle",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnVehicleDelete.setEnabled(false);
        btnVehicleClear = UiKit.ghostButton("Clear",
            Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));
        btnRow.add(btnVehicleAdd);
        btnRow.add(btnVehicleUpdate);
        btnRow.add(btnVehicleDelete);
        btnRow.add(btnVehicleClear);
        section.add(btnRow, BorderLayout.SOUTH);

        panel.add(section);
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    /** Refreshes the vehicle tab's violator combo box with all registered violators. */
    private void refreshVehicleViolatorCombo() {
        if (cmbVehicleViolator == null) return;
        cmbVehicleViolator.removeAllItems();
        cmbVehicleViolator.addItem("Select a violator...");
        try {
            List<Violator> violators = violDao.findAll();
            for (Violator v : violators) {
                cmbVehicleViolator.addItem(v.getViolatorId() + " | " + v.getFullName()
                        + " | " + v.getLicenseNumber());
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    /** When a violator is selected in the vehicle tab, load their existing vehicle info. */
    private void loadVehicleForSelectedViolator() {
        Object sel = cmbVehicleViolator.getSelectedItem();
        if (sel == null || sel.toString().startsWith("Select")) {
            clearVehicle();
            return;
        }
        try {
            int violatorId = Integer.parseInt(sel.toString().split("\\|")[0].trim());
            List<Vehicle> vehicles = vehDao.findByViolator(violatorId);
            if (vehicles != null && !vehicles.isEmpty()) {
                Vehicle v = vehicles.get(0); // take the first/primary vehicle
                editingVehicleId = v.getVehicleId();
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
                btnVehicleDelete.setEnabled(isAdmin);
                showMsg("Loaded existing vehicle for this violator.", true);
            } else {
                clearVehicle();
                btnVehicleAdd.setEnabled(true);
                btnVehicleUpdate.setEnabled(false);
                btnVehicleDelete.setEnabled(false);
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    /** Section card with a title + blue left border accent (HTML Section A/B pattern).
     *  Uses flexible row layout so fields size naturally instead of equal grid cells. */
    private JPanel sectionCard(String title, Icon icon, Object[][] rows) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(UiKit.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(0, 0, 0, 0)));

        // Header with blue left accent
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(12, 16, 12, 16));
        JPanel leftAccent = new JPanel(new BorderLayout(0, 0));
        leftAccent.setOpaque(false);
        leftAccent.setBorder(new EmptyBorder(0, 0, 0, 8));
        JLabel accent = new JLabel();
        accent.setOpaque(true);
        accent.setBackground(UiKit.LTO_BLUE);
        accent.setPreferredSize(new Dimension(4, 24));
        leftAccent.add(accent, BorderLayout.WEST);
        JPanel titleWrap = new JPanel(new BorderLayout(0, 2));
        titleWrap.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(UiKit.lato(Font.BOLD, 13f));
        t.setForeground(UiKit.SLATE_900);
        titleWrap.add(t, BorderLayout.NORTH);
        if (icon != null) {
            JLabel ic = new JLabel(icon);
            ic.setForeground(UiKit.LTO_BLUE);
            titleWrap.add(ic, BorderLayout.EAST);
        }
        header.add(leftAccent, BorderLayout.WEST);
        header.add(titleWrap, BorderLayout.CENTER);
        card.add(header, BorderLayout.NORTH);

        // Body: flexible row layout with labeled fields
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UiKit.WHITE);
        body.setBorder(new EmptyBorder(0, 16, 16, 16));

        // Build rows of fields — each row is a FlowLayout panel holding up to 4 labeled fields
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 8));
        row.setOpaque(false);
        int count = 0;
        for (Object[] rowData : rows) {
            String label = String.valueOf(rowData[0]);
            JComponent field = (JComponent) rowData[1];
            boolean required = rowData.length > 2 && (Boolean) rowData[2];

            JLabel l = new JLabel(label + (required ? " *" : ""));
            l.setFont(UiKit.F_LABEL);
            l.setForeground(UiKit.SLATE_700);
            l.setBorder(new EmptyBorder(0, 0, 4, 0));

            JPanel cell = new JPanel(new BorderLayout(0, 0));
            cell.setOpaque(false);
            cell.add(l, BorderLayout.NORTH);
            cell.add(field, BorderLayout.CENTER);

            row.add(cell);
            count++;

            // Wrap after 4 fields per row
            if (count % 4 == 0) {
                body.add(row);
                row = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 8));
                row.setOpaque(false);
            }
        }
        if (count % 4 != 0) {
            body.add(row);
        }

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /* ================= Tab 2: Violation Information ================= */

    private JPanel buildTab2() {
        JPanel panel = new JPanel();
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBackground(UiKit.SLATE_100);

        // Section card — navy-900 header bar, white body
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(UiKit.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(0, 0, 0, 0)));

        JPanel header = UiKit.sectionHeaderBar("VIOLATION INFORMATION",
            Icons.get(Icons.Kind.APPREHENSION, 16, UiKit.WHITE));
        header.setBorder(new EmptyBorder(8, 16, 8, 16));
        JLabel sub = new JLabel("Record violation with fine and apprehension details");
        sub.setFont(UiKit.F_FIELD.deriveFont(Font.PLAIN, 11f));
        sub.setForeground(new Color(156, 163, 175));
        sub.setBorder(new EmptyBorder(0, 0, 4, 0));
        header.add(sub, BorderLayout.SOUTH);
        card.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setBackground(UiKit.WHITE);
        body.setBorder(new EmptyBorder(16, 20, 16, 20));

        // Row 1: Violator / Vehicle selection
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        row1.setBackground(UiKit.WHITE);
        row1.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiKit.SLATE_200, 1), new EmptyBorder(8, 10, 8, 10)));

        row1.add(new JLabel("Violator:"));
        cmbViolationViolator = new JComboBox<>();
        cmbViolationViolator.setPreferredSize(new Dimension(220, 30));
        UiKit.setFieldHeight(cmbViolationViolator);
        row1.add(cmbViolationViolator);

        row1.add(new JLabel("  Vehicle:"));
        cmbViolationVehicle = new JComboBox<>();
        cmbViolationVehicle.setPreferredSize(new Dimension(200, 30));
        UiKit.setFieldHeight(cmbViolationVehicle);
        row1.add(cmbViolationVehicle);

        row1.add(new JLabel("  Violation Type:"));
        cmbViolationType = new JComboBox<>();
        cmbViolationType.setPreferredSize(new Dimension(240, 30));
        UiKit.setFieldHeight(cmbViolationType);
        row1.add(cmbViolationType);

        body.add(row1, BorderLayout.NORTH);

        // Row 2: Fine, Date, Time, Location
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        row2.setBackground(UiKit.WHITE);
        row2.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiKit.SLATE_200, 1), new EmptyBorder(8, 10, 8, 10)));

        row2.add(new JLabel("Fine Amount:"));
        txtFineAmount = new JTextField();
        txtFineAmount.setPreferredSize(new Dimension(140, 30));
        txtFineAmount.setEditable(false);
        row2.add(txtFineAmount);

        row2.add(new JLabel("  Date:"));
        txtApprehensionDate = new JSpinner(new SpinnerDateModel());
        txtApprehensionDate.setEditor(new JSpinner.DateEditor(txtApprehensionDate, "yyyy-MM-dd"));
        txtApprehensionDate.setPreferredSize(new Dimension(110, 30));
        row2.add(txtApprehensionDate);

        row2.add(new JLabel("  Time:"));
        txtApprehensionTime = new JSpinner(new SpinnerDateModel());
        txtApprehensionTime.setEditor(new JSpinner.DateEditor(txtApprehensionTime, "HH:mm"));
        txtApprehensionTime.setPreferredSize(new Dimension(90, 30));
        row2.add(txtApprehensionTime);

        row2.add(new JLabel("  Location:"));
        txtLocation = new JTextField();
        txtLocation.setPreferredSize(new Dimension(200, 30));
        row2.add(txtLocation);

        body.add(row2, BorderLayout.CENTER);

        // Row 3: Remarks
        JPanel row3 = new JPanel(new BorderLayout(0, 6));
        row3.setBackground(UiKit.WHITE);
        row3.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiKit.SLATE_200, 1), new EmptyBorder(8, 10, 8, 10)));

        row3.add(new JLabel("Remarks:"), BorderLayout.WEST);
        txtRemarks = new JTextArea(3, 40);
        txtRemarks.setLineWrap(true);
        txtRemarks.setWrapStyleWord(true);
        txtRemarks.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiKit.SLATE_200, 1), new EmptyBorder(4, 6, 4, 6)));
        row3.add(txtRemarks, BorderLayout.CENTER);

        body.add(row3, BorderLayout.SOUTH);

        card.add(body, BorderLayout.CENTER);
        panel.add(card, BorderLayout.NORTH);

        // Action buttons
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        btnRow.setBackground(UiKit.SLATE_100);
        btnViolationSave = UiKit.primaryButton("Save Violation",
            Icons.get(Icons.Kind.SAVE, 16, UiKit.WHITE));
        btnViolationUpdate = UiKit.primaryButton("Update Violation",
            Icons.get(Icons.Kind.EDIT, 16, UiKit.WHITE));
        btnViolationUpdate.setEnabled(false);
        btnViolationDelete = UiKit.dangerButton("Delete Violation",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnViolationDelete.setEnabled(false);
        btnViolationClear = UiKit.ghostButton("Clear",
            Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));
        btnRow.add(btnViolationSave);
        btnRow.add(btnViolationUpdate);
        btnViolationDelete.setEnabled(isAdmin);
        btnRow.add(btnViolationDelete);
        btnRow.add(btnViolationClear);
        panel.add(btnRow, BorderLayout.SOUTH);
        return panel;
    }

    /* ================= Tab 3: Violation Records ================= */

    private JPanel buildTab3() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UiKit.SLATE_100);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        bar.setBackground(UiKit.SLATE_100);
        PlaceholderTextField txtSearch = new PlaceholderTextField("Search violator, plate, type…");
        txtSearch.setPreferredSize(new Dimension(260, 30));
        JButton btnRefresh = UiKit.primaryButton("Refresh");
        btnRefresh.addActionListener(e -> loadViolationRecords(txtSearch.getText().trim()));
        JButton btnArchive = UiKit.dangerButton("Archive Selected");
        btnArchive.setEnabled(isAdmin);
        btnArchive.addActionListener(e -> archiveSelectedViolation());
        bar.add(txtSearch);
        bar.add(btnRefresh);
        bar.add(btnArchive);

        tblViolations = new JTable();
        JScrollPane scroll = new JScrollPane(tblViolations);
        UiKit.styleTable(tblViolations);
        UiKit.styleScroll(scroll);

        panel.add(bar, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        loadViolationRecords("");
        return panel;
    }

    /* ================= Tab 1 operations ================= */

    private void loadViolatorComboTab1() {
        // kept as placeholder; vehicle owner linking via ApprehensionContext workflow
    }

    private void saveViolator() {
        String name = txtViolatorName.getText().trim();
        String license = txtLicenseNo.getText().trim();
        String address = txtViolatorAddress.getText().trim();

        if (name.isEmpty() || license.isEmpty()) {
            showMsg("Full Name and Driver's License Number are required.", false);
            return;
        }
        if (violDao.licenseExists(license, 0)) {
            showMsg("License number already exists.", false);
            return;
        }
        if (violDao.save(name, license, address, "")) {
            showMsg("Violator added.", true);
            Violator saved = violDao.findByLicense(license);
            if (saved != null) {
                ApprehensionContext.currentViolator = new ApprehensionContext.ViolatorContext(
                    saved.getViolatorId(), saved.getFullName(), saved.getLicenseNumber(),
                    saved.getAddress(), saved.getContactNumber(), "");
                ApprehensionContext.panel1Complete = true;
            }
            clearViolator();
            loadViolationCombo();
            refreshVehicleViolatorCombo();
            refreshVehicleLookupCombo();
        } else {
            showMsg("Add failed.", false);
        }
    }

    private void updateViolator() {
        if (editingViolatorId < 0) {
            showMsg("No violator selected for update.", false);
            return;
        }
        String name = txtViolatorName.getText().trim();
        String license = txtLicenseNo.getText().trim();
        String address = txtViolatorAddress.getText().trim();

        if (name.isEmpty() || license.isEmpty()) {
            showMsg("Full Name and Driver's License Number are required.", false);
            return;
        }
        if (violDao.licenseExists(license, editingViolatorId)) {
            showMsg("License number already exists.", false);
            return;
        }
        if (violDao.update(editingViolatorId, name, license, address, "", true)) {
            showMsg("Violator updated.", true);
            editingViolatorId = -1;
            clearViolator();
            loadViolationCombo();
        } else {
            showMsg("Update failed.", false);
        }
    }

    private void deactivateViolator() {
        if (editingViolatorId < 0) {
            showMsg("No violator selected to delete.", false);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Deactivate this violator?") == JOptionPane.YES_OPTION) {
            if (violDao.deactivate(editingViolatorId)) {
                showMsg("Violator deactivated.", true);
                editingViolatorId = -1;
                clearViolator();
                loadViolationCombo();
            } else {
                showMsg("Deactivate failed.", false);
            }
        }
    }

    private void clearViolator() {
        txtViolatorId.setText("");
        txtViolatorName.setText("");
        txtLicenseNo.setText("");
        txtViolatorAddress.setText("");
        editingViolatorId = -1;
        btnViolatorAdd.setEnabled(true);
        btnViolatorUpdate.setEnabled(false);
        btnViolatorDelete.setEnabled(false);
    }

    private void saveVehicle() {
        String plate = txtVehiclePlate.getText().trim();
        if (plate.isEmpty()) {
            showMsg("Plate Number is required.", false);
            return;
        }
        if (vehDao.plateExists(plate, 0)) {
            showMsg("Plate number already exists.", false);
            return;
        }

        // Resolve the linked violator ID from the combo box
        int linkedViolatorId = -1;
        Object sel = cmbVehicleViolator.getSelectedItem();
        if (sel != null && !sel.toString().startsWith("Select")) {
            try {
                linkedViolatorId = Integer.parseInt(sel.toString().split("\\|")[0].trim());
            } catch (NumberFormatException ex) {
                linkedViolatorId = -1;
            }
        }

        if (vehDao.save(linkedViolatorId, plate,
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
            showMsg("Vehicle added.", true);
            Vehicle saved = vehDao.findByPlate(plate);
            if (saved != null) {
                ApprehensionContext.currentVehicle = new ApprehensionContext.VehicleContext(
                    saved.getVehicleId(), saved.getPlateNumber(), saved.getVehicleType(),
                    saved.getBrand(), saved.getModel(), saved.getColor(),
                    saved.getBodyType(), saved.getYearModel(), saved.getEngineNo(),
                    saved.getChassisNo(), saved.getMvFileNo(), saved.getFuelType(),
                    saved.getClassification());
            }
            clearVehicle();
        } else {
            showMsg("Add failed.", false);
        }
    }

    private void updateVehicle() {
        if (editingVehicleId < 0) {
            showMsg("No vehicle selected for update.", false);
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
        if (vehDao.update(editingVehicleId, -1, plate,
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
        if (JOptionPane.showConfirmDialog(this, "Deactivate this vehicle?") == JOptionPane.YES_OPTION) {
            if (vehDao.deactivate(editingVehicleId)) {
                showMsg("Vehicle deactivated.", true);
                editingVehicleId = -1;
                clearVehicle();
            } else {
                showMsg("Deactivate failed.", false);
            }
        }
    }

    private void clearVehicle() {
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
        if (!isAgent) {
            btnVehicleAdd.setEnabled(true);
            btnVehicleUpdate.setEnabled(false);
            btnVehicleDelete.setEnabled(false);
        }
    }

    /* ================= Tab 2 operations ================= */

    private void loadViolationCombo() {
        cmbViolationViolator.removeAllItems();
        cmbViolationVehicle.removeAllItems();
        cmbViolationType.removeAllItems();
        violationTypeMap.clear();

        cmbViolationViolator.addItem("Select violator...");
        cmbViolationVehicle.addItem("Select vehicle...");
        cmbViolationType.addItem("Select violation type...");

        try {
            List<Violator> violators = violDao.findAll();
            for (Violator v : violators) {
                cmbViolationViolator.addItem(v.getViolatorId() + " | " + v.getFullName()
                        + " | " + v.getLicenseNumber());
            }
        } catch (Exception ex) { ex.printStackTrace(); }

        // Load violation types from DB via ViolationTypeService
        try {
            List<tvmis_villegas.model.ViolationType> types = vtypeDao.findAll();
            for (tvmis_villegas.model.ViolationType t : types) {
                String code = t.getViolationCode();
                String desc = t.getDescription();
                double fine = t.getFineAmount();
                violationTypeMap.put(code, fine);
                cmbViolationType.addItem(code + " - " + desc);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void onViolatorSelected() {
        Object sel = cmbViolationViolator.getSelectedItem();
        if (sel == null || sel.toString().startsWith("Select")) {
            cmbViolationVehicle.removeAllItems();
            cmbViolationVehicle.addItem("Select vehicle...");
            return;
        }
        try {
            int violatorId = Integer.parseInt(sel.toString().split("\\|")[0].trim());
            cmbViolationVehicle.removeAllItems();
            cmbViolationVehicle.addItem("Select vehicle...");
            List<Vehicle> vehicles = vehDao.findByViolator(violatorId);
            for (Vehicle ve : vehicles) {
                cmbViolationVehicle.addItem(ve.getVehicleId() + " | " + ve.getPlateNumber()
                        + " | " + ve.getBrand() + " " + ve.getModel());
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    private void onViolationTypeSelected() {
        Object sel = cmbViolationType.getSelectedItem();
        if (sel == null || sel.toString().startsWith("Select")) {
            txtFineAmount.setText("");
            return;
        }
        String code = sel.toString().split(" - ")[0].trim();
        Double fine = violationTypeMap.get(code);
        if (fine != null) {
            txtFineAmount.setText(String.format("\u20B9 %.2f", fine));
        } else {
            txtFineAmount.setText("");
        }
    }

    private void saveViolation() {
        Object vs = cmbViolationViolator.getSelectedItem();
        Object ve = cmbViolationVehicle.getSelectedItem();
        Object vt = cmbViolationType.getSelectedItem();

        if (vs == null || vs.toString().startsWith("Select")) {
            showMsg("Please select a violator.", false);
            return;
        }
        if (ve == null || ve.toString().startsWith("Select")) {
            showMsg("Please select a vehicle.", false);
            return;
        }
        if (vt == null || vt.toString().startsWith("Select")) {
            showMsg("Please select a violation type.", false);
            return;
        }

        int violatorId = Integer.parseInt(vs.toString().split("\\|")[0].trim());
        int vehicleId = Integer.parseInt(ve.toString().split("\\|")[0].trim());
        String typeCode = vt.toString().split(" - ")[0].trim();
        double fine = violationTypeMap.getOrDefault(typeCode, 0.0);

        java.util.Date datePart = (Date) txtApprehensionDate.getValue();
        java.util.Date timePart = (Date) txtApprehensionTime.getValue();
        String location = txtLocation.getText().trim();
        String remarks = txtRemarks.getText().trim();

        if (datePart == null || timePart == null || location.isEmpty()) {
            showMsg("Date, Time, and Location are required.", false);
            return;
        }

        java.util.Date date = combineDateTime(datePart, timePart);

        if (vdao.save(violatorId, vehicleId, Session.getInstance().getPersonnelId(),
                0, new Timestamp(date.getTime()), location, typeCode, fine)) {
            showMsg("Violation saved.", true);
            ApprehensionContext.panel2Complete = true;
            clearViolation();
            loadViolationRecords("");
        } else {
            showMsg("Save failed.", false);
        }
    }

    private void updateViolation() {
        if (editingViolationId < 0) {
            showMsg("No violation selected for update.", false);
            return;
        }
        Object vs = cmbViolationViolator.getSelectedItem();
        Object ve = cmbViolationVehicle.getSelectedItem();
        Object vt = cmbViolationType.getSelectedItem();
        if (vs == null || vs.toString().startsWith("Select")
            || ve == null || ve.toString().startsWith("Select")
            || vt == null || vt.toString().startsWith("Select")) {
            showMsg("Please select violator, vehicle, and violation type.", false);
            return;
        }

        int violatorId = Integer.parseInt(vs.toString().split("\\|")[0].trim());
        int vehicleId = Integer.parseInt(ve.toString().split("\\|")[0].trim());
        String typeCode = vt.toString().split(" - ")[0].trim();
        double fine = violationTypeMap.getOrDefault(typeCode, 0.0);

        java.util.Date datePart = (Date) txtApprehensionDate.getValue();
        java.util.Date timePart = (Date) txtApprehensionTime.getValue();
        String location = txtLocation.getText().trim();

        if (datePart == null || timePart == null || location.isEmpty()) {
            showMsg("Date, Time, and Location are required.", false);
            return;
        }

        java.util.Date date = combineDateTime(datePart, timePart);

        if (vdao.update(editingViolationId, violatorId, vehicleId, Session.getInstance().getPersonnelId(),
                0, new Timestamp(date.getTime()), location, typeCode, fine)) {
            showMsg("Violation updated.", true);
            editingViolationId = -1;
            clearViolation();
            loadViolationRecords("");
        } else {
            showMsg("Update failed.", false);
        }
    }

    private void deleteViolation() {
        if (editingViolationId < 0) {
            showMsg("No violation selected to delete.", false);
            return;
        }
        if (!isAdmin) {
            showMsg("Delete is restricted to Administrator.", false);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Archive this violation record?") == JOptionPane.YES_OPTION) {
            archiveSelectedViolation();
        }
    }

    private void archiveSelectedViolation() {
        int row = tblViolations.getSelectedRow();
        if (row < 0) {
            showMsg("Select a violation record to archive.", false);
            return;
        }
        int violationId = Integer.parseInt(String.valueOf(tblViolations.getValueAt(row, 0)));
        if (JOptionPane.showConfirmDialog(this, "Archive violation #" + violationId + "?") == JOptionPane.YES_OPTION) {
            if (vdao.setPaymentStatus(violationId, "ARCHIVED")) {
                showMsg("Violation archived.", true);
                loadViolationRecords("");
            } else {
                showMsg("Archive failed.", false);
            }
        }
    }

    private void clearViolation() {
        txtViolationId.setText("");
        cmbViolationViolator.setSelectedIndex(0);
        cmbViolationVehicle.setSelectedIndex(0);
        cmbViolationType.setSelectedIndex(0);
        txtFineAmount.setText("");
        txtApprehensionDate.setValue(new Date());
        txtApprehensionTime.setValue(new Date());
        txtLocation.setText("");
        txtRemarks.setText("");
        editingViolationId = -1;
        if (!isAgent) {
            btnViolationSave.setEnabled(true);
            btnViolationUpdate.setEnabled(false);
            btnViolationDelete.setEnabled(false);
        }
    }

    /* ================= Tab 3 operations ================= */

    private void loadViolationRecords(String keyword) {
        String[] cols = {"ID", "Violator", "License", "Plate", "Type", "Fine", "Date/Time", "Location", "Status"};
        javax.swing.table.DefaultTableModel model = new javax.swing.table.DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        try {
            // Single JOIN query instead of one query per row (N+1).
            List<ViolationSummary> list = (keyword.isEmpty()
                ? vdao.findAllWithDetails()
                : vdao.searchWithDetails(keyword));
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            for (ViolationSummary s : list) {
                model.addRow(new Object[]{
                    s.violationId,
                    s.violatorName != null ? s.violatorName : "N/A",
                    s.licenseNumber != null ? s.licenseNumber : "N/A",
                    s.plateNumber != null ? s.plateNumber : "N/A",
                    s.typeDescription,
                    String.format("\u20B9 %.2f", s.fineAmount),
                    sdf.format(s.violationDate),
                    s.location,
                    s.paymentStatus
                });
            }
        } catch (Exception ex) { ex.printStackTrace(); }
        tblViolations.setModel(model);
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Combines a date-only value and a time-only value (both from {@link JSpinner}
     * pickers) into a single {@link Date}, so no free-text parsing is required.
     */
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
}

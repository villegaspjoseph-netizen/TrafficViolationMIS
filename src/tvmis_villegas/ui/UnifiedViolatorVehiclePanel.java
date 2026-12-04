package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
import javax.swing.JDialog;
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
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.util.ErrorReporter;

/**
 * Traffic Apprehension Management — reworked to match the TVMIS XI specification.
 *
 * <ul>
 *   <li>Sub-tab pill navigation: "Violator &amp; Vehicle" / "Violation Records".</li>
 *   <li>Section A: Violator Information form grid (Violator ID auto-generated, Full Name,
 *       Driver's License Number, Complete Address) with Save/Update/Delete/Clear.</li>
 *   <li>Section B: Vehicle Information with "Select Registered Violator" combo, read-only
 *       selected-violator summary, "Select Registered Vehicle" combo filtered by violator,
 *       vehicle fields grid, and Add/Save/Update/Delete/Clear vehicle actions.</li>
 *   <li>Violator-&gt;Vehicle linking workflow: saving a violator refreshes the violator combo;
 *       selecting a violator loads their details and associated vehicles; selecting a vehicle
 *       auto-loads its fields.</li>
 *   <li>Violation Records table with expanded columns (Apprehension ID, Violator ID, Violator
 *       Name, License Number, Vehicle ID, Plate Number, Vehicle Type, Violation Type, Offense
 *       Number, Fine Amount, Apprehension Date, T.O.P. Status, Action), search, status/type/date
 *       filters, refresh, + New Violation, and admin-only archive.</li>
 *   <li>Role-gated: AGENT and ADMIN can create/update violators, vehicles and violations; DELETE
 *       and Archive are ADMIN-only and are validated in the backend, not hidden alone.</li>
 * </ul>
 *
 * <p>All writes go through the service layer (prepared statements). {@code login.java} and
 * {@code SignUp.java} are intentionally left untouched.</p>
 */
public class UnifiedViolatorVehiclePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private final VehicleService vehDao = ServiceFactory.getVehicleService();
    private final ViolationService vdao = ServiceFactory.getViolationService();
    private final ViolationTypeService vtypeDao = ServiceFactory.getViolationTypeService();

    private final boolean isAdmin;
    private final boolean isAgent;

    // ---- Violator form ----
    private PlaceholderTextField txtViolatorId, txtViolatorName, txtLicenseNo, txtViolatorAddress;
    private JButton btnViolatorAdd, btnViolatorUpdate, btnViolatorDelete, btnViolatorClear;
    private int editingViolatorId = -1;

    // ---- Vehicle linking & form ----
    private JComboBox<String> cmbVehicleViolator;   // "Select Registered Violator"
    private JPanel pSelViolatorId, pSelViolatorName, pSelViolatorLicense, pSelViolatorAddress;
    private JLabel valSelViolatorId, valSelViolatorName, valSelViolatorLicense, valSelViolatorAddress;
    private JComboBox<String> cmbVehicleVehicle;    // "Select Registered Vehicle"
    private JLabel lblNoVehicles;
    private PlaceholderTextField txtVehicleId, txtVehiclePlate, txtVehicleBrand, txtVehicleModel,
            txtVehicleColor, txtVehicleBodyType, txtVehicleYearModel, txtVehicleEngineNo,
            txtVehicleChassisNo, txtVehicleMvFileNo, txtVehicleClassification;
    private JComboBox<String> cmbVehicleType, cmbVehicleFuelType;
    private JButton btnVehicleAddNew, btnVehicleAdd, btnVehicleUpdate, btnVehicleDelete, btnVehicleClear;
    private int editingVehicleId = -1;
    private int selectedViolatorId = -1;
    private int selectedVehicleId = -1;

    // ---- Violation recording ----
    private final Map<String, ViolationType> violationTypeMap = new LinkedHashMap<>();

    // ---- Records table ----
    private JTable tblViolations;
    private JComboBox<String> cmbStatusFilter, cmbTypeFilter, cmbDateFilter;
    private PlaceholderTextField txtRecordSearch;
    private JPanel emptyLabel;

    // Sub-tab switching
    private JPanel cardContainer;
    private JPanel cardViolatorVehicle;
    private JPanel cardViolationRecords;

    public UnifiedViolatorVehiclePanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        isAdmin = Session.getInstance().isAdministrator();
        isAgent = Session.getInstance().isAgent();

        buildUI();
        wireEvents();
        loadInitialData();
    }

    /* ===================== UI Construction ===================== */

    private void buildUI() {
        // ---- Title bar ----
        JPanel titleBar = new JPanel(new BorderLayout(0, 0));
        titleBar.setOpaque(false);
        titleBar.setBorder(new EmptyBorder(0, 0, 6, 0));
        JLabel title = new JLabel("Traffic Apprehension Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.SLATE_900);
        JLabel subtitle = new JLabel("Register violators, manage vehicle information, and record traffic apprehensions within LTO Region XI.");
        subtitle.setFont(UiKit.F_PAGE_SUB);
        subtitle.setForeground(UiKit.SLATE_500);
        titleBar.add(title, BorderLayout.NORTH);
        titleBar.add(subtitle, BorderLayout.SOUTH);
        add(titleBar, BorderLayout.NORTH);

        // ---- Sub-tab pill navigation ----
        JPanel navBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        navBar.setOpaque(false);
        navBar.setAlignmentX(0.0f);
        navBar.setBorder(new EmptyBorder(0, 0, 10, 0));

        JButton tabVV = subTabButton("Violator & Vehicle", Icons.get(Icons.Kind.ID_CARD, 16, UiKit.LTO_BLUE), true);
        JButton tabVR = subTabButton("Violation Records", Icons.get(Icons.Kind.DOCUMENT, 16, UiKit.SLATE_500), false);

        navBar.add(tabVV);
        navBar.add(tabVR);
        add(navBar, BorderLayout.CENTER);

        // ---- Card container ----
        cardContainer = new JPanel(new java.awt.CardLayout());
        cardContainer.setOpaque(false);
        cardContainer.setAlignmentX(0.0f);

        cardViolatorVehicle = buildViolatorVehicleContent();
        cardViolationRecords = buildViolationRecordsContent();

        cardContainer.add(cardViolatorVehicle, "vv");
        cardContainer.add(cardViolationRecords, "vr");

        // Scrollable center so content fits different window sizes
        JScrollPane scroll = new JScrollPane(cardContainer);
        scroll.setBorder(null);
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        add(scroll, java.awt.BorderLayout.SOUTH);

        tabVV.addActionListener(e -> {
            java.awt.CardLayout cl = (java.awt.CardLayout) cardContainer.getLayout();
            cl.show(cardContainer, "vv");
            setSubTabActive(tabVV, tabVR);
        });
        tabVR.addActionListener(e -> {
            java.awt.CardLayout cl = (java.awt.CardLayout) cardContainer.getLayout();
            cl.show(cardContainer, "vr");
            setSubTabActive(tabVR, tabVV);
            loadViolationRecords("", "All Status", "All Types", "All");
        });
    }

    private JButton subTabButton(String text, Icon icon, boolean active) {
        JButton b = new JButton(text, icon);
        b.setFont(UiKit.F_LABEL);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setIconTextGap(6);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setAlignmentY(Component.TOP_ALIGNMENT);
        if (active) {
            b.setForeground(UiKit.LTO_BLUE);
            b.setFont(UiKit.F_LABEL.deriveFont(Font.BOLD, 12f));
            b.setBorder(new EmptyBorder(0, 0, 2, 0));
        } else {
            b.setForeground(UiKit.SLATE_500);
            b.setBorder(new EmptyBorder(0, 0, 2, 0));
        }
        b.putClientProperty("subtab.active", active ? Boolean.TRUE : Boolean.FALSE);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                if (Boolean.FALSE.equals(b.getClientProperty("subtab.active"))) {
                    b.setForeground(UiKit.SLATE_700);
                }
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                if (Boolean.FALSE.equals(b.getClientProperty("subtab.active"))) {
                    b.setForeground(UiKit.SLATE_500);
                }
            }
        });
        return b;
    }

    private void setSubTabActive(JButton active, JButton inactive) {
        active.putClientProperty("subtab.active", Boolean.TRUE);
        active.setForeground(UiKit.LTO_BLUE);
        active.setFont(UiKit.F_LABEL.deriveFont(Font.BOLD, 12f));
        inactive.putClientProperty("subtab.active", Boolean.FALSE);
        inactive.setForeground(UiKit.SLATE_500);
        inactive.setFont(UiKit.F_LABEL);
    }

    /* ===== Sub-tab 1: Violator & Vehicle ===== */

    private JPanel buildViolatorVehicleContent() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UiKit.SLATE_100);
        panel.setAlignmentX(0.0f);

        // ---- Step header ----
        JPanel stepBar = new JPanel(new BorderLayout(0, 0));
        stepBar.setOpaque(false);
        stepBar.setBorder(new EmptyBorder(0, 0, 4, 0));
        JPanel stepLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        stepLeft.setOpaque(false);
        JLabel stepNum = new JLabel("01");
        stepNum.setFont(UiKit.lato(Font.BOLD, 13f));
        stepNum.setForeground(UiKit.SLATE_500);
        JLabel stepTitle = new JLabel("VIOLATOR AND VEHICLE INFORMATION");
        stepTitle.setFont(UiKit.lato(Font.BOLD, 15f));
        stepTitle.setForeground(UiKit.SLATE_900);
        stepLeft.add(stepNum);
        stepLeft.add(stepTitle);
        stepBar.add(stepLeft, BorderLayout.WEST);
        JLabel reqNote = new JLabel("Fields marked with <span style='color:#dc2626;font-weight:bold'>*</span> are required");
        reqNote.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 11f));
        reqNote.setForeground(UiKit.SLATE_500);
        stepBar.add(reqNote, BorderLayout.EAST);
        panel.add(stepBar);

        // ---- Link Vehicle to Violator card ----
        panel.add(buildLinkVehicleCard());
        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        // ---- Section A: Violator Information ----
        panel.add(buildSectionA());
        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        // ---- Section B: Vehicle Information ----
        panel.add(buildSectionB());
        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    /** "Link Vehicle to Violator" card (icon, title, subtitle, violator selector, linked pill). */
    private JPanel buildLinkVehicleCard() {
        JPanel card = new JPanel(new BorderLayout(16, 0));
        card.setBackground(UiKit.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(12, 20, 12, 20)));

        JPanel left = new JPanel(new BorderLayout(8, 0));
        left.setOpaque(false);
        JLabel linkIcon = new JLabel(Icons.get(Icons.Kind.ID_CARD, 20, UiKit.LTO_BLUE));
        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);
        JLabel linkLabel = new JLabel("Link Vehicle to Violator");
        linkLabel.setFont(UiKit.lato(Font.BOLD, 13f));
        linkLabel.setForeground(UiKit.SLATE_900);
        JLabel linkSub = new JLabel("Select a registered violator to associate this vehicle with. "
            + "If the violator already has a vehicle, its details will be loaded automatically.");
        linkSub.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 11f));
        linkSub.setForeground(UiKit.SLATE_500);
        textCol.add(linkLabel);
        textCol.add(Box.createRigidArea(new Dimension(0, 2)));
        textCol.add(linkSub);
        left.add(linkIcon, BorderLayout.WEST);
        left.add(textCol, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(new JLabel("Violator:"));
        cmbVehicleViolator = new JComboBox<>();
        cmbVehicleViolator.setPreferredSize(new Dimension(300, 36));
        UiKit.setFieldHeight(cmbVehicleViolator);
        cmbVehicleViolator.addActionListener(e -> onVehicleViolatorSelected());
        right.add(cmbVehicleViolator);
        JLabel linkedPill = new JLabel("None Selected");
        linkedPill.setFont(UiKit.F_BADGE);
        linkedPill.setForeground(UiKit.SLATE_500);
        linkedPill.setBorder(new EmptyBorder(3, 10, 3, 10));
        right.add(linkedPill);

        card.add(left, BorderLayout.WEST);
        card.add(right, BorderLayout.EAST);
        return card;
    }

    /** Section A — Violator Information form card. */
    private JPanel buildSectionA() {
        JPanel card = sectionCard("A. Violator Information", Icons.get(Icons.Kind.ID_CARD, 16, UiKit.LTO_BLUE));

        txtViolatorId = UiKit.displayField("Auto-generated");
        txtViolatorName = new PlaceholderTextField("Enter full name");
        txtLicenseNo = new PlaceholderTextField("Enter license number");
        txtViolatorAddress = new PlaceholderTextField("House no., street, barangay, city");
        UiKit.setFieldHeight(txtViolatorName);
        UiKit.setFieldHeight(txtLicenseNo);
        UiKit.setFieldHeight(txtViolatorAddress);

        JPanel body = (JPanel) card.getComponent(1);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        body.add(fieldRow(
            UiKit.labeled("Violator ID *", txtViolatorId, true),
            UiKit.labeled("Full Name *", txtViolatorName, true),
            UiKit.labeled("Driver's License Number *", txtLicenseNo, true),
            UiKit.labeled("Complete Address *", txtViolatorAddress, true)
        ));

        JPanel btnRow = actionRow(
            UiKit.primaryButton("+ Save Violator", Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE)),
            UiKit.ghostButton("Update Violator", Icons.get(Icons.Kind.EDIT, 16, UiKit.TEXT_DARK)),
            UiKit.dangerButton("Delete Violator", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE)),
            UiKit.ghostButton("Clear Form", Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK)));
        btnViolatorAdd = (JButton) btnRow.getComponent(0);
        btnViolatorUpdate = (JButton) btnRow.getComponent(1);
        btnViolatorDelete = (JButton) btnRow.getComponent(2);
        btnViolatorClear = (JButton) btnRow.getComponent(3);
        btnViolatorUpdate.setEnabled(false);
        btnViolatorDelete.setEnabled(isAdmin);
        body.add(btnRow);

        return card;
    }

    /** Section B — Vehicle Information form card with violator linking. */
    private JPanel buildSectionB() {
        JPanel card = sectionCard("B. Vehicle Information", Icons.get(Icons.Kind.VEHICLE, 16, UiKit.LTO_BLUE));
        JPanel body = (JPanel) card.getComponent(1);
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
        cmbVehicleViolator = new JComboBox<>();
        cmbVehicleViolator.setPreferredSize(new Dimension(420, 36));
        UiKit.setFieldHeight(cmbVehicleViolator);
        cmbVehicleViolator.addActionListener(e -> onVehicleViolatorSelected());
        vRow.add(cmbVehicleViolator);
        vRow.add(Box.createHorizontalGlue());
        vWrap.add(vRow, BorderLayout.CENTER);
        body.add(vWrap);

        // ---- Selected Violator Information (read-only summary) ----
        JPanel summary = new JPanel(new GridLayout(2, 4, 10, 6));
        summary.setOpaque(false);
        summary.setBorder(new EmptyBorder(4, 0, 10, 0));
        valSelViolatorId = new JLabel("—");
        valSelViolatorName = new JLabel("—");
        valSelViolatorLicense = new JLabel("—");
        valSelViolatorAddress = new JLabel("—");
        pSelViolatorId = summaryField("Violator ID", valSelViolatorId);
        pSelViolatorName = summaryField("Full Name", valSelViolatorName);
        pSelViolatorLicense = summaryField("License Number", valSelViolatorLicense);
        pSelViolatorAddress = summaryField("Complete Address", valSelViolatorAddress);
        summary.add(pSelViolatorId);
        summary.add(pSelViolatorName);
        summary.add(pSelViolatorLicense);
        summary.add(pSelViolatorAddress);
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
        cmbVehicleVehicle = new JComboBox<>();
        cmbVehicleVehicle.setPreferredSize(new Dimension(420, 36));
        UiKit.setFieldHeight(cmbVehicleVehicle);
        cmbVehicleVehicle.addActionListener(e -> onVehicleSelected());
        veRow.add(cmbVehicleVehicle);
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
        txtVehicleBrand = new PlaceholderTextField("e.g. Honda");
        txtVehicleModel = new PlaceholderTextField("e.g. Click 125");
        txtVehicleColor = new PlaceholderTextField("Vehicle color");
        txtVehicleBodyType = new PlaceholderTextField("e.g. Motorcycle");
        txtVehicleYearModel = new PlaceholderTextField("e.g. 2024");
        txtVehicleEngineNo = new PlaceholderTextField("Engine number");
        txtVehicleChassisNo = new PlaceholderTextField("Chassis number");
        txtVehicleMvFileNo = new PlaceholderTextField("MV file number");
        cmbVehicleFuelType = new JComboBox<>(new String[]{"Select fuel", "GASOLINE", "DIESEL", "ELECTRIC", "HYBRID"});
        txtVehicleClassification = new PlaceholderTextField("Vehicle classification");
        UiKit.setFieldHeight(txtVehiclePlate);
        UiKit.setFieldHeight(cmbVehicleType);
        UiKit.setFieldHeight(txtVehicleBrand);
        UiKit.setFieldHeight(txtVehicleModel);
        UiKit.setFieldHeight(txtVehicleColor);
        UiKit.setFieldHeight(txtVehicleBodyType);
        UiKit.setFieldHeight(txtVehicleYearModel);
        UiKit.setFieldHeight(txtVehicleEngineNo);
        UiKit.setFieldHeight(txtVehicleChassisNo);
        UiKit.setFieldHeight(txtVehicleMvFileNo);
        UiKit.setFieldHeight(cmbVehicleFuelType);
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

        // ---- Vehicle action buttons ----
        JPanel btnRow = actionRow(
            btnVehicleAddNew = UiKit.ghostButton("Add New Vehicle", Icons.get(Icons.Kind.ADD, 16, UiKit.TEXT_DARK)),
            btnVehicleAdd = UiKit.primaryButton("Save Vehicle", Icons.get(Icons.Kind.SAVE, 16, UiKit.WHITE)),
            btnVehicleUpdate = UiKit.ghostButton("Update Vehicle", Icons.get(Icons.Kind.EDIT, 16, UiKit.TEXT_DARK)),
            btnVehicleDelete = UiKit.dangerButton("Delete Vehicle", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE)),
            btnVehicleClear = UiKit.ghostButton("Clear Vehicle Form", Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK)));
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
        body.add(btnRow);

        return card;
    }

    /** Section card: navy header bar with left accent, white body. Returns card; body is component index 1. */
    private JPanel sectionCard(String title, Icon icon) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(UiKit.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(0, 0, 0, 0)));
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(UiKit.SECTION_BG);
        header.setBorder(new EmptyBorder(9, 18, 9, 18));
        JPanel accent = new JPanel(new BorderLayout());
        accent.setBackground(UiKit.LTO_BLUE);
        accent.setPreferredSize(new Dimension(3, 0));
        header.add(accent, BorderLayout.WEST);
        if (icon != null) {
            JLabel ic = new JLabel(icon);
            ic.setForeground(new Color(174, 194, 216));
            header.add(ic, BorderLayout.CENTER);
        }
        JLabel t = new JLabel(title);
        t.setFont(UiKit.F_SECTION);
        t.setForeground(UiKit.WHITE);
        header.add(t, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(0, 0));
        body.setBackground(UiKit.WHITE);
        body.setBorder(new EmptyBorder(16, 22, 16, 22));
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /** Read-only summary field: label above value. Returns the wrapping panel. */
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

    /** Row of up to N equal-width labeled fields using GridLayout (no absolute positioning). */
    private JPanel fieldRow(JComponent... cells) {
        JPanel row = new JPanel(new GridLayout(1, cells.length, 12, 0));
        row.setOpaque(false);
        for (JComponent c : cells) row.add(c);
        return row;
    }

    /** Action button row — full unclipped labels, primary emphasized. */
    private JPanel actionRow(JButton... buttons) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        for (JButton b : buttons) p.add(b);
        return p;
    }

    /* ===== Sub-tab 2: Violation Records ===== */

    private JPanel buildViolationRecordsContent() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UiKit.SLATE_100);
        panel.setAlignmentX(0.0f);

        // ---- Toolbar ----
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        toolbar.setBackground(UiKit.WHITE);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(10, 20, 10, 20)));

        txtRecordSearch = new PlaceholderTextField("Search violator, license, plate, violation…");
        txtRecordSearch.setPreferredSize(new Dimension(300, 36));
        UiKit.setFieldHeight(txtRecordSearch);

        cmbStatusFilter = new JComboBox<>(new String[]{"All Status", "UNPAID", "PAID", "ARCHIVED"});
        cmbStatusFilter.setPreferredSize(new Dimension(150, 36));
        UiKit.setFieldHeight(cmbStatusFilter);

        cmbTypeFilter = new JComboBox<>(new String[]{"All Types"});
        cmbTypeFilter.setPreferredSize(new Dimension(180, 36));
        UiKit.setFieldHeight(cmbTypeFilter);
        loadViolationTypesIntoFilter();

        cmbDateFilter = new JComboBox<>(new String[]{"All", "Last 7 days", "Last 30 days", "This month"});
        cmbDateFilter.setPreferredSize(new Dimension(130, 36));
        UiKit.setFieldHeight(cmbDateFilter);

        JButton btnRefresh = UiKit.primaryButton("Refresh", Icons.get(Icons.Kind.REFRESH, 16, UiKit.WHITE));
        btnRefresh.addActionListener(e -> loadViolationRecords(
            txtRecordSearch.getText().trim(),
            String.valueOf(cmbStatusFilter.getSelectedItem()),
            String.valueOf(cmbTypeFilter.getSelectedItem()),
            String.valueOf(cmbDateFilter.getSelectedItem())));

        JButton btnNewViolation = UiKit.primaryButton("+ New Violation", Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE));
        btnNewViolation.addActionListener(e -> openNewViolationDialog());

        JButton btnArchive = UiKit.dangerButton("Archive Selected", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnArchive.setEnabled(isAdmin);
        btnArchive.addActionListener(e -> archiveSelectedViolation());

        toolbar.add(txtRecordSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(cmbTypeFilter);
        toolbar.add(cmbDateFilter);
        toolbar.add(btnRefresh);
        toolbar.add(Box.createHorizontalStrut(16));
        toolbar.add(btnNewViolation);
        toolbar.add(Box.createHorizontalGlue());
        toolbar.add(btnArchive);
        panel.add(toolbar);

        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        // ---- Records table ----
        tblViolations = new JTable();
        UiKit.styleTable(tblViolations);
        JScrollPane scroll = new JScrollPane(tblViolations);
        UiKit.styleScroll(scroll);
        panel.add(scroll);

        // ---- Empty state ----
        emptyLabel = UiKit.emptyStatePanel(Icons.get(Icons.Kind.DOCUMENT, 40, UiKit.SLATE_400),
            "No violation records found.", "Searchable apprehension log linked to registered violators and vehicles");
        emptyLabel.setVisible(false);
        panel.add(emptyLabel);

        loadViolationRecords("", "All Status", "All Types", "All");
        return panel;
    }

    private void loadViolationTypesIntoFilter() {
        try {
            List<ViolationType> types = vtypeDao.findAll();
            for (ViolationType t : types) {
                cmbTypeFilter.addItem(t.getDescription());
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    /* ===================== Event Wiring ===================== */

    private void wireEvents() {
        btnViolatorAdd.addActionListener(e -> saveViolator());
        btnViolatorUpdate.addActionListener(e -> updateViolator());
        btnViolatorDelete.addActionListener(e -> deactivateViolator());
        btnViolatorClear.addActionListener(e -> clearViolator());

        btnVehicleAddNew.addActionListener(e -> addNewVehicle());
        btnVehicleAdd.addActionListener(e -> saveVehicle());
        btnVehicleUpdate.addActionListener(e -> updateVehicle());
        btnVehicleDelete.addActionListener(e -> deactivateVehicle());
        btnVehicleClear.addActionListener(e -> clearVehicle());
    }

    /* ===================== Data Loading ===================== */

    private void loadInitialData() {
        loadViolatorsIntoCombo();
    }

    private void loadViolatorsIntoCombo() {
        cmbVehicleViolator.removeAllItems();
        cmbVehicleViolator.addItem("0 | Select a Registered Violator");
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                cmbVehicleViolator.addItem(v.getViolatorId() + " | " + v.getFullName()
                        + " (" + v.getLicenseNumber() + ")");
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        resetVehicleLinking();
    }

    private void resetVehicleLinking() {
        selectedViolatorId = -1;
        selectedVehicleId = -1;
        editingVehicleId = -1;
        valSelViolatorId.setText("—");
        valSelViolatorName.setText("—");
        valSelViolatorLicense.setText("—");
        valSelViolatorAddress.setText("—");
        cmbVehicleVehicle.removeAllItems();
        cmbVehicleVehicle.addItem("-1 | Select Registered Vehicle");
        lblNoVehicles.setVisible(false);
        clearVehicle();
        btnVehicleAdd.setEnabled(false);
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
    }

    private void onVehicleViolatorSelected() {
        Object sel = cmbVehicleViolator.getSelectedItem();
        if (sel == null || sel.toString().startsWith("0 | Select")) {
            resetVehicleLinking();
            return;
        }
        try {
            selectedViolatorId = Integer.parseInt(sel.toString().split("\\|")[0].trim());
        } catch (NumberFormatException ex) {
            resetVehicleLinking();
            return;
        }
        // Load selected violator details (read-only)
        try {
            Violator v = violDao.findById(selectedViolatorId);
            if (v != null) {
                valSelViolatorId.setText(String.valueOf(v.getViolatorId()));
                valSelViolatorName.setText(v.getFullName());
                valSelViolatorLicense.setText(v.getLicenseNumber());
                valSelViolatorAddress.setText(v.getAddress());
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        // Load vehicles associated with this violator
        loadVehiclesForViolator(selectedViolatorId);
        btnVehicleAdd.setEnabled(true);
    }

    private void loadVehiclesForViolator(int violatorId) {
        cmbVehicleVehicle.removeAllItems();
        cmbVehicleVehicle.addItem("-1 | Select Registered Vehicle");
        boolean any = false;
        try {
            List<Vehicle> list = vehDao.findByViolator(violatorId);
            for (Vehicle ve : list) {
                if (!ve.isActive()) continue;
                cmbVehicleVehicle.addItem(ve.getVehicleId() + " | " + ve.getPlateNumber()
                        + " – " + ve.getVehicleType() + " – " + ve.getBrand() + " " + ve.getModel());
                any = true;
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        lblNoVehicles.setVisible(!any);
        cmbVehicleVehicle.setEnabled(any);
        clearVehicle();
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
    }

    private void onVehicleSelected() {
        Object sel = cmbVehicleVehicle.getSelectedItem();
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
                btnVehicleDelete.setEnabled(isAdmin);
            }
        } catch (NumberFormatException ex) {
            clearVehicle();
        }
    }

    private void addNewVehicle() {
        // Clear vehicle fields only, keep the selected violator
        clearVehicle();
        editingVehicleId = -1;
        selectedVehicleId = -1;
        btnVehicleAdd.setEnabled(true);
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
        cmbVehicleVehicle.setSelectedIndex(0);
    }

    /* ===================== Tab 1 operations ===================== */

    private void saveViolator() {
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
        if (violDao.save(name, license, address, "")) {
            showMsg("Violator saved.", true);
            // Refresh violator combo and auto-select the just-saved violator
            loadViolatorsIntoCombo();
            Violator saved = violDao.findByLicense(license);
            if (saved != null) {
                editingViolatorId = saved.getViolatorId();
                txtViolatorId.setText(String.valueOf(saved.getViolatorId()));
                selectViolatorInCombo(saved.getViolatorId());
                btnViolatorAdd.setEnabled(false);
                btnViolatorUpdate.setEnabled(true);
                btnViolatorDelete.setEnabled(isAdmin);
            }
        } else {
            showMsg("Save failed.", false);
        }
    }

    private void selectViolatorInCombo(int id) {
        for (int i = 0; i < cmbVehicleViolator.getItemCount(); i++) {
            String item = cmbVehicleViolator.getItemAt(i);
            try {
                if (Integer.parseInt(item.split("\\|")[0].trim()) == id) {
                    cmbVehicleViolator.setSelectedIndex(i);
                    break;
                }
            } catch (Exception ignored) {}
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
            loadViolatorsIntoCombo();
            clearViolator();
        } else {
            showMsg("Update failed.", false);
        }
    }

    private void deactivateViolator() {
        if (editingViolatorId < 0) {
            showMsg("No violator selected to delete.", false);
            return;
        }
        if (!isAdmin) {
            showMsg("Delete is restricted to Administrator.", false);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Deactivate this violator?") == JOptionPane.YES_OPTION) {
            if (violDao.deactivate(editingViolatorId)) {
                showMsg("Violator deactivated.", true);
                loadViolatorsIntoCombo();
                clearViolator();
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
        // Clearing the violator form also drops the vehicle association (no stale data)
        resetVehicleLinking();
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
                btnVehicleDelete.setEnabled(isAdmin);
            }
        } else {
            showMsg("Save failed.", false);
        }
    }

    private void selectVehicleInCombo(int id) {
        for (int i = 0; i < cmbVehicleVehicle.getItemCount(); i++) {
            String item = cmbVehicleVehicle.getItemAt(i);
            try {
                if (Integer.parseInt(item.split("\\|")[0].trim()) == id) {
                    cmbVehicleVehicle.setSelectedIndex(i);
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
        if (!isAdmin) {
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

    /* ===================== Tab 2 operations ===================== */

    private void loadViolationRecords(String keyword, String status, String type, String dateRange) {
        String[] cols = {"Apprehension ID", "Violator ID", "Violator Name", "License Number",
                         "Vehicle ID", "Plate Number", "Vehicle Type", "Violation Type",
                         "Offense Number", "Fine Amount", "Apprehension Date", "T.O.P. Status", "Action"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        try {
            List<ViolationSummary> list = (keyword.isEmpty()
                ? vdao.findAllWithDetails()
                : vdao.searchWithDetails(keyword));
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Calendar cal = Calendar.getInstance();
            for (ViolationSummary s : list) {
                // Status filter
                String stat = s.paymentStatus != null ? s.paymentStatus : "UNPAID";
                if (!"All Status".equals(status) && !stat.equalsIgnoreCase(status)) continue;
                // Type filter
                if (!"All Types".equals(type) && !s.typeDescription.equalsIgnoreCase(type)) continue;
                // Date filter (client-side)
                if (!"All".equals(dateRange) && s.violationDate != null) {
                    cal.setTime(s.violationDate);
                    boolean keep = false;
                    switch (dateRange) {
                        case "Last 7 days":
                            cal.add(Calendar.DAY_OF_MONTH, -7);
                            keep = !s.violationDate.before(cal.getTime());
                            break;
                        case "Last 30 days":
                            cal.add(Calendar.DAY_OF_MONTH, -30);
                            keep = !s.violationDate.before(cal.getTime());
                            break;
                        case "This month":
                            cal.set(Calendar.DAY_OF_MONTH, 1);
                            keep = !s.violationDate.before(cal.getTime());
                            break;
                    }
                    if (!keep) continue;
                }
                model.addRow(new Object[]{
                    s.violationId,
                    s.violatorId,
                    s.violatorName != null ? s.violatorName : "N/A",
                    s.licenseNumber != null ? s.licenseNumber : "N/A",
                    s.vehicleId >= 0 ? s.vehicleId : "N/A",
                    s.plateNumber != null ? s.plateNumber : "N/A",
                    s.vehicleType != null ? s.vehicleType : "N/A",
                    s.typeDescription,
                    s.offenseNumber,
                    String.format("%.2f", s.fineAmount),
                    sdf.format(s.violationDate),
                    stat,
                    "View"
                });
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        tblViolations.setModel(model);
        // Renderers applied AFTER setModel so columns exist
        tblViolations.getColumnModel().getColumn(11).setCellRenderer(new StatusBadgeRenderer());
        tblViolations.getColumnModel().getColumn(9).setCellRenderer(new FineRenderer());

        if (emptyLabel != null) {
            emptyLabel.setVisible(model.getRowCount() == 0);
        }
    }

    private void openNewViolationDialog() {
        JDialog d = new JDialog();
        d.setTitle("Record New Violation");
        d.setModal(true);
        d.setSize(700, 460);
        d.setLocationRelativeTo(this);
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBackground(UiKit.SLATE_100);
        p.setBorder(new EmptyBorder(16, 16, 16, 16));

        JComboBox<String> cmbViolator = new JComboBox<>();
        cmbViolator.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(cmbViolator);
        cmbViolator.addItem("Select violator...");
        try {
            List<Violator> vs = violDao.findAll();
            for (Violator v : vs) cmbViolator.addItem(v.getViolatorId() + " | " + v.getFullName()
                    + " | " + v.getLicenseNumber());
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }

        JComboBox<String> cmbVehicle = new JComboBox<>();
        cmbVehicle.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(cmbVehicle);
        cmbVehicle.addItem("Select vehicle...");
        cmbViolator.addActionListener(e -> {
            cmbVehicle.removeAllItems();
            cmbVehicle.addItem("Select vehicle...");
            Object sel = cmbViolator.getSelectedItem();
            if (sel != null && !sel.toString().startsWith("Select")) {
                try {
                    int vid = Integer.parseInt(sel.toString().split("\\|")[0].trim());
                    List<Vehicle> vehs = vehDao.findByViolator(vid);
                    for (Vehicle ve : vehs) {
                        cmbVehicle.addItem(ve.getVehicleId() + " | " + ve.getPlateNumber()
                                + " | " + ve.getBrand() + " " + ve.getModel());
                    }
                } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
            }
        });

        JComboBox<String> cmbType = new JComboBox<>();
        cmbType.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(cmbType);
        cmbType.addItem("Select violation type...");
        Map<String, Double> typeFine = new LinkedHashMap<>();
        try {
            List<ViolationType> types = vtypeDao.findAll();
            for (ViolationType t : types) {
                typeFine.put(t.getViolationCode(), t.getFineAmount());
                cmbType.addItem(t.getViolationCode() + " - " + t.getDescription());
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }

        JTextField txtFine = new JTextField();
        txtFine.setEditable(false);
        txtFine.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(txtFine);
        cmbType.addActionListener(e -> {
            Object sel = cmbType.getSelectedItem();
            if (sel != null && !sel.toString().startsWith("Select")) {
                String code = sel.toString().split(" - ")[0].trim();
                Double f = typeFine.get(code);
                txtFine.setText(f != null ? String.format("₱ %.2f", f) : "");
            } else {
                txtFine.setText("");
            }
        });

        JSpinner spinDate = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor de = new JSpinner.DateEditor(spinDate, "yyyy-MM-dd");
        spinDate.setEditor(de);
        spinDate.setValue(new Date());
        spinDate.setPreferredSize(new Dimension(160, 36));

        JSpinner spinTime = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor te = new JSpinner.DateEditor(spinTime, "hh:mm a");
        spinTime.setEditor(te);
        spinTime.setValue(new Date());
        spinTime.setPreferredSize(new Dimension(120, 36));

        JTextField txtLocation = new PlaceholderTextField("Apprehension location");
        txtLocation.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(txtLocation);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(UiKit.WHITE);
        form.setBorder(new EmptyBorder(12, 14, 12, 14));
        form.add(labeled("Violator", cmbViolator));
        form.add(Box.createRigidArea(new Dimension(0, 8)));
        form.add(labeled("Vehicle", cmbVehicle));
        form.add(Box.createRigidArea(new Dimension(0, 8)));
        form.add(labeled("Violation Type", cmbType));
        form.add(Box.createRigidArea(new Dimension(0, 8)));
        JPanel fineRow = new JPanel(new BorderLayout(0, 0));
        fineRow.setOpaque(false);
        fineRow.add(new JLabel("Fine Amount"), BorderLayout.WEST);
        fineRow.add(txtFine, BorderLayout.EAST);
        form.add(fineRow);
        form.add(Box.createRigidArea(new Dimension(0, 8)));
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dateRow.setOpaque(false);
        dateRow.add(new JLabel("Date"));
        dateRow.add(spinDate);
        dateRow.add(new JLabel("Time"));
        dateRow.add(spinTime);
        form.add(dateRow);
        form.add(Box.createRigidArea(new Dimension(0, 8)));
        form.add(labeled("Location", txtLocation));

        JButton btnSave = UiKit.primaryButton("Record Violation");
        JButton btnCancel = UiKit.ghostButton("Cancel");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnSave);
        actions.add(btnCancel);
        form.add(actions);

        btnCancel.addActionListener(e -> d.dispose());
        btnSave.addActionListener(e -> {
            Object vs = cmbViolator.getSelectedItem();
            Object ve = cmbVehicle.getSelectedItem();
            Object vt = cmbType.getSelectedItem();
            if (vs == null || vs.toString().startsWith("Select")
                || ve == null || ve.toString().startsWith("Select")
                || vt == null || vt.toString().startsWith("Select")) {
                showMsg("Please select violator, vehicle and violation type.", false);
                return;
            }
            int violatorId = Integer.parseInt(vs.toString().split("\\|")[0].trim());
            int vehicleId = Integer.parseInt(ve.toString().split("\\|")[0].trim());
            String code = vt.toString().split(" - ")[0].trim();
            double fine = typeFine.getOrDefault(code, 0.0);
            Date date = combineDateTime((Date) spinDate.getValue(), (Date) spinTime.getValue());
            String location = txtLocation.getText().trim();
            if (location.isEmpty()) {
                showMsg("Location is required.", false);
                return;
            }
            if (vdao.save(violatorId, vehicleId, Session.getInstance().getPersonnelId(),
                    0, new Timestamp(date.getTime()), location, code, fine)) {
                showMsg("Violation recorded.", true);
                loadViolationRecords("", "All Status", "All Types", "All");
                d.dispose();
            } else {
                showMsg("Record failed.", false);
            }
        });

        p.add(form, BorderLayout.CENTER);
        d.setContentPane(p);
        d.setVisible(true);
    }

    private void archiveSelectedViolation() {
        int row = tblViolations.getSelectedRow();
        if (row < 0) {
            showMsg("Select a violation record to archive.", false);
            return;
        }
        if (!isAdmin) {
            showMsg("Archive is restricted to Administrator.", false);
            return;
        }
        int violationId = Integer.parseInt(String.valueOf(tblViolations.getValueAt(row, 0)));
        if (JOptionPane.showConfirmDialog(this, "Archive violation #" + violationId + "?") == JOptionPane.YES_OPTION) {
            if (vdao.setPaymentStatus(violationId, "ARCHIVED")) {
                showMsg("Violation archived.", true);
                loadViolationRecords(
                    txtRecordSearch.getText().trim(),
                    String.valueOf(cmbStatusFilter.getSelectedItem()),
                    String.valueOf(cmbTypeFilter.getSelectedItem()),
                    String.valueOf(cmbDateFilter.getSelectedItem()));
            } else {
                showMsg("Archive failed.", false);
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

    private JPanel labeled(String text, Component field) {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setOpaque(false);
        JLabel lab = new JLabel(text);
        lab.setFont(UiKit.F_LABEL);
        lab.setForeground(UiKit.SLATE_700);
        p.add(lab, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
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

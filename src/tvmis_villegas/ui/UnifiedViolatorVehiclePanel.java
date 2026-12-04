package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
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
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.util.ErrorReporter;

/**
 * Traffic Apprehension Management — professional LTO-inspired interface matching
 * the official HTML reference design.
 *
 * <ul>
 *   <li>Sub-tab pill navigation: "Violator &amp; Vehicle" / "Violation Records".</li>
 *   <li>Step header with numbered badge ({@code 01 VIOLATOR AND VEHICLE INFORMATION}).</li>
 *   <li>"Link Vehicle to Violator" card with selector and linked-status pill.</li>
 *   <li>Section A: Violator Information form grid with required-field markers.</li>
 *   <li>Section B: Vehicle Information form grid, AGENT-mode notice banner, and
 *       linked-vehicles quick strip.</li>
 *   <li>Violation Records table with status badge renderers, search, and + New Record.</li>
 *   <li>Role-gated UI: AGENT (Field Officer) sees read-only vehicle fields; ADMIN has full CRUD.</li>
 * </ul>
 *
 * <p>Preserves all existing functionality, database connections, and CRUD
 * operations.</p>
 */
public class UnifiedViolatorVehiclePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private final VehicleService vehDao = ServiceFactory.getVehicleService();
    private final ViolationService vdao = ServiceFactory.getViolationService();
    private final ViolationTypeService vtypeDao = ServiceFactory.getViolationTypeService();

    // ---- Violator form fields ----
    private PlaceholderTextField txtViolatorId, txtViolatorName, txtLicenseNo, txtViolatorAddress;
    private JButton btnViolatorAdd, btnViolatorUpdate, btnViolatorDelete, btnViolatorClear;
    private int editingViolatorId = -1;

    // ---- Vehicle form fields ----
    private PlaceholderTextField txtVehicleId, txtVehiclePlate, txtVehicleBrand, txtVehicleModel,
            txtVehicleColor, txtVehicleBodyType, txtVehicleYearModel, txtVehicleEngineNo,
            txtVehicleChassisNo, txtVehicleMvFileNo, txtVehicleClassification;
    private JComboBox<String> cmbVehicleType, cmbVehicleFuelType, cmbVehicleViolator;
    private JButton btnVehicleAdd, btnVehicleUpdate, btnVehicleDelete, btnVehicleClear;
    private int editingVehicleId = -1;

    // ---- Violation form fields ----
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

    // ---- Records table ----
    private JTable tblViolations;
    private JComboBox<String> cmbStatusFilter;
    private JPanel emptyLabel;

    // Sub-tab content switching
    private JPanel cardContainer;
    private JPanel cardViolatorVehicle;
    private JPanel cardViolationRecords;

    private final boolean isAdmin;
    private final boolean isAgent;

    public UnifiedViolatorVehiclePanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(16, 16));
        setBorder(new EmptyBorder(16, 16, 16, 16));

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
        titleBar.setBorder(new EmptyBorder(0, 0, 4, 0));
        JLabel title = new JLabel("Traffic Apprehension Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.SLATE_900);
        JLabel subtitle = new JLabel("Record and manage traffic violation citations");
        subtitle.setFont(UiKit.F_PAGE_SUB);
        subtitle.setForeground(UiKit.SLATE_500);
        titleBar.add(title, BorderLayout.NORTH);
        titleBar.add(subtitle, BorderLayout.SOUTH);
        add(titleBar, BorderLayout.NORTH);

        // ---- Sub-tab pill navigation ----
        JPanel navBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        navBar.setOpaque(false);
        navBar.setAlignmentX(0.0f);

        JButton tabVV = subTabButton("Violator & Vehicle", Icons.get(Icons.Kind.ID_CARD, 16, UiKit.SLATE_500), true);
        JButton tabVR = subTabButton("Violation Records", Icons.get(Icons.Kind.ARCHIVE, 16, UiKit.SLATE_500), false);

        navBar.add(tabVV);
        navBar.add(tabVR);
        add(navBar, BorderLayout.CENTER);

        // ---- Card container (swaps between sub-tab contents) ----
        cardContainer = new JPanel(new java.awt.CardLayout());
        cardContainer.setOpaque(false);
        cardContainer.setAlignmentX(0.0f);

        cardViolatorVehicle = buildViolatorVehicleContent();
        cardViolationRecords = buildViolationRecordsContent();

        cardContainer.add(cardViolatorVehicle, "vv");
        cardContainer.add(cardViolationRecords, "vr");
        add(cardContainer, java.awt.BorderLayout.SOUTH);

        // Default: show Violator & Vehicle
        tabVV.addActionListener(e -> {
            java.awt.CardLayout cl = (java.awt.CardLayout) cardContainer.getLayout();
            cl.show(cardContainer, "vv");
            setSubTabActive(tabVV, tabVR);
        });
        tabVR.addActionListener(e -> {
            java.awt.CardLayout cl = (java.awt.CardLayout) cardContainer.getLayout();
            cl.show(cardContainer, "vr");
            setSubTabActive(tabVR, tabVV);
            loadViolationRecords("", "All Status");
        });
    }

    /** Sub-tab pill button — active state: blue bold text, bottom border. */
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

        // ---- Step header: 01 VIOLATOR AND VEHICLE INFORMATION ----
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
        JPanel sectionA = sectionCardA(
            "A. Violator Information",
            Icons.get(Icons.Kind.ID_CARD, 16, UiKit.LTO_BLUE),
            new Object[][]{
                {"Violator ID", txtViolatorId = new PlaceholderTextField("Auto-generated"), true},
                {"Full Name *", txtViolatorName = new PlaceholderTextField("Enter full name"), true},
                {"Driver's License Number *", txtLicenseNo = new PlaceholderTextField("Enter license number"), true},
                {"Complete Address *", txtViolatorAddress = new PlaceholderTextField("House no., street, barangay, city"), true},
            });
        JPanel violatorBtnRow = actionRow(
            UiKit.primaryButton("+ Save Violator", Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE)),
            UiKit.ghostButton("Update Violator", Icons.get(Icons.Kind.EDIT, 16, UiKit.TEXT_DARK)),
            UiKit.dangerButton("Delete Violator", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE)),
            UiKit.ghostButton("Clear Form", Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK)));
        btnViolatorAdd = (JButton) violatorBtnRow.getComponent(0);
        btnViolatorUpdate = (JButton) violatorBtnRow.getComponent(1);
        btnViolatorDelete = (JButton) violatorBtnRow.getComponent(2);
        btnViolatorClear = (JButton) violatorBtnRow.getComponent(3);
        btnViolatorUpdate.setEnabled(false);
        btnViolatorDelete.setEnabled(isAdmin);
        sectionA.add(violatorBtnRow, BorderLayout.SOUTH);
        panel.add(sectionA);
        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        // ---- Section B: Vehicle Information ----
        JPanel sectionB = sectionCardA(
            "B. Vehicle Information",
            Icons.get(Icons.Kind.VEHICLE, 16, UiKit.LTO_BLUE),
            new Object[][]{
                {"Vehicle ID", txtVehicleId = new PlaceholderTextField("Auto-generated"), true},
                {"Plate Number *", txtVehiclePlate = new PlaceholderTextField("e.g. ABC 1234"), true},
                {"Vehicle Type *", cmbVehicleType = new JComboBox<>(new String[]{"Select vehicle type", "MOTORCYCLE", "CAR", "TRUCK", "BUS", "VAN"}), true},
                {"Make / Brand", txtVehicleBrand = new PlaceholderTextField("e.g. Honda"), false},
                {"Model / Series", txtVehicleModel = new PlaceholderTextField("e.g. Click 125"), false},
                {"Vehicle Color", txtVehicleColor = new PlaceholderTextField("Vehicle color"), false},
                {"Body Type", txtVehicleBodyType = new PlaceholderTextField("e.g. Motorcycle"), false},
                {"Year Model", txtVehicleYearModel = new PlaceholderTextField("e.g. 2024"), false},
                {"Engine Number", txtVehicleEngineNo = new PlaceholderTextField("Engine number"), false},
                {"Chassis Number", txtVehicleChassisNo = new PlaceholderTextField("Chassis number"), false},
                {"MV File Number", txtVehicleMvFileNo = new PlaceholderTextField("MV file number"), false},
                {"Fuel Type", cmbVehicleFuelType = new JComboBox<>(new String[]{"Select fuel", "GASOLINE", "DIESEL", "ELECTRIC", "HYBRID"}), true},
                {"Classification", txtVehicleClassification = new PlaceholderTextField("Vehicle classification"), false},
            });
        UiKit.setFieldHeight(cmbVehicleType);
        UiKit.setFieldHeight(cmbVehicleFuelType);

        // AGENT-mode notice banner
        JPanel agentNotice = UiKit.infoBanner(
            "AGENT — Violator Information Only: Linked vehicle details auto-load when you pick a violator above, "
            + "but adding, updating, or deleting vehicle records is restricted to Admin personnel.",
            UiKit.AMBER_100, UiKit.AMBER_800);
        agentNotice.setVisible(isAgent);
        sectionB.add(agentNotice, BorderLayout.NORTH);

        JPanel vehicleBtnRow = actionRow(
            UiKit.primaryButton("+ Add Vehicle", Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE)),
            UiKit.ghostButton("Update Vehicle", Icons.get(Icons.Kind.EDIT, 16, UiKit.TEXT_DARK)),
            UiKit.dangerButton("Delete Vehicle", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE)),
            UiKit.ghostButton("Clear", Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK)));
        btnVehicleAdd = (JButton) vehicleBtnRow.getComponent(0);
        btnVehicleUpdate = (JButton) vehicleBtnRow.getComponent(1);
        btnVehicleDelete = (JButton) vehicleBtnRow.getComponent(2);
        btnVehicleClear = (JButton) vehicleBtnRow.getComponent(3);
        btnVehicleUpdate.setEnabled(false);
        btnVehicleDelete.setEnabled(false);
        sectionB.add(vehicleBtnRow, BorderLayout.SOUTH);
        panel.add(sectionB);
        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        // ---- Section C: Violation Information ----
        JPanel sectionC = sectionCardA(
            "C. Violation Information",
            Icons.get(Icons.Kind.APPREHENSION, 16, UiKit.LTO_BLUE),
            new Object[][]{
                {"Violation ID", txtViolationId = new PlaceholderTextField("Auto-generated"), true},
                {"Violator *", cmbViolationViolator = new JComboBox<>(), true},
                {"Vehicle *", cmbViolationVehicle = new JComboBox<>(), true},
                {"Violation Type *", cmbViolationType = new JComboBox<>(), true},
                {"Fine Amount *", txtFineAmount = new PlaceholderTextField("0.00"), true},
                {"Date *", txtApprehensionDate = new JSpinner(new SpinnerDateModel()), false},
                {"Time *", txtApprehensionTime = new JSpinner(new SpinnerDateModel()), false},
                {"Location *", txtLocation = new PlaceholderTextField("Enter location"), true},
                {"Remarks", txtRemarks = new JTextArea(3, 40), false},
            });
        UiKit.setFieldHeight(cmbViolationViolator);
        UiKit.setFieldHeight(cmbViolationVehicle);
        UiKit.setFieldHeight(cmbViolationType);

        JPanel violationBtnRow = actionRow(
            UiKit.primaryButton("+ Save Violation", Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE)),
            UiKit.ghostButton("Update Violation", Icons.get(Icons.Kind.EDIT, 16, UiKit.TEXT_DARK)),
            UiKit.dangerButton("Delete Violation", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE)),
            UiKit.ghostButton("Clear Form", Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK)));
        btnViolationSave = (JButton) violationBtnRow.getComponent(0);
        btnViolationUpdate = (JButton) violationBtnRow.getComponent(1);
        btnViolationDelete = (JButton) violationBtnRow.getComponent(2);
        btnViolationClear = (JButton) violationBtnRow.getComponent(3);
        btnViolationUpdate.setEnabled(false);
        btnViolationDelete.setEnabled(false);
        sectionC.add(violationBtnRow, BorderLayout.SOUTH);
        panel.add(sectionC);
        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        // ---- Linked vehicles quick strip ----
        JPanel linkedStrip = buildLinkedVehiclesStrip();
        panel.add(linkedStrip);
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    /** "Link Vehicle to Violator" card — icon, title, subtitle, selector, linked pill. */
    private JPanel buildLinkVehicleCard() {
        JPanel card = new JPanel(new BorderLayout(16, 0));
        card.setBackground(UiKit.WHITE);
        card.setBorder(new LineBorder(UiKit.SLATE_200, 1));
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
        cmbVehicleViolator.addActionListener(e -> loadVehicleForSelectedViolator());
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

    /** Builds the linked-vehicles quick strip (pill buttons per vehicle). */
    private JPanel buildLinkedVehiclesStrip() {
        JPanel strip = new JPanel();
        strip.setLayout(new BoxLayout(strip, BoxLayout.Y_AXIS));
        strip.setBackground(UiKit.SLATE_100);
        strip.setAlignmentX(0.0f);

        JPanel headerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headerRow.setOpaque(false);
        headerRow.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel stripTitle = new JLabel("Vehicles Associated with Selected Violator");
        stripTitle.setFont(UiKit.F_LABEL);
        stripTitle.setForeground(UiKit.SLATE_700);
        JLabel stripCount = new JLabel("0 linked");
        stripCount.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 11f));
        stripCount.setForeground(UiKit.SLATE_500);
        headerRow.add(stripTitle);
        headerRow.add(Box.createHorizontalGlue());
        headerRow.add(stripCount);
        strip.add(headerRow);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 0));
        listPanel.setOpaque(false);
        listPanel.setAlignmentX(0.0f);
        JLabel empty = new JLabel("No vehicles associated with this violator.");
        empty.setFont(UiKit.F_FIELD.deriveFont(Font.PLAIN, 12f));
        empty.setForeground(UiKit.SLATE_400);
        listPanel.add(empty);
        strip.add(listPanel);

        return strip;
    }

    /** Section card: navy header bar with left accent, white body, labeled fields grid. */
    private JPanel sectionCardA(String title, Icon icon, Object[][] rows) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(UiKit.WHITE);
        card.setBorder(new LineBorder(UiKit.SLATE_200, 1));

        // Header bar with left accent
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

        // Body: labeled fields in wrapped rows (up to 4 per row)
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UiKit.WHITE);
        body.setBorder(new EmptyBorder(16, 22, 16, 22));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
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

            if (count % 4 == 0) {
                body.add(row);
                row = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
                row.setOpaque(false);
            }
        }
        if (count % 4 != 0) {
            body.add(row);
        }

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /** Action button row — full unclipped labels, primary emphasized. */
    private JPanel actionRow(JButton... buttons) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        for (JButton b : buttons) {
            p.add(b);
        }
        return p;
    }

    /* ===== Sub-tab 2: Violation Records ===== */

    private JPanel buildViolationRecordsContent() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UiKit.SLATE_100);
        panel.setAlignmentX(0.0f);

        // ---- Toolbar: search + filters + actions ----
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        toolbar.setBackground(UiKit.WHITE);
        toolbar.setBorder(new LineBorder(UiKit.SLATE_200, 1));
        toolbar.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(10, 20, 10, 20)));

        PlaceholderTextField txtSearch = new PlaceholderTextField("Search violator, license, plate, violation…");
        txtSearch.setPreferredSize(new Dimension(280, 36));
        UiKit.setFieldHeight(txtSearch);

        cmbStatusFilter = new JComboBox<>(new String[]{"All Status", "ACTIVE", "INACTIVE", "PENDING", "REJECTED"});
        cmbStatusFilter.setPreferredSize(new Dimension(150, 36));
        UiKit.setFieldHeight(cmbStatusFilter);

        JButton btnRefresh = UiKit.primaryButton("Refresh",
            Icons.get(Icons.Kind.REFRESH, 16, UiKit.WHITE));
        btnRefresh.addActionListener(e -> loadViolationRecords(txtSearch.getText().trim(),
            String.valueOf(cmbStatusFilter.getSelectedItem())));

        JButton btnNewRecord = UiKit.primaryButton("+ New Record",
            Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE));
        btnNewRecord.addActionListener(e -> openQuickRecordViolation());

        JButton btnArchive = UiKit.dangerButton("Archive Selected",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnArchive.setEnabled(isAdmin);
        btnArchive.addActionListener(e -> archiveSelectedViolation());

        toolbar.add(txtSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(btnRefresh);
        toolbar.add(Box.createHorizontalStrut(16));
        toolbar.add(btnNewRecord);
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
        emptyLabel = UiKit.emptyStatePanel(Icons.get(Icons.Kind.ARCHIVE, 40, UiKit.SLATE_400),
            "No violation records found.", "Searchable apprehension log linked to registered violators and vehicles");
        emptyLabel.setVisible(false);
        panel.add(emptyLabel);

        loadViolationRecords("", "All Status");

        return panel;
    }

    /** Status badge cell renderer. */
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
            if (selected) {
                badge.setBackground(new Color(235, 245, 255));
            }
            return badge;
        }
    }

    /** Fine amount renderer with ₱ formatting. */
    private static class FineRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            c.setForeground(UiKit.SLATE_900);
            c.setFont(UiKit.F_MONO_B);
            if (value != null) {
                c.setText("₱" + String.format("%.2f", Double.parseDouble(value.toString())));
            }
            c.setBorder(new EmptyBorder(0, 12, 0, 12));
            return c;
        }
    }

    /* ===================== Event Wiring ===================== */

    private void wireEvents() {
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
    }

    /* ===================== Data Loading ===================== */

    private void loadInitialData() {
        refreshVehicleViolatorCombo();
        if (!isAgent) {
            loadViolationCombo();
        }
    }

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
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
    }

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
                Vehicle v = vehicles.get(0);
                editingVehicleId = v.getVehicleId();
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
                showMsg("Loaded existing vehicle for this violator.", true);
            } else {
                clearVehicle();
                btnVehicleAdd.setEnabled(true);
                btnVehicleUpdate.setEnabled(false);
                btnVehicleDelete.setEnabled(false);
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
    }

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
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }

        try {
            List<tvmis_villegas.model.ViolationType> types = vtypeDao.findAll();
            for (tvmis_villegas.model.ViolationType t : types) {
                String code = t.getViolationCode();
                String desc = t.getDescription();
                double fine = t.getFineAmount();
                violationTypeMap.put(code, fine);
                cmbViolationType.addItem(code + " - " + desc);
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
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
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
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
            txtFineAmount.setText(String.format("₱ %.2f", fine));
        } else {
            txtFineAmount.setText("");
        }
    }

    private void loadViolationRecords(String keyword, String status) {
        String[] cols = {"Apprehension ID", "Violator Name", "License Number", "Plate Number",
                         "Violation", "Offense", "Fine Amount", "Apprehension Date", "T.O.P. Status", "Action"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        try {
            List<ViolationSummary> list = (keyword.isEmpty()
                ? vdao.findAllWithDetails()
                : vdao.searchWithDetails(keyword));
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            for (ViolationSummary s : list) {
                String stat = s.paymentStatus != null ? s.paymentStatus : "UNPAID";
                if (!"All Status".equals(status) && !stat.equalsIgnoreCase(status)) {
                    continue;
                }
                model.addRow(new Object[]{
                    s.violationId,
                    s.violatorName != null ? s.violatorName : "N/A",
                    s.licenseNumber != null ? s.licenseNumber : "N/A",
                    s.plateNumber != null ? s.plateNumber : "N/A",
                    s.typeDescription,
                    stat,
                    String.format("%.2f", s.fineAmount),
                    sdf.format(s.violationDate),
                    stat,
                    "View"
                });
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        tblViolations.setModel(model);
        tblViolations.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());
        tblViolations.getColumnModel().getColumn(6).setCellRenderer(new FineRenderer());

        if (emptyLabel != null) {
            emptyLabel.setVisible(model.getRowCount() == 0);
        }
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
            refreshVehicleViolatorCombo();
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
        if (!isAgent) {
            btnVehicleAdd.setEnabled(true);
            btnVehicleUpdate.setEnabled(false);
            btnVehicleDelete.setEnabled(false);
        }
    }

    /* ===================== Tab 2 operations ===================== */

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
                loadViolationRecords("", "All Status");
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

    private void openQuickRecordViolation() {
        showMsg("Use the Violation Information form to record a new apprehension.", true);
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
}

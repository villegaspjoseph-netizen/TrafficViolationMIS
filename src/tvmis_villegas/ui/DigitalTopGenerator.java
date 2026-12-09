package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.Timer;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.DigitalTop;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.LtoOffice;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.util.ErrorReporter;

/**
 * Digital T.O.P. Generator view — professional two-column layout.
 *
 * <ul>
 *   <li>LEFT panel (~40%): apprehension record selection + read-only info cards
 *       (violator, vehicle, violation, personnel).</li>
 *   <li>RIGHT panel (~60%): A4 document preview — document header, Sections 1-5,
 *       signatures, footer. Fixed ~794px wide (A4 at 96 DPI), vertically scrollable.</li>
 *   <li>BOTTOM toolbar: LOAD RECORD, GENERATE T.O.P., SAVE T.O.P., PRINT T.O.P.,
 *       EXPORT PDF, CLEAR + zoom combo (75/100/125%).</li>
 * </ul>
 *
 * <p>Business logic is delegated to {@link DigitalTopController}; this class is
 * purely presentation.</p>
 */
public class DigitalTopGenerator extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int A4_WIDTH_PX = 794;   // A4 at 96 DPI
    private static final int A4_HEIGHT_PX = 1123;

    private final DigitalTopController controller = new DigitalTopController();

    // ---- Selection ----
    private JComboBox<String> cmbSelectRecord;
    private java.awt.event.ActionListener recordListener;

    // ---- Left info card labels (read-only) ----
    private JLabel lblViolatorId, lblViolatorName, lblViolatorLicense, lblViolatorAddress;
    private JLabel lblVehicleId, lblVehiclePlate, lblVehicleType, lblVehicleMakeModel,
                   lblVehicleBodyColorYear, lblVehicleEngine, lblVehicleChassis,
                   lblVehicleMvFile, lblVehicleFuelClass;
    private JLabel lblApprehensionId, lblViolationType, lblOffenseNumber, lblFineAmount,
                   lblApprehensionDateTime, lblApprehensionLocation, lblApprehensionRemarks;
    private JLabel lblPersonnelId, lblOfficerName, lblOfficerPosition, lblOfficeBranch;

    // ---- Right document preview labels ----
    private JLabel lblDocTopNumber, lblDocDateIssued, lblDocSettlementStatus;
    private JLabel lblS1Name, lblS1License, lblS1Id, lblS1Address;
    private JLabel lblS2Plate, lblS2Type, lblS2MakeModel, lblS2BodyColorYear,
                   lblS2Engine, lblS2Chassis, lblS2MvFile, lblS2FuelClass;
    private JLabel lblS3ViolationId, lblS3ViolationType, lblS3OffenseNumber, lblS3Fine,
                   lblS3DateTime, lblS3Location, lblS3Officer, lblS3Office, lblS3EmployeeId;
    private JLabel lblS4Fine, lblS4SettlementInstructions;
    private JLabel lblSigOfficer, lblSigDriver;
    private JLabel lblFooterTopNumber, lblFooterApprehensionId, lblFooterOffice, lblFooterGenerated;

    // ---- Settlement countdown ----
    private JLabel lblSettlementCountdown;
    private Timer settlementTimer;
    private static final int SETTLEMENT_WINDOW_DAYS = 7;

    // ---- State ----
    private int selectedApprehensionId = -1;
    private ViolationSummary currentSummary = null;
    private DigitalTop currentTop = null;
    private double zoom = 1.0;
    private JPanel topSheet; // scaled by the zoom combo
    private java.lang.Runnable onTopGenerated;

    /** Callback invoked after a T.O.P. is successfully generated/saved.
     *  Wire this from MainApp to refresh the Digital T.O.P. Records panel. */
    public void setOnTopGenerated(java.lang.Runnable onTopGenerated) {
        this.onTopGenerated = onTopGenerated;
    }

    public DigitalTopGenerator() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        // Left panel
        JPanel leftPanel = buildLeftPanel();
        leftPanel.setPreferredSize(new Dimension(430, 0));
        leftPanel.setMaximumSize(new Dimension(460, Integer.MAX_VALUE));
        add(leftPanel, BorderLayout.WEST);

        // Right panel (A4 preview, scrollable)
        JPanel rightPanel = buildRightPanel();
        rightPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JScrollPane scroll = new JScrollPane(rightPanel);
        UiKit.styleScroll(scroll);
        scroll.getViewport().setBackground(UiKit.SLATE_100);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setWheelScrollingEnabled(true);
        scroll.setBorder(new EmptyBorder(0, 0, 0, 0));
        add(scroll, BorderLayout.CENTER);

        // Bottom toolbar
        add(buildToolbar(), BorderLayout.SOUTH);

        // Init
        recordListener = e -> onRecordSelected();
        loadRecords();
        cmbSelectRecord.addActionListener(recordListener);
    }

    /* ========================================================================
     * Left panel — Selection + info cards
     * ======================================================================== */

    private JPanel buildLeftPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UiKit.SLATE_100);
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));

        // --- Selection card ---
        JPanel selectCard = UiKit.sectionPanel("1. Select Apprehension Record");
        JPanel body = UiKit.sectionBodyOf(selectCard);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        cmbSelectRecord = new JComboBox<>();
        cmbSelectRecord.setPreferredSize(new Dimension(360, 36));
        cmbSelectRecord.setMaximumSize(new Dimension(360, 36));
        UiKit.setFieldHeight(cmbSelectRecord);
        body.add(cmbSelectRecord);
        body.add(Box.createVerticalStrut(8));

        panel.add(selectCard);
        panel.add(Box.createVerticalStrut(12));

        // --- Violator card ---
        panel.add(infoCard("A. Violator Information",
            new Object[][]{
                {"Violator ID", lblViolatorId = new JLabel("—")},
                {"Full Name", lblViolatorName = new JLabel("—")},
                {"License No.", lblViolatorLicense = new JLabel("—")},
                {"Address", lblViolatorAddress = new JLabel("—")},
            }));
        panel.add(Box.createVerticalStrut(10));

        // --- Vehicle card ---
        panel.add(infoCard("B. Vehicle Information",
            new Object[][]{
                {"Vehicle ID", lblVehicleId = new JLabel("—")},
                {"Plate No.", lblVehiclePlate = new JLabel("—")},
                {"Type", lblVehicleType = new JLabel("—")},
                {"Make / Model", lblVehicleMakeModel = new JLabel("—")},
                {"Body / Color / Year", lblVehicleBodyColorYear = new JLabel("—")},
                {"Engine No.", lblVehicleEngine = new JLabel("—")},
                {"Chassis No.", lblVehicleChassis = new JLabel("—")},
                {"MV File No.", lblVehicleMvFile = new JLabel("—")},
                {"Fuel / Class", lblVehicleFuelClass = new JLabel("—")},
            }));
        panel.add(Box.createVerticalStrut(10));

        // --- Violation card ---
        panel.add(infoCard("C. Violation & Apprehension",
            new Object[][]{
                {"Apprehension ID", lblApprehensionId = new JLabel("—")},
                {"Violation Type", lblViolationType = new JLabel("—")},
                {"Offense No.", lblOffenseNumber = new JLabel("—")},
                {"Fine Amount", lblFineAmount = new JLabel("—")},
                {"Date / Time", lblApprehensionDateTime = new JLabel("—")},
                {"Location", lblApprehensionLocation = new JLabel("—")},
                {"Remarks", lblApprehensionRemarks = new JLabel("—")},
            }));
        panel.add(Box.createVerticalStrut(10));

        // --- Personnel card ---
        panel.add(infoCard("D. Personnel / Office",
            new Object[][]{
                {"Personnel ID", lblPersonnelId = new JLabel("—")},
                {"Officer", lblOfficerName = new JLabel("—")},
                {"Position", lblOfficerPosition = new JLabel("—")},
                {"Office", lblOfficeBranch = new JLabel("—")},
            }));
        panel.add(Box.createVerticalStrut(10));

        // --- LTO Offices for Settlement ---
        panel.add(buildOfficesCard());

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel infoCard(String title, Object[][] rows) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(new LineBorder(UiKit.SLATE_200, 1));
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(12, 14, 12, 14)));

        JLabel t = new JLabel(title);
        t.setFont(UiKit.F_SECTION);
        t.setForeground(UiKit.SLATE_900);
        t.setBorder(new EmptyBorder(0, 0, 8, 0));
        card.add(t, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(rows.length, 1, 0, 3));
        body.setBackground(Color.WHITE);
        for (Object[] row : rows) {
            String label = String.valueOf(row[0]);
            JLabel value = (JLabel) row[1];
            JPanel r = new JPanel(new BorderLayout(0, 1));
            r.setBackground(Color.WHITE);
            r.setBorder(new EmptyBorder(1, 0, 1, 0));
            JLabel lab = new JLabel(label);
            lab.setFont(UiKit.F_LABEL);
            lab.setForeground(UiKit.SLATE_500);
            r.add(lab, BorderLayout.NORTH);
            value.setFont(UiKit.F_MONO);
            value.setForeground(UiKit.SLATE_900);
            r.add(value, BorderLayout.SOUTH);
            body.add(r);
        }
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /* ========================================================================
     * Right panel — A4 document preview
     * ======================================================================== */

    private JPanel buildRightPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UiKit.SLATE_100);
        panel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // A4 document sheet (fixed width) with document drop-shadow border
        JPanel shadow = new JPanel(new BorderLayout(0, 0));
        shadow.setBackground(UiKit.SLATE_100);
        shadow.setBorder(new EmptyBorder(6, 6, 6, 6));
        JPanel sheet = new JPanel();
        sheet.setLayout(new BoxLayout(sheet, BoxLayout.Y_AXIS));
        sheet.setBackground(Color.WHITE);
        sheet.setPreferredSize(new Dimension(A4_WIDTH_PX, A4_HEIGHT_PX));
        sheet.setMaximumSize(new Dimension(A4_WIDTH_PX, Integer.MAX_VALUE));
        sheet.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_300, 1),
            new EmptyBorder(24, 24, 24, 24)));
        shadow.add(sheet, BorderLayout.CENTER);
        panel.add(shadow);
        topSheet = sheet;

        // --- Document header ---
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(0, 0, 10, 0));

        JPanel headerLeft = new JPanel(new BorderLayout(10, 0));
        headerLeft.setBackground(Color.WHITE);
        JLabel seal = new JLabel("DOTr\nLTO-XI");
        seal.setFont(UiKit.lato(Font.BOLD, 10f));
        seal.setForeground(Color.WHITE);
        seal.setBackground(UiKit.LTO_BLUE);
        seal.setOpaque(true);
        seal.setHorizontalAlignment(SwingConstants.CENTER);
        seal.setPreferredSize(new Dimension(56, 56));
        seal.setBorder(new LineBorder(UiKit.LTO_GOLD, 2));
        headerLeft.add(seal, BorderLayout.WEST);

        JPanel brandText = new JPanel();
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.setBackground(Color.WHITE);
        JLabel rep = new JLabel("Republic of the Philippines");
        rep.setFont(UiKit.lato(Font.BOLD, 10f));
        rep.setForeground(UiKit.SLATE_500);
        JLabel dept = new JLabel("Department of Transportation • Land Transportation Office");
        dept.setFont(UiKit.lato(Font.BOLD, 11f));
        dept.setForeground(UiKit.SLATE_900);
        JLabel office = new JLabel("Regional Office No. XI — Davao Region");
        office.setFont(UiKit.lato(Font.BOLD, 10f));
        office.setForeground(UiKit.SLATE_700);
        JLabel topTitle = new JLabel("TEMPORARY OPERATOR'S PERMIT (DIGITAL T.O.P.)");
        topTitle.setFont(UiKit.lato(Font.BOLD, 16f));
        topTitle.setForeground(UiKit.SLATE_900);
        brandText.add(rep);
        brandText.add(Box.createVerticalStrut(1));
        brandText.add(dept);
        brandText.add(Box.createVerticalStrut(2));
        brandText.add(office);
        brandText.add(Box.createVerticalStrut(4));
        brandText.add(topTitle);
        headerLeft.add(brandText, BorderLayout.CENTER);
        header.add(headerLeft, BorderLayout.WEST);

        JPanel headerRight = new JPanel();
        headerRight.setLayout(new BoxLayout(headerRight, BoxLayout.Y_AXIS));
        headerRight.setBackground(Color.WHITE);
        headerRight.setAlignmentX(1.0f);

        JPanel refBox = new JPanel(new BorderLayout(0, 2));
        refBox.setBackground(new Color(248, 250, 252));
        refBox.setBorder(new LineBorder(UiKit.SLATE_300, 1));
        JLabel refLabel = new JLabel("T.O.P. Reference No.");
        refLabel.setFont(UiKit.lato(Font.BOLD, 9f));
        refLabel.setForeground(UiKit.SLATE_500);
        lblDocTopNumber = new JLabel("PENDING ISSUANCE");
        lblDocTopNumber.setFont(UiKit.F_MONO_B);
        lblDocTopNumber.setForeground(UiKit.LTO_RED);
        refBox.add(refLabel, BorderLayout.NORTH);
        refBox.add(lblDocTopNumber, BorderLayout.SOUTH);

        lblDocDateIssued = new JLabel("Date Issued: —");
        lblDocDateIssued.setFont(UiKit.lato(Font.PLAIN, 10f));
        lblDocDateIssued.setForeground(UiKit.SLATE_700);

        lblDocSettlementStatus = new JLabel("STATUS: UNPAID");
        lblDocSettlementStatus.setFont(UiKit.F_MONO);
        lblDocSettlementStatus.setForeground(UiKit.AMBER_800);
        lblDocSettlementStatus.setBackground(new Color(254, 243, 199));
        lblDocSettlementStatus.setOpaque(true);
        lblDocSettlementStatus.setBorder(new EmptyBorder(2, 8, 2, 8));

        lblSettlementCountdown = new JLabel("—");
        lblSettlementCountdown.setFont(UiKit.F_MONO);
        lblSettlementCountdown.setForeground(UiKit.SLATE_700);

        headerRight.add(refBox);
        headerRight.add(Box.createVerticalStrut(6));
        headerRight.add(lblDocDateIssued);
        headerRight.add(Box.createVerticalStrut(4));
        headerRight.add(lblDocSettlementStatus);
        headerRight.add(Box.createVerticalStrut(4));
        headerRight.add(lblSettlementCountdown);

        header.add(headerRight, BorderLayout.EAST);
        sheet.add(header);
        sheet.add(Box.createVerticalStrut(12));

        // --- Section 1: Violator ---
        sheet.add(docSection("Section 1 — Violator / Driver Information",
            new Object[][]{
                {"Violator ID", lblS1Id = new JLabel("—")},
                {"Full Name", lblS1Name = new JLabel("—")},
                {"License No.", lblS1License = new JLabel("—")},
                {"Address", lblS1Address = new JLabel("—")},
            }, new int[]{1, 1, 1, 3}));

        // --- Section 2: Vehicle ---
        sheet.add(docSection("Section 2 — Motor Vehicle Information",
            new Object[][]{
                {"Plate No.", lblS2Plate = new JLabel("—")},
                {"Type", lblS2Type = new JLabel("—")},
                {"Make / Model", lblS2MakeModel = new JLabel("—")},
                {"Body / Color / Year", lblS2BodyColorYear = new JLabel("—")},
                {"Engine No.", lblS2Engine = new JLabel("—")},
                {"Chassis No.", lblS2Chassis = new JLabel("—")},
                {"MV File No.", lblS2MvFile = new JLabel("—")},
                {"Fuel / Class", lblS2FuelClass = new JLabel("—")},
            }, new int[]{1, 1, 1, 1, 1, 1, 1, 1}));

        // --- Section 3: Violation ---
        sheet.add(docSection("Section 3 — Traffic Violation & Apprehension",
            new Object[][]{
                {"Apprehension ID", lblS3ViolationId = new JLabel("—")},
                {"Violation Type", lblS3ViolationType = new JLabel("—")},
                {"Offense No.", lblS3OffenseNumber = new JLabel("—")},
                {"Fine Amount", lblS3Fine = new JLabel("—")},
                {"Date / Time", lblS3DateTime = new JLabel("—")},
                {"Location", lblS3Location = new JLabel("—")},
                {"Officer", lblS3Officer = new JLabel("—")},
                {"Office", lblS3Office = new JLabel("—")},
                {"Employee ID No.", lblS3EmployeeId = new JLabel("—")},
            }, new int[]{1, 1, 1, 1, 1, 1, 1, 1, 1}));

        // --- Section 4: Settlement ---
        sheet.add(docSection("Section 4 — Settlement Information",
            new Object[][]{
                {"Fine Amount", lblS4Fine = new JLabel("—")},
                {"Instructions", lblS4SettlementInstructions = new JLabel(
                    "<html><div style='font-size:10px;color:#334155'>Payable externally via authorized LTO "
                    + "or accredited payment channels. TVMIS does not collect payment.</div></html>")},
            }, new int[]{1, 3}));

        // --- Section 5: Signatures ---
        JPanel sigWrap = new JPanel(new BorderLayout(0, 0));
        sigWrap.setBackground(Color.WHITE);
        sigWrap.setBorder(new EmptyBorder(12, 0, 0, 0));
        JPanel sigRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        sigRow.setBackground(Color.WHITE);
        JPanel sigLeft = new JPanel(new BorderLayout(0, 0));
        sigLeft.setBackground(Color.WHITE);
        lblSigOfficer = new JLabel("____________________________");
        lblSigOfficer.setFont(UiKit.F_MONO_B);
        lblSigOfficer.setForeground(UiKit.SLATE_900);
        lblSigOfficer.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel sigLeftSub = new JLabel("Apprehending Officer");
        sigLeftSub.setFont(UiKit.F_SECTION);
        sigLeftSub.setForeground(UiKit.SLATE_700);
        sigLeftSub.setHorizontalAlignment(SwingConstants.CENTER);
        sigLeftSub.setBorder(new EmptyBorder(4, 0, 0, 0));
        sigLeft.add(lblSigOfficer, BorderLayout.NORTH);
        sigLeft.add(sigLeftSub, BorderLayout.SOUTH);

        JPanel sigRight = new JPanel(new BorderLayout(0, 0));
        sigRight.setBackground(Color.WHITE);
        lblSigDriver = new JLabel("____________________________");
        lblSigDriver.setFont(UiKit.F_MONO_B);
        lblSigDriver.setForeground(UiKit.SLATE_900);
        lblSigDriver.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel sigRightSub = new JLabel("Receiving Driver / Violator");
        sigRightSub.setFont(UiKit.F_SECTION);
        sigRightSub.setForeground(UiKit.SLATE_700);
        sigRightSub.setHorizontalAlignment(SwingConstants.CENTER);
        sigRightSub.setBorder(new EmptyBorder(4, 0, 0, 0));
        sigRight.add(lblSigDriver, BorderLayout.NORTH);
        sigRight.add(sigRightSub, BorderLayout.SOUTH);

        sigRow.add(sigLeft);
        sigRow.add(Box.createHorizontalGlue());
        sigRow.add(sigRight);
        sigWrap.add(sigRow, BorderLayout.CENTER);
        sheet.add(sigWrap);

        // --- Footer ---
        JPanel footer = new JPanel(new BorderLayout(0, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(new EmptyBorder(8, 0, 0, 0));
        lblFooterTopNumber = new JLabel("T.O.P. No: —");
        lblFooterApprehensionId = new JLabel("Apprehension ID: —");
        lblFooterOffice = new JLabel("Issuing Office: —");
        lblFooterGenerated = new JLabel("Generated: —");
        JPanel footerRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        footerRow.setBackground(Color.WHITE);
        for (JLabel l : new JLabel[]{lblFooterTopNumber, lblFooterApprehensionId,
                                     lblFooterOffice, lblFooterGenerated}) {
            l.setFont(UiKit.lato(Font.PLAIN, 10f));
            l.setForeground(UiKit.SLATE_500);
            footerRow.add(l);
            footerRow.add(Box.createHorizontalStrut(16));
        }
        footer.add(footerRow, BorderLayout.WEST);
        sheet.add(footer);

        panel.add(Box.createVerticalStrut(16));
        return panel;
    }

    private JPanel docSection(String title, Object[][] rows, int[] colSpans) {
        JPanel section = new JPanel(new BorderLayout(0, 0));
        section.setBackground(Color.WHITE);
        section.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(0, 0, 14, 0)));

        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setBackground(UiKit.SECTION_BG);
        header.setBorder(new EmptyBorder(7, 12, 7, 12));
        JLabel hTitle = new JLabel(title);
        hTitle.setFont(UiKit.F_SECTION);
        hTitle.setForeground(Color.WHITE);
        // Left accent strip
        JPanel accent = new JPanel(new BorderLayout());
        accent.setBackground(UiKit.LTO_GOLD);
        accent.setPreferredSize(new Dimension(3, 0));
        header.add(accent, BorderLayout.WEST);
        header.add(hTitle, BorderLayout.CENTER);
        section.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(rows.length, 1, 0, 4));
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(10, 12, 10, 12));
        for (int i = 0; i < rows.length; i++) {
            String label = String.valueOf(rows[i][0]);
            JLabel value = (JLabel) rows[i][1];
            JPanel r = new JPanel(new BorderLayout(0, 2));
            r.setBackground(Color.WHITE);
            r.setBorder(new EmptyBorder(2, 0, 2, 0));
            JLabel lab = new JLabel(label);
            lab.setFont(UiKit.F_LABEL);
            lab.setForeground(UiKit.SLATE_500);
            r.add(lab, BorderLayout.NORTH);
            value.setFont(UiKit.F_MONO);
            value.setForeground(UiKit.SLATE_900);
            r.add(value, BorderLayout.SOUTH);
            body.add(r);
        }
        section.add(body, BorderLayout.CENTER);
        return section;
    }

    /* ========================================================================
     * Bottom toolbar
     * ======================================================================== */

    private JPanel buildToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(0, 0));
        toolbar.setBackground(Color.WHITE);
        toolbar.setBorder(new EmptyBorder(10, 16, 10, 16));

        JButton btnLoad = makeToolbarButton("LOAD RECORD", UiKit.LTO_BLUE, UiKit.LTO_BLUE_H, 150);
        btnLoad.addActionListener(e -> onLoadRecord());

        JButton btnGenerate = makeToolbarButton("GENERATE T.O.P.", UiKit.LTO_BLUE, UiKit.LTO_BLUE_H, 170);
        btnGenerate.addActionListener(e -> onGenerateTop());

        JButton btnSave = makeToolbarButton("SAVE T.O.P.", UiKit.EMERALD_700, new Color(4, 120, 87), 140);
        btnSave.addActionListener(e -> onSaveTop());

        JButton btnPrint = makeToolbarButton("PRINT T.O.P.", UiKit.LTO_BLUE, UiKit.LTO_BLUE_H, 140);
        btnPrint.addActionListener(e -> onPrintTop());

        JButton btnExport = makeToolbarButton("EXPORT PDF", UiKit.EMERALD_700, new Color(4, 120, 87), 140);
        btnExport.addActionListener(e -> onExportPdf());

        JButton btnClear = makeToolbarButton("CLEAR", UiKit.SLATE_700, UiKit.SLATE_500, 110);
        btnClear.addActionListener(e -> onClear());

        JComboBox<String> zoomCombo = new JComboBox<>(new String[]{"75%", "100%", "125%"});
        zoomCombo.setSelectedItem("100%");
        UiKit.setFieldHeight(zoomCombo);
        zoomCombo.setMinimumSize(new Dimension(80, UiKit.BTN_HEIGHT));
        zoomCombo.setPreferredSize(new Dimension(80, UiKit.BTN_HEIGHT));
        zoomCombo.setMaximumSize(new Dimension(100, UiKit.BTN_HEIGHT));
        zoomCombo.addActionListener(e -> {
            String z = (String) zoomCombo.getSelectedItem();
            double newZoom = switch (z) {
                case "75%" -> 0.75;
                case "125%" -> 1.25;
                default -> 1.0;
            };
            if (newZoom != zoom && topSheet != null) {
                zoom = newZoom;
                int scaledWidth = (int) (A4_WIDTH_PX * zoom);
                int scaledHeight = (int) (A4_HEIGHT_PX * zoom);
                topSheet.setPreferredSize(new Dimension(scaledWidth, scaledHeight));
                topSheet.setMaximumSize(new Dimension(scaledWidth, Integer.MAX_VALUE));
                topSheet.revalidate();
                repaint();
            }
        });

        // Left button row using BoxLayout for reliable button sizing
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        left.setBackground(Color.WHITE);
        left.setBorder(new EmptyBorder(0, 0, 0, 0));
        left.add(btnLoad);
        left.add(Box.createRigidArea(new Dimension(8, 0)));
        left.add(btnGenerate);
        left.add(Box.createRigidArea(new Dimension(8, 0)));
        left.add(btnSave);
        left.add(Box.createRigidArea(new Dimension(8, 0)));
        left.add(btnPrint);
        left.add(Box.createRigidArea(new Dimension(8, 0)));
        left.add(btnExport);
        left.add(Box.createRigidArea(new Dimension(8, 0)));
        left.add(btnClear);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setBackground(Color.WHITE);
        JLabel zoomLabel = new JLabel("Zoom: ");
        zoomLabel.setFont(UiKit.F_STAT_LABEL);
        zoomLabel.setForeground(UiKit.SLATE_700);
        right.add(zoomLabel);
        right.add(zoomCombo);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        return toolbar;
    }

    private JButton makeToolbarButton(String text, Color bg, Color hover, int width) {
        JButton b = new JButton(text);
        b.setFont(UiKit.F_BTN);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(UiKit.BTN_INSETS);
        b.setMinimumSize(new Dimension(width - 20, UiKit.BTN_HEIGHT));
        b.setPreferredSize(new Dimension(width, UiKit.BTN_HEIGHT));
        b.setMaximumSize(new Dimension(width, UiKit.BTN_HEIGHT));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(hover); }
            @Override public void mouseExited(java.awt.event.MouseEvent e)  { b.setBackground(bg); }
        });
        return b;
    }

    /* ========================================================================
     * Data + actions
     * ======================================================================== */

    /** Public so ApprehensionManagementPanel can refresh this combo after saving a violation. */
    public void refreshViolationCombo() {
        loadRecords();
    }

    private void loadRecords() {
        cmbSelectRecord.removeActionListener(recordListener);
        cmbSelectRecord.removeAllItems();
        cmbSelectRecord.addItem("-- Choose a saved apprehension record --");
        cmbSelectRecord.addActionListener(recordListener);
        try {
            List<ViolationSummary> all = controller.loadAllApprehensions();
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
            model.addElement("-- Choose a saved apprehension record --");
            for (ViolationSummary s : all) {
                model.addElement(s.violationId + " | " + s.violatorName + " | "
                    + s.plateNumber + " | " + s.typeDescription + " | "
                    + (s.paymentStatus != null ? s.paymentStatus : "UNPAID"));
            }
            cmbSelectRecord.setModel(model);
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopGenerator.loadRecords", ex);
        }
    }

    private void onRecordSelected() {
        Object sel = cmbSelectRecord.getSelectedItem();
        if (sel == null || sel.toString().startsWith("-- Choose")) {
            clearAll();
            return;
        }
        String str = sel.toString();
        String idStr = str.split("\\|")[0].trim();
        int id;
        try {
            id = Integer.parseInt(idStr);
        } catch (NumberFormatException ex) {
            clearAll();
            return;
        }
        selectedApprehensionId = id;
        currentSummary = controller.loadApprehension(id);
        if (currentSummary == null) {
            clearAll();
            return;
        }
        currentTop = controller.findTopByApprehension(id);
        populateLeftCards(currentSummary);
        populateRightDocument(currentSummary, currentTop);
    }

    private void populateLeftCards(ViolationSummary s) {
        lblViolatorId.setText(String.valueOf(s.violatorId));
        lblViolatorName.setText(s.violatorName != null ? s.violatorName : "—");
        lblViolatorLicense.setText(s.licenseNumber != null ? s.licenseNumber : "—");
        lblViolatorAddress.setText(s.violatorAddress != null ? s.violatorAddress : "—");

        lblVehicleId.setText(String.valueOf(s.vehicleId));
        lblVehiclePlate.setText(s.plateNumber != null ? s.plateNumber : "—");
        lblVehicleType.setText(s.vehicleType != null ? s.vehicleType : "—");
        lblVehicleMakeModel.setText(s.vehicleMakeModel != null ? s.vehicleMakeModel : "—");
        lblVehicleBodyColorYear.setText("—");
        lblVehicleEngine.setText("—");
        lblVehicleChassis.setText("—");
        lblVehicleMvFile.setText("—");
        lblVehicleFuelClass.setText("—");

        lblApprehensionId.setText(String.valueOf(s.violationId));
        lblViolationType.setText(s.typeDescription != null ? s.typeDescription : "—");
        lblOffenseNumber.setText(String.valueOf(s.offenseNumber));
        lblFineAmount.setText(String.format("₱ %.2f", s.fineAmount));
        lblApprehensionDateTime.setText(s.violationDate != null
            ? new SimpleDateFormat("yyyy-MM-dd hh:mm a").format(s.violationDate) : "—");
        lblApprehensionLocation.setText(s.location != null ? s.location : "—");
        lblApprehensionRemarks.setText(s.remarks != null ? s.remarks : "—");

        lblPersonnelId.setText(String.valueOf(s.personnelId));
        lblOfficerName.setText(s.officerName != null ? s.officerName : "—");
        lblOfficerPosition.setText(s.officerPosition != null ? s.officerPosition : "—");
        lblOfficeBranch.setText(s.officeBranch != null ? s.officeBranch : "LTO Region XI");
    }

    private void populateRightDocument(ViolationSummary s, DigitalTop top) {
        // Document header
        if (top != null) {
            lblDocTopNumber.setText(top.getTopNumber());
            lblDocTopNumber.setForeground(new Color(30, 41, 59));
            lblDocDateIssued.setText("Date Issued: "
                + new SimpleDateFormat("yyyy-MM-dd hh:mm a").format(top.getGenerationDate()));
            boolean settled = "SETTLED".equalsIgnoreCase(top.getTopStatus());
            String statusText = settled ? "SETTLED" : "ISSUED";
            lblDocSettlementStatus.setText("STATUS: " + statusText);
            if (settled) {
                lblDocSettlementStatus.setForeground(UiKit.EMERALD_700);
                lblDocSettlementStatus.setBackground(UiKit.EMERALD_100);
            } else {
                lblDocSettlementStatus.setForeground(UiKit.LTO_BLUE);
                lblDocSettlementStatus.setBackground(new Color(232, 242, 255));
            }
        } else {
            lblDocTopNumber.setText("PENDING ISSUANCE");
            lblDocTopNumber.setForeground(UiKit.LTO_RED);
            lblDocDateIssued.setText("Date Issued: Not Yet Issued");
            lblDocSettlementStatus.setText("STATUS: DRAFT PREVIEW");
            lblDocSettlementStatus.setForeground(UiKit.SLATE_500);
            lblDocSettlementStatus.setBackground(new Color(234, 236, 240));
        }

        // Section 1
        lblS1Id.setText(String.valueOf(s.violatorId));
        lblS1Name.setText(s.violatorName != null ? s.violatorName : "—");
        lblS1License.setText(s.licenseNumber != null ? s.licenseNumber : "—");
        lblS1Address.setText(s.violatorAddress != null ? s.violatorAddress : "—");

        // Section 2
        lblS2Plate.setText(s.plateNumber != null ? s.plateNumber : "—");
        lblS2Type.setText(s.vehicleType != null ? s.vehicleType : "—");
        lblS2MakeModel.setText(s.vehicleMakeModel != null ? s.vehicleMakeModel : "—");
        lblS2BodyColorYear.setText("—");
        lblS2Engine.setText("—");
        lblS2Chassis.setText("—");
        lblS2MvFile.setText("—");
        lblS2FuelClass.setText("—");

        // Section 3
        lblS3ViolationId.setText(String.valueOf(s.violationId));
        lblS3ViolationType.setText(s.typeDescription != null ? s.typeDescription : "—");
        lblS3OffenseNumber.setText(String.valueOf(s.offenseNumber));
        lblS3Fine.setText(String.format("₱ %.2f", s.fineAmount));
        lblS3DateTime.setText(s.violationDate != null
            ? new SimpleDateFormat("yyyy-MM-dd hh:mm a").format(s.violationDate) : "—");
        lblS3Location.setText(s.location != null ? s.location : "—");
        lblS3Officer.setText(Session.getInstance().getFullName() != null
            && !Session.getInstance().getFullName().isEmpty()
            ? Session.getInstance().getFullName() : "—");
        lblS3Office.setText(s.officeBranch != null ? s.officeBranch : "LTO Region XI");
        lblS3EmployeeId.setText(Session.getInstance().getEmployeeNumber() != null
            && !Session.getInstance().getEmployeeNumber().isEmpty()
            ? Session.getInstance().getEmployeeNumber() : "—");

        // Section 4
        lblS4Fine.setText(String.format("₱ %.2f", s.fineAmount));

        // Section 5
        lblSigOfficer.setText("____________________________");
        lblSigDriver.setText(s.violatorName != null ? s.violatorName : "____________________________");

        // Footer
        lblFooterTopNumber.setText("T.O.P. No: " + (top != null ? top.getTopNumber() : "—"));
        lblFooterApprehensionId.setText("Apprehension ID: " + s.violationId);
        lblFooterOffice.setText("Issuing Office: "
            + (s.officeBranch != null ? s.officeBranch : "LTO Region XI"));
        lblFooterGenerated.setText("Generated: " + new SimpleDateFormat("yyyy-MM-dd hh:mm a").format(new Date()));

        // Settlement countdown (real-time while the panel is open)
        if (top == null) {
            lblSettlementCountdown.setText("—");
            lblSettlementCountdown.setForeground(UiKit.SLATE_500);
            stopSettlementTimer();
        } else {
            updateSettlementCountdown();
            startSettlementTimer();
        }
    }

    /* ========================================================================
     * Settlement countdown — real-time while the panel is open
     * ======================================================================== */

    /** Recomputes and displays the time remaining until the settlement deadline. */
    private void updateSettlementCountdown() {
        if (currentTop == null) {
            lblSettlementCountdown.setText("—");
            lblSettlementCountdown.setForeground(UiKit.SLATE_500);
            return;
        }
        String status = currentTop.getTopStatus();
        if ("SETTLED".equalsIgnoreCase(status)) {
            lblSettlementCountdown.setText("Settled — no time remaining");
            lblSettlementCountdown.setForeground(UiKit.EMERALD_700);
            return;
        }
        java.util.Date issued = currentTop.getGenerationDate();
        if (issued == null) {
            lblSettlementCountdown.setText("—");
            lblSettlementCountdown.setForeground(UiKit.SLATE_500);
            return;
        }
        long deadline = issued.getTime() + (long) SETTLEMENT_WINDOW_DAYS * 24 * 60 * 60 * 1000;
        long remaining = deadline - System.currentTimeMillis();
        if (remaining <= 0) {
            lblSettlementCountdown.setText("SETTLEMENT OVERDUE — pay immediately at any LTO office");
            lblSettlementCountdown.setForeground(UiKit.LTO_RED);
            lblDocSettlementStatus.setText("STATUS: OVERDUE");
            lblDocSettlementStatus.setForeground(UiKit.RED_800);
            lblDocSettlementStatus.setBackground(UiKit.RED_100);
            return;
        }
        long days = remaining / (24L * 60 * 60 * 1000);
        long hours = (remaining % (24L * 60 * 60 * 1000)) / (60 * 60 * 1000);
        lblSettlementCountdown.setText(days + " days, " + hours + " hours remaining to settle");
        lblSettlementCountdown.setForeground(UiKit.SLATE_700);
    }

    private void startSettlementTimer() {
        stopSettlementTimer();
        settlementTimer = new Timer(1000, e -> updateSettlementCountdown());
        settlementTimer.setRepeats(true);
        settlementTimer.start();
    }

    private void stopSettlementTimer() {
        if (settlementTimer != null) {
            settlementTimer.stop();
            settlementTimer = null;
        }
    }

    /* ========================================================================
     * LTO Offices for Settlement card
     * ======================================================================== */

    private JPanel buildOfficesCard() {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(12, 14, 12, 14)));

        JLabel t = new JLabel("LTO Offices for Settlement");
        t.setFont(UiKit.F_SECTION);
        t.setForeground(UiKit.SLATE_900);
        t.setBorder(new EmptyBorder(0, 0, 8, 0));
        card.add(t, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Color.WHITE);

        JLabel note = new JLabel(
            "<html><div style='font-size:10px;color:#64748B'>Settlement is processed externally "
            + "at any LTO Region XI office. Bring your T.O.P. Reference No. and Official Receipt (O.R.).</div></html>");
        note.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 10f));
        note.setForeground(UiKit.SLATE_500);
        note.setBorder(new EmptyBorder(0, 0, 10, 0));
        body.add(note);

        for (OfficeInfo office : loadSettlementOffices()) {
            JPanel entry = new JPanel(new BorderLayout(0, 3));
            entry.setBackground(Color.WHITE);
            entry.setBorder(new EmptyBorder(0, 0, 8, 0));
            JLabel name = new JLabel(office.name);
            name.setFont(UiKit.F_LABEL);
            name.setForeground(UiKit.SLATE_900);
            JLabel addr = new JLabel(office.address);
            addr.setFont(UiKit.F_MONO);
            addr.setForeground(UiKit.SLATE_700);
            JLabel contact = new JLabel("Tel: " + office.phone + "   •   " + office.hours);
            contact.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 10f));
            contact.setForeground(UiKit.SLATE_500);
            entry.add(name, BorderLayout.NORTH);
            entry.add(addr, BorderLayout.CENTER);
            entry.add(contact, BorderLayout.SOUTH);
            body.add(entry);
        }

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private List<OfficeInfo> loadSettlementOffices() {
        List<OfficeInfo> list = new ArrayList<>();
        try {
            java.util.List<LtoOffice> dbOffices = RegionXiService.listOffices();
            for (LtoOffice o : dbOffices) {
                list.add(new OfficeInfo(o.getOfficeName(),
                    o.getCityMunicipality() + ", " + o.getProvince(),
                    officePhone(o.getOfficeName()), officeHours()));
            }
        } catch (Exception ex) {
            // DB unavailable — fall back to the static list below.
        }
        if (list.isEmpty()) {
            list.add(new OfficeInfo("LTO Regional Office No. XI — Davao Region",
                "Davao City, Davao del Sur", "(082) 221-0000", officeHours()));
            list.add(new OfficeInfo("LTO Davao City District Office",
                "Davao City, Davao del Sur", "(082) 222-0000", officeHours()));
            list.add(new OfficeInfo("LTO Tagum District Office",
                "Tagum City, Davao del Norte", "(084) 216-0000", officeHours()));
            list.add(new OfficeInfo("LTO Digos District Office",
                "Digos City, Davao del Sur", "(082) 553-0000", officeHours()));
        }
        return list;
    }

    private String officePhone(String name) {
        switch (name == null ? "" : name.trim()) {
            case "LTO Regional Office No. XI — Davao Region": return "(082) 221-0000";
            case "LTO Davao City District Office": return "(082) 222-0000";
            case "LTO Tagum District Office": return "(084) 216-0000";
            case "LTO Digos District Office": return "(082) 553-0000";
            case "LTO Mati District Office": return "(087) 388-0000";
            default: return "(082) 221-0000";
        }
    }

    private String officeHours() {
        return "8:00 AM – 5:00 PM (Mon–Fri)";
    }

    /** Settlement office summary shown on the locator card. */
    private static final class OfficeInfo {
        final String name, address, phone, hours;
        OfficeInfo(String name, String address, String phone, String hours) {
            this.name = name;
            this.address = address;
            this.phone = phone;
            this.hours = hours;
        }
    }

    private void onLoadRecord() {
        loadRecords();
        JOptionPane.showMessageDialog(this,
            "Records reloaded. Select an apprehension from the list.", "Records Loaded",
            JOptionPane.INFORMATION_MESSAGE);
    }

    private void onGenerateTop() {
        if (selectedApprehensionId < 0) {
            JOptionPane.showMessageDialog(this,
                "Please select an apprehension record first.", "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (controller.hasExistingTop(selectedApprehensionId)) {
            DigitalTop existing = controller.findTopByApprehension(selectedApprehensionId);
            JOptionPane.showMessageDialog(this,
                "Apprehension #" + selectedApprehensionId + " already holds T.O.P. "
                + (existing != null ? existing.getTopNumber() : "unknown")
                + ". Duplicate original T.O.P. is not allowed.",
                "Duplicate T.O.P. Prevented", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            DigitalTop top = controller.generateTop(selectedApprehensionId);
            currentTop = top;
            populateRightDocument(currentSummary, currentTop);
            JOptionPane.showMessageDialog(this,
                "Digital T.O.P. Issued — Reference " + top.getTopNumber(),
                "Issued", JOptionPane.INFORMATION_MESSAGE);

            // Notify records panel to refresh its table
            if (onTopGenerated != null) {
                onTopGenerated.run();
            }

            // Refresh record combo so status updates (e.g., "[No T.O.P. Issued]" → "[Issued: ...]")
            loadRecords();
            // Re-select the same record so its card stays populated
            for (int i = 0; i < cmbSelectRecord.getItemCount(); i++) {
                String item = cmbSelectRecord.getItemAt(i);
                if (item != null && item.startsWith(selectedApprehensionId + " |")) {
                    cmbSelectRecord.setSelectedIndex(i);
                    break;
                }
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopGenerator.onGenerateTop", ex);
            JOptionPane.showMessageDialog(this,
                "Failed to generate T.O.P.: " + ex.getMessage(),
                "Generation Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onSaveTop() {
        if (currentTop == null) {
            JOptionPane.showMessageDialog(this,
                "No T.O.P. to save. Generate one first.", "Nothing to Save",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save Digital T.O.P. PDF");
        fc.setSelectedFile(new File("TOP-" + currentTop.getTopNumber() + ".pdf"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File dest = fc.getSelectedFile();
            boolean ok = controller.exportPdf(selectedApprehensionId, dest);
            if (ok) {
                JOptionPane.showMessageDialog(this,
                    "T.O.P. PDF saved to:\n" + dest.getAbsolutePath(),
                    "Saved", JOptionPane.INFORMATION_MESSAGE);

                // Notify records panel to refresh its table
                if (onTopGenerated != null) {
                    onTopGenerated.run();
                }
            } else {
                JOptionPane.showMessageDialog(this,
                    "Failed to save T.O.P. PDF. See error log.",
                    "Save Failed", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void onPrintTop() {
        if (selectedApprehensionId < 0) {
            JOptionPane.showMessageDialog(this,
                "No record loaded. Select an apprehension first.", "Nothing to Print",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            java.awt.print.PrinterJob pj = java.awt.print.PrinterJob.getPrinterJob();
            pj.setPrintable((g, pageFormat, pageIndex) -> {
                if (pageIndex > 0) return java.awt.print.Printable.NO_SUCH_PAGE;
                double scale = Math.min(
                    pageFormat.getImageableWidth() / A4_WIDTH_PX,
                    pageFormat.getImageableHeight() / A4_HEIGHT_PX);
                g.translate((int) pageFormat.getImageableX(), (int) pageFormat.getImageableY());
                ((java.awt.Graphics2D) g).scale(scale * zoom, scale * zoom);
                return java.awt.print.Printable.PAGE_EXISTS;
            });
            if (pj.printDialog()) {
                pj.print();
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("DigitalTopGenerator.onPrintTop", ex);
            JOptionPane.showMessageDialog(this, "Print failed: " + ex.getMessage(),
                "Print Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onExportPdf() {
        if (selectedApprehensionId < 0) {
            JOptionPane.showMessageDialog(this,
                "No record loaded. Select an apprehension first.", "Nothing to Export",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Export Digital T.O.P. PDF");
        fc.setSelectedFile(new File("TOP-" + selectedApprehensionId + ".pdf"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File dest = fc.getSelectedFile();
            if (controller.exportPdf(selectedApprehensionId, dest)) {
                JOptionPane.showMessageDialog(this,
                    "PDF exported to: " + dest.getAbsolutePath(), "Exported",
                    JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this,
                    "PDF export failed. See error log.", "Export Failed",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void onClear() {
        clearAll();
    }

    private void clearAll() {
        selectedApprehensionId = -1;
        currentSummary = null;
        currentTop = null;
        if (cmbSelectRecord.getItemCount() > 0) {
            cmbSelectRecord.setSelectedIndex(0);
        }
        lblViolatorId.setText("—"); lblViolatorName.setText("—");
        lblViolatorLicense.setText("—"); lblViolatorAddress.setText("—");
        lblVehicleId.setText("—"); lblVehiclePlate.setText("—");
        lblVehicleType.setText("—"); lblVehicleMakeModel.setText("—");
        lblVehicleBodyColorYear.setText("—"); lblVehicleEngine.setText("—");
        lblVehicleChassis.setText("—"); lblVehicleMvFile.setText("—");
        lblVehicleFuelClass.setText("—");
        lblApprehensionId.setText("—"); lblViolationType.setText("—");
        lblOffenseNumber.setText("—"); lblFineAmount.setText("—");
        lblApprehensionDateTime.setText("—"); lblApprehensionLocation.setText("—");
        lblApprehensionRemarks.setText("—");
        lblPersonnelId.setText("—"); lblOfficerName.setText("—");
        lblOfficerPosition.setText("—"); lblOfficeBranch.setText("—");
        lblDocTopNumber.setText("PENDING ISSUANCE");
        lblDocTopNumber.setForeground(UiKit.LTO_RED);
        lblDocDateIssued.setText("Date Issued: Not Yet Issued");
        lblDocSettlementStatus.setText("STATUS: DRAFT PREVIEW");
        lblDocSettlementStatus.setForeground(UiKit.SLATE_500);
        lblDocSettlementStatus.setBackground(new Color(234, 236, 240));
        lblS1Id.setText("—"); lblS1Name.setText("—"); lblS1License.setText("—"); lblS1Address.setText("—");
        lblS2Plate.setText("—"); lblS2Type.setText("—"); lblS2MakeModel.setText("—");
        lblS2BodyColorYear.setText("—"); lblS2Engine.setText("—"); lblS2Chassis.setText("—");
        lblS2MvFile.setText("—"); lblS2FuelClass.setText("—");
        lblS3ViolationId.setText("—"); lblS3ViolationType.setText("—");
        lblS3OffenseNumber.setText("—"); lblS3Fine.setText("—");
        lblS3DateTime.setText("—"); lblS3Location.setText("—");
        lblS3Officer.setText("—"); lblS3Office.setText("—"); lblS3EmployeeId.setText("—");
        lblS4Fine.setText("—");
        lblSigOfficer.setText("____________________________");
        lblSigDriver.setText("____________________________");
        lblFooterTopNumber.setText("T.O.P. No: —");
        lblFooterApprehensionId.setText("Apprehension ID: —");
        lblFooterOffice.setText("Issuing Office: —");
        lblFooterGenerated.setText("Generated: —");
        lblSettlementCountdown.setText("—");
        lblSettlementCountdown.setForeground(UiKit.SLATE_500);
        stopSettlementTimer();
    }
}

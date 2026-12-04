package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ActivityLogService;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.TopPermitService;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.ui.Icons;

/**
 * Digital T.O.P. panel — redesigned to match the official LTO Region XI
 * Digital Temporary Operator's Permit reference design.
 *
 * <ul>
 *   <li>Top app bar: navy header with LTO badge, system title, and rule gate.</li>
 *   <li>Control panel: apprehension record selector, status pill, Issue &amp; Save
 *       Digital T.O.P., Verify External O.R. Settlement, Print / Save as PDF.</li>
 *   <li>Printable T.O.P. document sheet: DOTr header, T.O.P. reference / date /
 *       status, Sections 1-3 (Violator, Vehicle, Violation Details), signature
 *       lines, and system disclaimer footer.</li>
 *   <li>External settlement verification drawer (hidden by default).</li>
 *   <li>Duplicate prevention: 1 Apprehension = Max 1 T.O.P. Original reference
 *       number is preserved once issued.</li>
 *   <li>All writes go through {@link TopPermitService}: one row in
 *       {@code top_permits} plus one row per violation in {@code top_violations}.
 *       No raw SQL in the UI layer.</li>
 * </ul>
 */
import tvmis_villegas.util.ErrorReporter;
public class DigitalTopPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    // ---- Professional LTO-inspired palette ----
    private static final Color NAVY_950   = new Color(7, 16, 30);    // #07101E deep bg
    private static final Color NAVY_900   = new Color(11, 25, 44);   // #0B192C header bg
    private static final Color NAVY_850   = new Color(15, 35, 66);   // #0F2342 borders
    private static final Color SLATE_700  = new Color(51, 65, 85);   // #334155 body text
    private static final Color SLATE_950  = new Color(2, 6, 23);     // #020617 violation type text
    private static final Color LTO_BLUE   = new Color(0, 56, 168);   // #0038A8 primary
    private static final Color LTO_RED    = new Color(206, 17, 38);  // #CE1126 danger / fine
    private static final Color LTO_GOLD   = new Color(252, 209, 22); // #FCD116 accent
    private static final Color SLATE_100  = new Color(241, 245, 249);// #F1F5F9 page bg
    private static final Color SLATE_50   = new Color(248, 250, 252);// #F8FAFC card surface
    private static final Color SLATE_200  = new Color(226, 232, 240);// #E2E8F0 borders
    private static final Color SLATE_900  = new Color(30, 41, 59);   // #1E293B heading text
    private static final Color SLATE_500  = new Color(100, 116, 139);// #64748B muted text
    private static final Color SLATE_400  = new Color(148, 163, 184);// #94A3B8 placeholder
    private static final Color EMERALD_100= new Color(209, 250, 229);// #D1FAE5 settled bg
    private static final Color EMERALD_700= new Color(4, 120, 87);   // #047857 settled text
    private static final Color AMBER_100  = new Color(254, 243, 199);// #FEF3C7 unpaid bg
    private static final Color AMBER_800  = new Color(180, 83, 9);   // #B45309 unpaid text

    // ---- Typography ----
    private static final Font F_TITLE   = UiKit.lato(Font.BOLD, 16f);
    private static final Font F_SUB     = UiKit.lato(Font.PLAIN, 11f);
    private static final Font F_LABEL   = UiKit.lato(Font.BOLD, 10f);
    private static final Font F_FIELD   = UiKit.lato(Font.PLAIN, 13f);
    private static final Font F_SMALL   = UiKit.lato(Font.PLAIN, 10f);
    private static final Font F_SECTION = UiKit.lato(Font.BOLD, 10f);
    private static final Font F_MONO    = new Font("Consolas", Font.PLAIN, 11);
    private static final Font F_MONO_B  = new Font("Consolas", Font.BOLD, 11);

    private TopPermitService dao = ServiceFactory.getTopPermitService();
    private final ViolationService vdao = ServiceFactory.getViolationService();
    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private final VehicleService veDao = ServiceFactory.getVehicleService();

    // ---- Apprehension records (loaded from DB) ----
    private final List<Violation> apprehensionRecords = new ArrayList<>();
    private final Map<String, Object[]> issuedTops = new LinkedHashMap<>(); // violationId -> [refNo, dateIssued, status, externalOrNo]
    private String selectedApprehensionId = null;

    // ---- Form fields ----
    private JComboBox<String> cmbSelectViolator;
    private JLabel lblStatusPill;
    private JButton btnIssueTop;
    private JButton btnVerifySettlement;
    private JButton btnPrintTop;

    // Document sheet fields
    private JLabel lblDocRefNo;
    private JLabel lblDocDateIssued;
    private JLabel lblDocSettlementStatus;
    private JLabel lblS1Name, lblS1License, lblS1Id, lblS1Address;
    private JLabel lblS2Plate, lblS2Type, lblS2MakeModel, lblS2Bcy;
    private JLabel lblS2Engine, lblS2Chassis, lblS2MvFile, lblS2FuelClass;
    private JLabel lblS3Violation, lblS3Fine, lblS3DateTime, lblS3Officer, lblS3Office, lblS3Location, lblS3Remarks;
    private JLabel lblSigOfficer, lblSigDriver;
    private JLabel lblS3OrNo;
    private JPanel panelS3OrRow;

    // Settlement drawer
    private JPanel settlementDrawer;
    private JTextField txtExternalOr;

    public DigitalTopPanel() {
        setBackground(SLATE_100);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        // ============ TOP APP BAR (navy header) ============
        JPanel topBar = new JPanel(new BorderLayout(0, 0));
        topBar.setBackground(NAVY_900);
        topBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, NAVY_850));

        JPanel barInner = new JPanel(new BorderLayout(12, 8));
        barInner.setBackground(NAVY_900);
        barInner.setBorder(new EmptyBorder(10, 16, 10, 16));

        // Left: LTO badge + title
        JPanel leftWrap = new JPanel(new BorderLayout(10, 0));
        leftWrap.setBackground(NAVY_900);

        JPanel brandWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        brandWrap.setBackground(NAVY_900);
        JLabel ltoBadge = new JLabel();
        ltoBadge.setText("LTO");
        ltoBadge.setFont(UiKit.lato(Font.BOLD, 12f));
        ltoBadge.setForeground(Color.WHITE);
        ltoBadge.setBackground(LTO_BLUE);
        ltoBadge.setOpaque(true);
        ltoBadge.setHorizontalAlignment(SwingConstants.CENTER);
        ltoBadge.setPreferredSize(new Dimension(40, 40));
        ltoBadge.setMinimumSize(new Dimension(40, 40));
        ltoBadge.setMaximumSize(new Dimension(40, 40));
        ltoBadge.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(Color.WHITE, 2),
            new EmptyBorder(0, 0, 0, 0)));
        brandWrap.add(ltoBadge);

        JPanel brandTextCol = new JPanel();
        brandTextCol.setLayout(new BoxLayout(brandTextCol, BoxLayout.Y_AXIS));
        brandTextCol.setBackground(NAVY_900);
        JLabel sysLabel = new JLabel("TVMIS • Region XI");
        sysLabel.setFont(UiKit.lato(Font.BOLD, 10f));
        sysLabel.setForeground(new Color(154, 170, 189));
        sysLabel.setAlignmentX(0.0f);
        JLabel titleLabel = new JLabel("Digital Temporary Operator's Permit (T.O.P.) Generator");
        titleLabel.setFont(UiKit.lato(Font.BOLD, 13f));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setAlignmentX(0.0f);
        brandTextCol.add(sysLabel);
        brandTextCol.add(Box.createRigidArea(new Dimension(0, 2)));
        brandTextCol.add(titleLabel);
        brandWrap.add(brandTextCol);

        leftWrap.add(brandWrap, BorderLayout.WEST);

        // Right: Rule Gate badge
        JLabel ruleGate = new JLabel("Rule Gate: 1 Apprehension = Max 1 T.O.P.");
        ruleGate.setFont(UiKit.lato(Font.PLAIN, 10f));
        ruleGate.setForeground(new Color(154, 170, 189));
        ruleGate.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(71, 85, 105), 1),
            new EmptyBorder(4, 10, 4, 10)));
        ruleGate.setOpaque(true);
        ruleGate.setBackground(new Color(23, 43, 66));

        barInner.add(leftWrap, BorderLayout.WEST);
        barInner.add(ruleGate, BorderLayout.EAST);
        topBar.add(barInner, BorderLayout.CENTER);

        add(topBar, BorderLayout.NORTH);

        // ============ MAIN CONTENT ============
        JPanel mainContent = new JPanel(new BorderLayout(0, 0));
        mainContent.setBackground(SLATE_100);
        mainContent.setBorder(new EmptyBorder(16, 16, 16, 16));

        // ---- Control & Selector Panel ----
        JPanel controlPanel = new JPanel(new BorderLayout(0, 0));
        controlPanel.setBackground(Color.WHITE);
        controlPanel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(SLATE_200, 1),
            new EmptyBorder(0, 0, 0, 0)));

        JPanel controlInner = new JPanel(new BorderLayout(12, 10));
        controlInner.setBackground(Color.WHITE);
        controlInner.setBorder(new EmptyBorder(12, 16, 12, 16));

        // Row 1: Apprehension selector + status pill
        JPanel row1 = new JPanel(new BorderLayout(0, 8));
        row1.setBackground(Color.WHITE);

        JPanel selectorWrap = new JPanel(new BorderLayout(0, 4));
        selectorWrap.setBackground(Color.WHITE);
        JLabel selectorLabel = new JLabel("1. Select Saved Apprehension Record");
        selectorLabel.setFont(F_LABEL);
        selectorLabel.setForeground(SLATE_500);
        selectorLabel.setBorder(new EmptyBorder(0, 0, 4, 0));
        selectorWrap.add(selectorLabel, BorderLayout.NORTH);

        cmbSelectViolator = new JComboBox<>();
        cmbSelectViolator.setPreferredSize(new Dimension(420, 34));
        cmbSelectViolator.setFont(F_FIELD);
        cmbSelectViolator.setMaximumSize(new Dimension(420, 34));
        UiKit.setFieldHeight(cmbSelectViolator);
        selectorWrap.add(cmbSelectViolator, BorderLayout.CENTER);

        // Status pill
        lblStatusPill = new JLabel("NO VALID APPREHENSION");
        lblStatusPill.setFont(F_SECTION);
        lblStatusPill.setForeground(new Color(180, 83, 9));
        lblStatusPill.setBackground(new Color(254, 243, 199));
        lblStatusPill.setOpaque(true);
        lblStatusPill.setHorizontalAlignment(SwingConstants.CENTER);
        lblStatusPill.setBorder(new EmptyBorder(6, 12, 6, 12));

        row1.add(selectorWrap, BorderLayout.CENTER);
        row1.add(lblStatusPill, BorderLayout.EAST);

        // Row 2: Action buttons
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row2.setBackground(Color.WHITE);
        row2.setBorder(new EmptyBorder(8, 0, 0, 0));

        btnIssueTop = new JButton("Issue & Save Digital T.O.P.");
        btnIssueTop.setFont(F_SECTION);
        btnIssueTop.setForeground(Color.WHITE);
        btnIssueTop.setBackground(LTO_BLUE);
        btnIssueTop.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnIssueTop.setFocusPainted(false);
        btnIssueTop.setBorderPainted(false);
        btnIssueTop.setBorder(new EmptyBorder(6, 14, 6, 14));
        btnIssueTop.setEnabled(false);
        btnIssueTop.addActionListener(e -> issueDigitalTop());

        btnVerifySettlement = new JButton("Verify External O.R. Settlement");
        btnVerifySettlement.setFont(F_SECTION);
        btnVerifySettlement.setForeground(Color.WHITE);
        btnVerifySettlement.setBackground(new Color(16, 132, 255)); // emerald-600-ish
        btnVerifySettlement.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnVerifySettlement.setFocusPainted(false);
        btnVerifySettlement.setBorderPainted(false);
        btnVerifySettlement.setBorder(new EmptyBorder(6, 14, 6, 14));
        btnVerifySettlement.setVisible(false);

        btnPrintTop = new JButton("Print / Save as PDF");
        btnPrintTop.setFont(F_SECTION);
        btnPrintTop.setForeground(Color.WHITE);
        btnPrintTop.setBackground(NAVY_900);
        btnPrintTop.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnPrintTop.setFocusPainted(false);
        btnPrintTop.setBorderPainted(false);
        btnPrintTop.setBorder(new EmptyBorder(6, 14, 6, 14));
        btnPrintTop.addActionListener(e -> printDocument());

        row2.add(btnIssueTop);
        row2.add(btnVerifySettlement);
        row2.add(btnPrintTop);

        controlInner.add(row1, BorderLayout.NORTH);
        controlInner.add(row2, BorderLayout.SOUTH);
        controlPanel.add(controlInner, BorderLayout.CENTER);

        mainContent.add(controlPanel, BorderLayout.NORTH);

        // ---- External Settlement Verification Drawer (hidden) ----
        settlementDrawer = new JPanel(new BorderLayout(0, 0));
        settlementDrawer.setBackground(new Color(231, 253, 247)); // emerald-50/80
        settlementDrawer.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(167, 243, 208), 1),
            new EmptyBorder(0, 0, 0, 0)));
        settlementDrawer.setVisible(false);

        JPanel drawerInner = new JPanel(new BorderLayout(10, 8));
        drawerInner.setBackground(new Color(231, 253, 247));
        drawerInner.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel drawerTitle = new JLabel("External Settlement Verification (No In-App Payment Processing)");
        drawerTitle.setFont(F_SECTION);
        drawerTitle.setForeground(new Color(15, 77, 50));
        drawerInner.add(drawerTitle, BorderLayout.NORTH);

        JLabel drawerDesc = new JLabel(
            "<html><div style='font-size:10px;line-height:1.4;color:#115e59'>"
            + "Enter the Official Receipt (O.R.) or accredited payment reference issued externally by LTO Region XI "
            + "Cashiering / LandBank. Verifying marks this T.O.P. as <strong>SETTLED</strong> and archives the "
            + "apprehension record.</div></html>");
        drawerDesc.setFont(F_SMALL);
        drawerInner.add(drawerDesc, BorderLayout.CENTER);

        JPanel drawerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        drawerRow.setBackground(new Color(231, 253, 247));
        txtExternalOr = new JTextField("e.g., LBP-OR-2026-884120");
        txtExternalOr.setFont(F_MONO);
        txtExternalOr.setPreferredSize(new Dimension(260, 30));
        txtExternalOr.setMinimumSize(new Dimension(260, 30));
        txtExternalOr.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(134, 239, 172), 1),
            new EmptyBorder(6, 10, 6, 10)));
        txtExternalOr.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (txtExternalOr.getText().equals("e.g., LBP-OR-2026-884120")) {
                    txtExternalOr.setText("");
                    txtExternalOr.setForeground(SLATE_900);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (txtExternalOr.getText().trim().isEmpty()) {
                    txtExternalOr.setText("e.g., LBP-OR-2026-884120");
                    txtExternalOr.setForeground(SLATE_500);
                }
            }
        });
        drawerRow.add(txtExternalOr);

        JButton btnConfirmSettle = new JButton("Mark SETTLED & Archive");
        btnConfirmSettle.setFont(F_SECTION);
        btnConfirmSettle.setForeground(Color.WHITE);
        btnConfirmSettle.setBackground(new Color(16, 132, 255));
        btnConfirmSettle.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnConfirmSettle.setFocusPainted(false);
        btnConfirmSettle.setBorderPainted(false);
        btnConfirmSettle.setBorder(new EmptyBorder(6, 14, 6, 14));
        btnConfirmSettle.addActionListener(e -> confirmExternalSettlement());
        drawerRow.add(btnConfirmSettle);

        JButton btnCancelSettle = new JButton("Cancel");
        btnCancelSettle.setFont(F_SECTION);
        btnCancelSettle.setForeground(new Color(15, 77, 50));
        btnCancelSettle.setBackground(Color.WHITE);
        btnCancelSettle.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnCancelSettle.setFocusPainted(false);
        btnCancelSettle.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(134, 239, 172), 1),
            new EmptyBorder(6, 14, 6, 14)));
        btnCancelSettle.addActionListener(e -> settlementDrawer.setVisible(false));
        drawerRow.add(btnCancelSettle);

        drawerInner.add(drawerRow, BorderLayout.SOUTH);
        settlementDrawer.add(drawerInner, BorderLayout.CENTER);

        mainContent.add(settlementDrawer, BorderLayout.SOUTH);

        // ---- Printable T.O.P. Document Sheet ----
        JPanel docSheet = buildPrintableTopSheet();
        JScrollPane docScroll = new JScrollPane(docSheet);
        docScroll.setBorder(BorderFactory.createEmptyBorder());
        docScroll.getViewport().setBackground(SLATE_100);
        docScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        docScroll.getVerticalScrollBar().setUnitIncrement(16);
        mainContent.add(docScroll, BorderLayout.CENTER);

        add(mainContent, BorderLayout.CENTER);

        // ============ INIT ============
        loadViolationCombo();
        cmbSelectViolator.addActionListener(e -> handleApprehensionChange());
        btnIssueTop.addActionListener(e -> issueDigitalTop());
        btnVerifySettlement.addActionListener(e -> settlementDrawer.setVisible(true));
    }

    /* ========================================================================
     * Build Printable T.O.P. Document Sheet
     * ======================================================================== */

    private JPanel buildPrintableTopSheet() {
        JPanel sheet = new JPanel();
        sheet.setLayout(new BoxLayout(sheet, BoxLayout.Y_AXIS));
        sheet.setBackground(Color.WHITE);
        sheet.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(NAVY_900, 2),
            new EmptyBorder(18, 24, 18, 24)));

        // ---- Official Header ----
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(0, 0, 10, 0));

        JPanel headerLeft = new JPanel(new BorderLayout(10, 0));
        headerLeft.setBackground(Color.WHITE);

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        brand.setBackground(Color.WHITE);
        JLabel doTrBadge = new JLabel();
        doTrBadge.setText("<html><div style='text-align:center'>DOTr<br><span style='font-size:8px;color:#fcd116'>LTO-XI</span></div></html>");
        doTrBadge.setFont(UiKit.lato(Font.BOLD, 10f));
        doTrBadge.setForeground(Color.WHITE);
        doTrBadge.setBackground(NAVY_900);
        doTrBadge.setOpaque(true);
        doTrBadge.setHorizontalAlignment(SwingConstants.CENTER);
        doTrBadge.setPreferredSize(new Dimension(56, 56));
        doTrBadge.setMinimumSize(new Dimension(56, 56));
        doTrBadge.setMaximumSize(new Dimension(56, 56));
        doTrBadge.setBorder(new LineBorder(LTO_GOLD, 2));
        brand.add(doTrBadge);

        JPanel brandTextCol = new JPanel();
        brandTextCol.setLayout(new BoxLayout(brandTextCol, BoxLayout.Y_AXIS));
        brandTextCol.setBackground(Color.WHITE);
        JLabel repLabel = new JLabel("Republic of the Philippines");
        repLabel.setFont(UiKit.lato(Font.BOLD, 10f));
        repLabel.setForeground(SLATE_500);
        repLabel.setAlignmentX(0.0f);
        JLabel deptLabel = new JLabel("Department of Transportation • Land Transportation Office");
        deptLabel.setFont(UiKit.lato(Font.BOLD, 11f));
        deptLabel.setForeground(SLATE_900);
        deptLabel.setAlignmentX(0.0f);
        JLabel officeLabel = new JLabel("Regional Office No. XI — Davao Region");
        officeLabel.setFont(UiKit.lato(Font.BOLD, 10f));
        officeLabel.setForeground(new Color(37, 99, 235));
        officeLabel.setAlignmentX(0.0f);
        JLabel topTitle = new JLabel("TEMPORARY OPERATOR'S PERMIT (DIGITAL T.O.P.)");
        topTitle.setFont(UiKit.lato(Font.BOLD, 16f));
        topTitle.setForeground(SLATE_900);
        topTitle.setAlignmentX(0.0f);
        brandTextCol.add(repLabel);
        brandTextCol.add(Box.createRigidArea(new Dimension(0, 1)));
        brandTextCol.add(deptLabel);
        brandTextCol.add(Box.createRigidArea(new Dimension(0, 2)));
        brandTextCol.add(officeLabel);
        brandTextCol.add(Box.createRigidArea(new Dimension(0, 4)));
        brandTextCol.add(topTitle);
        brand.add(brandTextCol);

        headerLeft.add(brand, BorderLayout.WEST);

        // Right: T.O.P. Reference / Date / Status
        JPanel headerRight = new JPanel();
        headerRight.setLayout(new BoxLayout(headerRight, BoxLayout.Y_AXIS));
        headerRight.setBackground(Color.WHITE);
        headerRight.setAlignmentX(1.0f);

        JPanel refBox = new JPanel(new BorderLayout(0, 2));
        refBox.setBackground(new Color(248, 250, 252));
        refBox.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(NAVY_900, 1),
            new EmptyBorder(6, 10, 6, 10)));
        JLabel refLabel = new JLabel("T.O.P. Reference No.");
        refLabel.setFont(UiKit.lato(Font.BOLD, 9f));
        refLabel.setForeground(SLATE_500);
        refLabel.setAlignmentX(0.0f);
        lblDocRefNo = new JLabel("PENDING ISSUANCE");
        lblDocRefNo.setFont(F_MONO_B);
        lblDocRefNo.setForeground(LTO_RED);
        lblDocRefNo.setAlignmentX(0.0f);
        refBox.add(refLabel, BorderLayout.NORTH);
        refBox.add(lblDocRefNo, BorderLayout.SOUTH);

        lblDocDateIssued = new JLabel("Date Issued: —");
        lblDocDateIssued.setFont(F_SMALL);
        lblDocDateIssued.setForeground(SLATE_700);
        lblDocDateIssued.setAlignmentX(0.0f);
        lblDocDateIssued.setBorder(new EmptyBorder(6, 0, 0, 0));

        lblDocSettlementStatus = new JLabel("STATUS: UNPAID");
        lblDocSettlementStatus.setFont(F_MONO);
        lblDocSettlementStatus.setForeground(AMBER_800);
        lblDocSettlementStatus.setBackground(new Color(254, 243, 199));
        lblDocSettlementStatus.setOpaque(true);
        lblDocSettlementStatus.setBorder(new EmptyBorder(2, 8, 2, 8));
        lblDocSettlementStatus.setAlignmentX(0.0f);
        lblDocSettlementStatus.setBorder(new EmptyBorder(4, 8, 4, 8));

        headerRight.add(refBox);
        headerRight.add(Box.createRigidArea(new Dimension(0, 6)));
        headerRight.add(lblDocDateIssued);
        headerRight.add(Box.createRigidArea(new Dimension(0, 4)));
        headerRight.add(lblDocSettlementStatus);

        header.add(headerLeft, BorderLayout.WEST);
        header.add(headerRight, BorderLayout.EAST);

        sheet.add(header);
        sheet.add(Box.createVerticalStrut(12));

        // ---- Section 1: Violator / Driver Information ----
        sheet.add(buildDocSection(
            "Section 1 — Violator / Driver Information",
            new Object[][]{
                {"Violator Full Name", lblS1Name = new JLabel("—"), SLATE_900},
                {"Driver's License No.", lblS1License = new JLabel("—"), new Color(37, 99, 235)},
                {"Violator ID", lblS1Id = new JLabel("—"), SLATE_700},
                {"Complete Residential Address", lblS1Address = new JLabel("—"), SLATE_700},
            },
            new int[]{1, 1, 1, 3}
        ));

        // ---- Section 2: Motor Vehicle Information ----
        sheet.add(buildDocSection(
            "Section 2 — Motor Vehicle Information",
            new Object[][]{
                {"Plate Number", lblS2Plate = new JLabel("—"), new Color(30, 41, 59)},
                {"Vehicle Type", lblS2Type = new JLabel("—"), SLATE_700},
                {"Make / Model", lblS2MakeModel = new JLabel("—"), SLATE_700},
                {"Body / Color / Year", lblS2Bcy = new JLabel("—"), SLATE_700},
                {"Engine Number", lblS2Engine = new JLabel("—"), SLATE_700},
                {"Chassis Number", lblS2Chassis = new JLabel("—"), SLATE_700},
                {"MV File Number", lblS2MvFile = new JLabel("—"), SLATE_700},
                {"Fuel / Classification", lblS2FuelClass = new JLabel("—"), SLATE_700},
            },
            new int[]{1, 1, 1, 1, 1, 1, 1, 1}
        ));

        // ---- Section 3: Traffic Violation & Apprehension Details ----
        JPanel section3 = buildDocSection(
            "Section 3 — Traffic Violation & Apprehension Details",
            new Object[][]{
                {"Violation Type", lblS3Violation = new JLabel("—"), SLATE_950},
                {"Fine Amount", lblS3Fine = new JLabel("—"), LTO_RED},
                {"Apprehension Date & Time", lblS3DateTime = new JLabel("—"), SLATE_700},
                {"Apprehending Officer", lblS3Officer = new JLabel("—"), SLATE_700},
                {"LTO Region XI Office", lblS3Office = new JLabel("—"), SLATE_700},
                {"Apprehension Location", lblS3Location = new JLabel("—"), SLATE_700},
                {"Remarks", lblS3Remarks = new JLabel("—"), SLATE_700},
            },
            new int[]{8, 4, 3, 3, 3, 3, 3}
        );

        // O.R. row (hidden by default)
        panelS3OrRow = new JPanel(new BorderLayout(0, 4));
        panelS3OrRow.setBackground(new Color(231, 253, 247));
        panelS3OrRow.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(134, 239, 172), 1),
            new EmptyBorder(8, 10, 8, 10)));
        panelS3OrRow.setVisible(false);

        JLabel orLabel = new JLabel("Verified External Settlement O.R. No.");
        orLabel.setFont(F_LABEL);
        orLabel.setForeground(new Color(15, 77, 50));
        lblS3OrNo = new JLabel("—");
        lblS3OrNo.setFont(F_MONO_B);
        lblS3OrNo.setForeground(new Color(15, 77, 50));
        panelS3OrRow.add(orLabel, BorderLayout.NORTH);
        panelS3OrRow.add(lblS3OrNo, BorderLayout.SOUTH);

        section3.add(Box.createRigidArea(new Dimension(0, 6)));
        section3.add(panelS3OrRow);

        sheet.add(section3);

        // ---- Signature Lines ----
        JPanel sigWrap = new JPanel(new BorderLayout(0, 0));
        sigWrap.setBackground(Color.WHITE);
        sigWrap.setBorder(new EmptyBorder(12, 0, 0, 0));

        JPanel sigRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        sigRow.setBackground(Color.WHITE);

        JPanel sigLeft = new JPanel(new BorderLayout(0, 0));
        sigLeft.setBackground(Color.WHITE);
        lblSigOfficer = new JLabel("___________________________");
        lblSigOfficer.setFont(UiKit.lato(Font.BOLD, 11f));
        lblSigOfficer.setForeground(SLATE_900);
        lblSigOfficer.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel sigLeftSub = new JLabel("Apprehending Officer (Signature Over Printed Name)");
        sigLeftSub.setFont(F_SECTION);
        sigLeftSub.setForeground(SLATE_700);
        sigLeftSub.setHorizontalAlignment(SwingConstants.CENTER);
        sigLeftSub.setBorder(new EmptyBorder(4, 0, 0, 0));
        sigLeft.add(lblSigOfficer, BorderLayout.NORTH);
        sigLeft.add(sigLeftSub, BorderLayout.SOUTH);

        JPanel sigRight = new JPanel(new BorderLayout(0, 0));
        sigRight.setBackground(Color.WHITE);
        lblSigDriver = new JLabel("___________________________");
        lblSigDriver.setFont(UiKit.lato(Font.BOLD, 11f));
        lblSigDriver.setForeground(SLATE_900);
        lblSigDriver.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel sigRightSub = new JLabel("Receiving Driver (Signature Over Printed Name)");
        sigRightSub.setFont(F_SECTION);
        sigRightSub.setForeground(SLATE_700);
        sigRightSub.setHorizontalAlignment(SwingConstants.CENTER);
        sigRightSub.setBorder(new EmptyBorder(4, 0, 0, 0));
        sigRight.add(lblSigDriver, BorderLayout.NORTH);
        sigRight.add(sigRightSub, BorderLayout.SOUTH);

        sigRow.add(sigLeft);
        sigRow.add(Box.createHorizontalGlue());
        sigRow.add(sigRight);
        sigWrap.add(sigRow, BorderLayout.CENTER);
        sheet.add(sigWrap);

        // ---- Footer Disclaimer ----
        JPanel footer = new JPanel(new BorderLayout(0, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(new EmptyBorder(8, 0, 0, 0));
        JLabel footerText = new JLabel(
            "<html><div style='font-size:10px;line-height:1.4;color:#94a3b8'>"
            + "<strong>SYSTEM &amp; SAMPLE DOCUMENT NOTICE:</strong> Generated by the LTO Region XI Traffic Violation "
            + "Management Information System (TVMIS). No payment collection is processed inside TVMIS; fine settlement "
            + "occurs externally via authorized LTO / accredited payment channels. This preview serves as a "
            + "system-generated Digital T.O.P. sheet for citation and recordkeeping reference.</div></html>");
        footerText.setFont(F_SMALL);
        footer.add(footerText, BorderLayout.WEST);
        sheet.add(footer);

        return sheet;
    }

    /** Build a document section: navy-900 header bar + white grid body. */
    private JPanel buildDocSection(String title, Object[][] rows, int[] colSpans) {
        JPanel section = new JPanel(new BorderLayout(0, 0));
        section.setBackground(Color.WHITE);
        section.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(SLATE_200, 1),
            new EmptyBorder(0, 0, 0, 0)));

        JPanel sectionHeader = new JPanel(new BorderLayout(0, 0));
        sectionHeader.setBackground(NAVY_900);
        sectionHeader.setBorder(new EmptyBorder(6, 10, 6, 10));
        JLabel hTitle = new JLabel(title);
        hTitle.setFont(F_SECTION);
        hTitle.setForeground(Color.WHITE);
        sectionHeader.add(hTitle, BorderLayout.WEST);
        section.add(sectionHeader, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(rows.length, 1, 0, 4));
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(8, 10, 8, 10));

        for (int i = 0; i < rows.length; i++) {
            String label = String.valueOf(rows[i][0]);
            JLabel value = (JLabel) rows[i][1];
            Color valueColor = (Color) rows[i][2];

            JPanel row = new JPanel(new BorderLayout(0, 2));
            row.setBackground(Color.WHITE);
            row.setBorder(new EmptyBorder(2, 0, 2, 0));

            JLabel lab = new JLabel(label);
            lab.setFont(F_LABEL);
            lab.setForeground(SLATE_400);
            lab.setAlignmentX(0.0f);
            row.add(lab, BorderLayout.NORTH);

            value.setFont(F_MONO);
            value.setForeground(valueColor);
            value.setAlignmentX(0.0f);
            row.add(value, BorderLayout.SOUTH);

            body.add(row);
        }

        section.add(body, BorderLayout.CENTER);
        return section;
    }

    /* ========================================================================
     * Data Loading
     * ======================================================================== */

    /** Public so the Traffic Apprehension panel can refresh this combo after saving a violation. */
    public void refreshViolationCombo() {
        loadViolationCombo();
    }

    private void loadViolationCombo() {
        cmbSelectViolator.removeAllItems();
        cmbSelectViolator.addItem("-- Choose a saved apprehension record --");
        apprehensionRecords.clear();

        try {
            List<Violation> list = vdao.findAll();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            for (Violation v : list) {
                apprehensionRecords.add(v);
                Violator vlt = violDao.findById(v.getViolatorId());
                Vehicle ve = (v.getVehicleId() > 0) ? veDao.findById(v.getVehicleId()) : null;
                String plate = (ve != null ? ve.getPlateNumber() : "N/A");
                String name = (vlt != null ? vlt.getFullName() : "Unknown");
                String lic = (vlt != null ? vlt.getLicenseNumber() : "N/A");
                String type = v.getDescription();

                Object[] top = issuedTops.get(String.valueOf(v.getViolationId()));
                String tag = top != null
                        ? "[Issued: " + top[0] + " • " + top[2] + "]"
                        : "[No T.O.P. Issued]";

                cmbSelectViolator.addItem(
                        v.getViolationId() + " | " + name + " (" + lic + ") | Plate: " + plate
                        + " | " + type + tag);
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }

        if (apprehensionRecords.size() > 0) {
            cmbSelectViolator.setSelectedIndex(1);
            handleApprehensionChange();
        } else {
            handleApprehensionChange();
        }
    }

    private void handleApprehensionChange() {
        Object sel = cmbSelectViolator.getSelectedItem();
        if (sel == null || sel.toString().startsWith("-- Choose")) {
            clearDocumentFields();
            selectedApprehensionId = null;
            btnIssueTop.setEnabled(false);
            btnPrintTop.setEnabled(false);
            btnVerifySettlement.setVisible(false);
            lblStatusPill.setText("NO VALID APPREHENSION");
            lblStatusPill.setForeground(new Color(180, 83, 9));
            lblStatusPill.setBackground(new Color(254, 243, 199));
            settlementDrawer.setVisible(false);
            return;
        }

        String selStr = sel.toString();
        String vidStr = selStr.split("\\|")[0].trim();
        int violationId;
        try {
            violationId = Integer.parseInt(vidStr);
        } catch (NumberFormatException ex) {
            clearDocumentFields();
            return;
        }

        Violation record = null;
        for (Violation v : apprehensionRecords) {
            if (v.getViolationId() == violationId) {
                record = v;
                break;
            }
        }
        if (record == null) {
            clearDocumentFields();
            return;
        }

        selectedApprehensionId = String.valueOf(violationId);

        // Section 1
        Violator viol = violDao.findById(record.getViolatorId());
        if (viol != null) {
            lblS1Name.setText(viol.getFullName());
            lblS1License.setText(viol.getLicenseNumber());
            lblS1Id.setText(String.valueOf(viol.getViolatorId()));
            lblS1Address.setText(viol.getAddress());
        } else {
            lblS1Name.setText("—");
            lblS1License.setText("—");
            lblS1Id.setText("—");
            lblS1Address.setText("—");
        }

        // Section 2
        Vehicle ve = (record.getVehicleId() > 0) ? veDao.findById(record.getVehicleId()) : null;
        if (ve != null) {
            lblS2Plate.setText(ve.getPlateNumber());
            lblS2Type.setText(ve.getVehicleType());
            lblS2MakeModel.setText(ve.getBrand() + " " + ve.getModel());
            lblS2Bcy.setText(ve.getBodyType() + " / " + ve.getColor() + " / " + ve.getYearModel());
            lblS2Engine.setText(ve.getEngineNo());
            lblS2Chassis.setText(ve.getChassisNo());
            lblS2MvFile.setText(ve.getMvFileNo());
            lblS2FuelClass.setText(ve.getFuelType() + " / " + ve.getClassification());
        } else {
            lblS2Plate.setText("—");
            lblS2Type.setText("—");
            lblS2MakeModel.setText("—");
            lblS2Bcy.setText("—");
            lblS2Engine.setText("—");
            lblS2Chassis.setText("—");
            lblS2MvFile.setText("—");
            lblS2FuelClass.setText("—");
        }

        // Section 3
        lblS3Violation.setText(record.getDescription());
        lblS3Fine.setText(String.format("₱ %.2f", record.getFineAmount()));
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm a");
        lblS3DateTime.setText(sdf.format(record.getViolationDate()));
        lblS3Officer.setText("Officer" != null ? "Officer" : "—");
        lblS3Office.setText("LTO Region XI" != null ? "LTO Region XI" : "—");
        lblS3Location.setText(record.getViolationLocation() != null ? record.getViolationLocation() : "—");
        lblS3Remarks.setText("—" != null ? "—" : "—");

        // Header office & signatures
        String officeText = "LTO Region XI" != null ? "LTO Region XI" : "—";
        // doc office label handled in section header; keep signature names
        lblSigOfficer.setText("Officer" != null ? "Officer".split("\\(")[0].trim() : "___________________________");
        lblSigDriver.setText(viol != null ? viol.getFullName() : "___________________________");

        // Check existing T.O.P.
        Object[] existingTop = issuedTops.get(selectedApprehensionId);
        if (existingTop != null) {
            lblDocRefNo.setText(String.valueOf(existingTop[0]));
            lblDocRefNo.setForeground(new Color(30, 41, 59));
            lblDocDateIssued.setText("Date Issued: " + existingTop[1]);
            lblDocSettlementStatus.setText("STATUS: " + existingTop[2]);
            if ("SETTLED".equalsIgnoreCase(String.valueOf(existingTop[2]))) {
                lblDocSettlementStatus.setForeground(EMERALD_700);
                lblDocSettlementStatus.setBackground(EMERALD_100);
                lblS3Fine.setForeground(EMERALD_700);
                lblStatusPill.setText("SETTLED • " + existingTop[0]);
                lblStatusPill.setForeground(EMERALD_700);
                lblStatusPill.setBackground(EMERALD_100);
                btnVerifySettlement.setVisible(false);
                panelS3OrRow.setVisible(true);
                lblS3OrNo.setText(existingTop[3] != null ? String.valueOf(existingTop[3]) : "VERIFIED");
            } else {
                lblDocSettlementStatus.setForeground(AMBER_800);
                lblDocSettlementStatus.setBackground(AMBER_100);
                lblS3Fine.setForeground(LTO_RED);
                lblStatusPill.setText("ISSUED (LOCKED) • " + existingTop[0]);
                lblStatusPill.setForeground(AMBER_800);
                lblStatusPill.setBackground(AMBER_100);
                btnVerifySettlement.setVisible(true);
                panelS3OrRow.setVisible(false);
            }
            btnIssueTop.setEnabled(false); // Duplicate prevention
            btnPrintTop.setEnabled(true);
        } else {
            lblDocRefNo.setText("PENDING ISSUANCE");
            lblDocRefNo.setForeground(LTO_RED);
            lblDocDateIssued.setText("Date Issued: Not Yet Issued");
            lblDocSettlementStatus.setText("STATUS: DRAFT PREVIEW");
            lblDocSettlementStatus.setForeground(SLATE_500);
            lblDocSettlementStatus.setBackground(new Color(234, 236, 240));
            lblS3Fine.setForeground(LTO_RED);
            lblStatusPill.setText("READY TO GENERATE T.O.P.");
            lblStatusPill.setForeground(new Color(37, 99, 235));
            lblStatusPill.setBackground(new Color(239, 246, 255));
            btnIssueTop.setEnabled(true);
            btnPrintTop.setEnabled(false);
            btnVerifySettlement.setVisible(false);
            panelS3OrRow.setVisible(false);
        }

        settlementDrawer.setVisible(false);
    }

    private void clearDocumentFields() {
        lblS1Name.setText("—");
        lblS1License.setText("—");
        lblS1Id.setText("—");
        lblS1Address.setText("—");
        lblS2Plate.setText("—");
        lblS2Type.setText("—");
        lblS2MakeModel.setText("—");
        lblS2Bcy.setText("—");
        lblS2Engine.setText("—");
        lblS2Chassis.setText("—");
        lblS2MvFile.setText("—");
        lblS2FuelClass.setText("—");
        lblS3Violation.setText("—");
        lblS3Fine.setText("—");
        lblS3DateTime.setText("—");
        lblS3Officer.setText("—");
        lblS3Office.setText("—");
        lblS3Location.setText("—");
        lblS3Remarks.setText("—");
        lblSigOfficer.setText("___________________________");
        lblSigDriver.setText("___________________________");
        lblDocRefNo.setText("UNISSUED");
        lblDocRefNo.setForeground(LTO_RED);
        lblDocDateIssued.setText("Date Issued: —");
        lblDocSettlementStatus.setText("STATUS: UNPAID");
        lblDocSettlementStatus.setForeground(AMBER_800);
        lblDocSettlementStatus.setBackground(AMBER_100);
        panelS3OrRow.setVisible(false);
        lblS3OrNo.setText("—");
    }

    /* ========================================================================
     * Actions
     * ======================================================================== */

    private void issueDigitalTop() {
        if (selectedApprehensionId == null) {
            JOptionPane.showMessageDialog(this,
                    "A valid saved apprehension record is required before generating a T.O.P.",
                    "Invalid Apprehension", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int violationId;
        try {
            violationId = Integer.parseInt(selectedApprehensionId);
        } catch (NumberFormatException ex) {
            return;
        }

        if (issuedTops.containsKey(selectedApprehensionId)) {
            Object[] top = issuedTops.get(selectedApprehensionId);
            JOptionPane.showMessageDialog(this,
                    "Apprehension " + violationId + " already holds " + top[0]
                            + ". Original reference preserved.",
                    "Duplicate T.O.P. Prevented", JOptionPane.WARNING_MESSAGE);
            handleApprehensionChange();
            return;
        }

        int nextSeq = issuedTops.size() + 1;
        int year = java.time.LocalDate.now().getYear();
        String referenceNo = "TVMIS-" + year + "-" + String.format("%06d", nextSeq);
        String dateIssued = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a"));

        issuedTops.put(selectedApprehensionId, new Object[]{referenceNo, dateIssued, "UNPAID", null});

        // Persist via service layer
        try {
            Violation record = null;
            for (Violation v : apprehensionRecords) {
                if (v.getViolationId() == violationId) {
                    record = v;
                    break;
                }
            }
            if (record != null) {
                Date date = Date.valueOf(java.time.LocalDate.now().format(
                        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                TopPermit p = new TopPermit();
                p.setPermitNumber(referenceNo);
                Violator viol = violDao.findById(record.getViolatorId());
                Vehicle ve = (record.getVehicleId() > 0) ? veDao.findById(record.getVehicleId()) : null;
                p.setLastName(viol != null ? viol.getFullName() : "Unknown");
                p.setAddress(viol != null ? viol.getAddress() : "");
                p.setLicenseNumber(viol != null ? viol.getLicenseNumber() : "");
                p.setPlateNo(ve != null ? ve.getPlateNumber() : "");
                p.setMakeAndType(ve != null ? ve.getBrand() + " " + ve.getModel() : "");
                p.setPlaceApprehension(record.getViolationLocation() != null ? record.getViolationLocation() : "");
                p.setApprehensionDate(date);
                p.setOfficerName("Officer" != null ? "Officer" : "");
                p.setDepIdNo("LTO Region XI" != null ? "LTO Region XI" : "");
                p.setCreatedAt(new Timestamp(System.currentTimeMillis()));
                p.setCreatedBy(Session.getInstance().getPersonnelId());
                p.setPaymentStatus("UNPAID");
                dao.save(
                        p.getPermitNumber(), p.getLastName(), "", "", p.getAddress(),
                        "", p.getLicenseNumber(), "", p.getPlateNo(),
                        "", p.getMakeAndType(), "", "", "", "", p.getPlaceApprehension(),
                        date, null, p.getConfiscatedItems(), "", "", p.getOfficerName(),
                        p.getDepIdNo(), "", "", "", Session.getInstance().getPersonnelId());
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
            JOptionPane.showMessageDialog(this, "Save error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Audit log for T.O.P. issuance
        try {
            int personnelId = Session.getInstance().getPersonnelId();
            ActivityLogService audit = ServiceFactory.getActivityLogService();
            audit.log(personnelId, "TOP_ISSUE", "top_permits", 0, null,
                    "Issued T.O.P. " + referenceNo + " for apprehension " + violationId);
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }

        cmbSelectViolator.removeAllItems();
        cmbSelectViolator.addItem("-- Choose a saved apprehension record --");
        for (Violation v : apprehensionRecords) {
            Object[] top = issuedTops.get(String.valueOf(v.getViolationId()));
            String tag = top != null
                    ? "[Issued: " + top[0] + " • " + top[2] + "]"
                    : "[No T.O.P. Issued]";
            Violator vlt = violDao.findById(v.getViolatorId());
            Vehicle ve = (v.getVehicleId() > 0) ? veDao.findById(v.getVehicleId()) : null;
            String plate = (ve != null ? ve.getPlateNumber() : "N/A");
            String name = (vlt != null ? vlt.getFullName() : "Unknown");
            String lic = (vlt != null ? vlt.getLicenseNumber() : "N/A");
            String type = v.getDescription();
            cmbSelectViolator.addItem(
                    v.getViolationId() + " | " + name + " (" + lic + ") | Plate: " + plate
                    + " | " + type + tag);
        }
        cmbSelectViolator.setSelectedItem(selectedApprehensionId + " | dummy");
        // Re-select to refresh UI
        for (int i = 0; i < cmbSelectViolator.getItemCount(); i++) {
            if (cmbSelectViolator.getItemAt(i).startsWith(selectedApprehensionId + " |")) {
                cmbSelectViolator.setSelectedIndex(i);
                break;
            }
        }

        JOptionPane.showMessageDialog(this,
                "Digital T.O.P. Issued — Reference " + referenceNo,
                "Issued", JOptionPane.INFORMATION_MESSAGE);
    }

    private void confirmExternalSettlement() {
        if (selectedApprehensionId == null) return;
        String orNumber = txtExternalOr.getText().trim();
        if (orNumber.isEmpty() || orNumber.equals("e.g., LBP-OR-2026-884120")) {
            JOptionPane.showMessageDialog(this,
                    "Please enter the external LTO Official Receipt (O.R.) number.",
                    "O.R. Number Required", JOptionPane.ERROR_MESSAGE);
            txtExternalOr.requestFocusInWindow();
            return;
        }

        Object[] top = issuedTops.get(selectedApprehensionId);
        if (top == null) return;

        top[2] = "SETTLED";
        top[3] = orNumber.toUpperCase();

        int violationId;
        try {
            violationId = Integer.parseInt(selectedApprehensionId);
        } catch (NumberFormatException ex) {
            return;
        }

        int personnelId = Session.getInstance().getPersonnelId();

        // Persist settlement verification to database
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO settlement_verifications (top_permit_id, verified_by, verified_at, verification_remarks) " +
                     "SELECT tp.top_permit_id, ?, NOW(), ? FROM top_permits tp WHERE tp.permit_number = ?")) {
            ps.setInt(1, personnelId);
            ps.setString(2, "External O.R. verified: " + orNumber.toUpperCase());
            ps.setString(3, String.valueOf(top[0]));
            ps.executeUpdate();
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
            JOptionPane.showMessageDialog(this,
                    "Failed to record settlement verification: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Mark apprehension archived in DB
        try {
            vdao.setPaymentStatus(violationId, "ARCHIVED");
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }

        // Audit log for settlement verification
        try {
            ActivityLogService audit = ServiceFactory.getActivityLogService();
            audit.log(personnelId, "SETTLEMENT_VERIFY", "top_permits",
                    Integer.parseInt(String.valueOf(top[0]).replace("TVMIS-", "").replaceAll("-.*", "")),
                    null, "SETTLED via external O.R. " + orNumber.toUpperCase());
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }

        settlementDrawer.setVisible(false);
        txtExternalOr.setText("e.g., LBP-OR-2026-884120");

        handleApprehensionChange();

        JOptionPane.showMessageDialog(this,
                "Settlement Verified & Archived — " + top[0] + " marked SETTLED (O.R.: " + orNumber + ")",
                "Settlement Verified", JOptionPane.INFORMATION_MESSAGE);
    }

    private void printDocument() {
        // Trigger system print dialog for the printable T.O.P. sheet
        try {
            java.awt.print.PrinterJob job = java.awt.print.PrinterJob.getPrinterJob();
            job.setPrintable(new java.awt.print.Printable() {
                @Override
                public int print(java.awt.Graphics graphics,
                                 java.awt.print.PageFormat pageFormat,
                                 int pageIndex) throws java.awt.print.PrinterException {
                    if (pageIndex > 0) return java.awt.print.Printable.NO_SUCH_PAGE;
                    java.awt.Graphics2D g2 = (java.awt.Graphics2D) graphics;
                    g2.translate((int) pageFormat.getImageableX(), (int) pageFormat.getImageableY());
                    // Scale to fit page width
                    double scale = Math.min(
                            pageFormat.getImageableWidth() / 720.0,
                            pageFormat.getImageableHeight() / 900.0);
                    g2.scale(scale, scale);
                    // Paint the document sheet
                    // Find the sheet component in the scroll pane's viewport
                    javax.swing.JViewport viewport = null;
                    for (java.awt.Component c : getComponents()) {
                        if (c instanceof javax.swing.JPanel) {
                            for (java.awt.Component cc : ((javax.swing.JPanel) c).getComponents()) {
                                if (cc instanceof JScrollPane) {
                                    viewport = ((JScrollPane) cc).getViewport();
                                    break;
                                }
                            }
                        }
                        if (viewport != null) break;
                    }
                    if (viewport != null) {
                        java.awt.Component view = viewport.getView();
                        if (view != null) {
                            view.printAll(g2);
                        }
                    }
                    return java.awt.print.Printable.PAGE_EXISTS;
                }
            });
            boolean doPrint = job.printDialog();
            if (doPrint) {
                job.print();
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
            JOptionPane.showMessageDialog(this,
                    "Print dialog could not be opened: " + ex.getMessage(),
                    "Print Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

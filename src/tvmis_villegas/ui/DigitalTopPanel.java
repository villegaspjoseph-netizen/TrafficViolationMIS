package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.Box;
import javax.swing.BoxLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.TopPermitService;

public class DigitalTopPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final Color NAVY = new Color(14, 42, 71);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color WHITE = Color.WHITE;
    private static final Color OFFICIAL_PAPER = Color.WHITE;
    private static final Color GRAY_BG = new Color(240, 243, 248);
    private static final Color GRAY_LINE = new Color(222, 226, 232);
    private static final Color TEXT_DARK = new Color(31, 41, 55);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color SLATE_900 = new Color(15, 23, 42);
    private static final Color SLATE_800 = new Color(30, 41, 59);
    private static final Color SLATE_700 = new Color(51, 65, 85);
    private static final Color BLUE_600 = new Color(37, 99, 235);
    private static final Color BLUE_700 = new Color(29, 78, 216);
    private static final Color BLUE_900 = new Color(30, 58, 138);
    private static final Color EMERALD_400 = new Color(52, 211, 153);
    private static final Color AMBER_400 = new Color(251, 191, 36);
    private static final Color RED_400 = new Color(248, 113, 113);

    private static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_SMALL_B = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font FONT_MONO = new Font("JetBrains Mono", Font.BOLD, 14);

    private TopPermitService dao = ServiceFactory.getTopPermitService();

    private JTextField txtPermitNo, txtLastName, txtFirstName, txtMiddleName;
    private JTextField txtAddress, txtLicenseNo, txtLicenseOther;
    private JTextField txtPlateNo, txtFileNo, txtMakeAndType;
    private JTextField txtEngineNo, txtChassisNo, txtRegisteredOwner, txtOwnerAddress;
    private JTextField txtPlaceApprehension, txtRedemptionOffice;
    private JTextField txtOfficerPrintedName, txtDepIdNo, txtUnitStation;

    private JCheckBox chkLicense, chkVehicle;
    private List<JCheckBox> violationCheckboxes = new ArrayList<>();
    private List<String> violationCodes = new ArrayList<>();
    private JTextArea txtNotesRemarks;

    private boolean editMode = false;
    private int editingId = -1;

    public DigitalTopPanel() {
        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // ============ TOP TOOLBAR (mirrors HTML toolbar) ============
        JPanel toolbar = new JPanel(new BorderLayout(12, 8));
        toolbar.setBackground(SLATE_900);
        toolbar.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel brand = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 0));
        brand.setBackground(SLATE_900);
        JLabel tvmisMark = new JLabel("TVMIS");
        tvmisMark.setFont(new Font("Segoe UI", Font.BOLD, 16));
        tvmisMark.setForeground(WHITE);
        brand.add(tvmisMark);

        JPanel titleCol = new JPanel();
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));
        titleCol.setBackground(SLATE_900);
        JLabel pageTitle = new JLabel("Digital Citation Entry Module");
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        pageTitle.setForeground(WHITE);
        JLabel subTitle = new JLabel("LTO Temporary Operator's Permit (TOP) Digitizer");
        subTitle.setFont(FONT_SMALL);
        subTitle.setForeground(new Color(148, 163, 184));
        titleCol.add(pageTitle);
        titleCol.add(subTitle);

        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actions.setBackground(SLATE_900);
        actions.add(styleBtn("Clear", false));
        actions.add(styleBtn("Print / PDF", false));
        actions.add(styleBtn("Save & Export JSON", true));

        toolbar.add(brand, BorderLayout.WEST);
        toolbar.add(titleCol, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);

        // ============ OFFICIAL PAPER FORM ============
        JPanel formCard = new JPanel();
        formCard.setBackground(OFFICIAL_PAPER);
        formCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1), new EmptyBorder(14, 14, 14, 14)));
        formCard.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 4, 4, 4);

        int row = 0;

        // --- Government Header ---
        JPanel headerPanel = new JPanel(new BorderLayout(10, 0));
        headerPanel.setBackground(OFFICIAL_PAPER);
        headerPanel.setBorder(new EmptyBorder(0, 0, 12, 0));

        JLabel republic = new JLabel("REPUBLIC OF THE PHILIPPINES");
        republic.setFont(FONT_SMALL_B);
        republic.setForeground(TEXT_DARK);
        republic.setAlignmentX(JLabel.CENTER_ALIGNMENT);

        JLabel dot = new JLabel("Department of Transportation");
        dot.setFont(FONT_SMALL);
        dot.setForeground(TEXT_MUTED);
        dot.setAlignmentX(JLabel.CENTER_ALIGNMENT);

        JLabel lto = new JLabel("LAND TRANSPORTATION OFFICE");
        lto.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lto.setForeground(TEXT_DARK);
        lto.setAlignmentX(JLabel.CENTER_ALIGNMENT);

        JLabel office = new JLabel("East Avenue, Quezon City");
        office.setFont(FONT_SMALL);
        office.setForeground(TEXT_MUTED);
        office.setAlignmentX(JLabel.CENTER_ALIGNMENT);

        JPanel centerCol = new JPanel();
        centerCol.setLayout(new BoxLayout(centerCol, BoxLayout.Y_AXIS));
        centerCol.setBackground(OFFICIAL_PAPER);
        centerCol.add(republic);
        centerCol.add(dot);
        centerCol.add(lto);
        centerCol.add(office);

        headerPanel.add(new JLabel(""), BorderLayout.WEST);
        headerPanel.add(centerCol, BorderLayout.CENTER);
        headerPanel.add(new JLabel(""), BorderLayout.EAST);

        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(headerPanel, gbc);
        row++;

        // --- Permit Number Row ---
        JPanel permitRow = new JPanel(new BorderLayout(8, 0));
        permitRow.setBackground(OFFICIAL_PAPER);
        JLabel permitLabel = new JLabel("TEMPORARY OPERATOR'S PERMIT (TOP)");
        permitLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        permitLabel.setForeground(TEXT_DARK);
        permitRow.add(permitLabel, BorderLayout.WEST);

        JPanel permitInput = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 4, 0));
        permitInput.setBackground(OFFICIAL_PAPER);
        JLabel noLabel = new JLabel("No.");
        noLabel.setFont(FONT_BOLD);
        noLabel.setForeground(SLATE_800);
        txtPermitNo = new JTextField();
        txtPermitNo.setFont(FONT_MONO);
        txtPermitNo.setForeground(BLUE_900);
        txtPermitNo.setPreferredSize(new Dimension(140, 26));
        txtPermitNo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, BLUE_600),
            new EmptyBorder(0, 2, 0, 2)));
        permitInput.add(noLabel);
        permitInput.add(txtPermitNo);
        permitRow.add(permitInput, BorderLayout.EAST);

        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(permitRow, gbc);
        row++;

        // --- Section I: Violator & License Details ---
        JPanel sectionI = sectionHeader("I.  TO");
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(sectionI, gbc);
        row++;

        // Name split
        JPanel nameRow = new JPanel(new BorderLayout(6, 0));
        nameRow.setBackground(OFFICIAL_PAPER);
        JLabel nameLabel = new JLabel("Name:");
        nameLabel.setFont(FONT_BOLD);
        nameLabel.setForeground(SLATE_800);
        nameRow.add(nameLabel, BorderLayout.WEST);

        JPanel nameInputs = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        nameInputs.setBackground(OFFICIAL_PAPER);
        txtLastName = field("DELA CRUZ", 120);
        txtFirstName = field("JUAN", 120);
        txtMiddleName = field("SANTOS", 100);
        JLabel lastTag = tag("(last)");
        JLabel firstTag = tag("(first)");
        JLabel midTag = tag("(middle)");
        nameInputs.add(txtLastName); nameInputs.add(lastTag);
        nameInputs.add(txtFirstName); nameInputs.add(firstTag);
        nameInputs.add(txtMiddleName); nameInputs.add(midTag);
        nameRow.add(nameInputs, BorderLayout.CENTER);

        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(nameRow, gbc);
        row++;

        // Address
        JPanel addrRow = new JPanel(new BorderLayout(6, 0));
        addrRow.setBackground(OFFICIAL_PAPER);
        JLabel addrLabel = new JLabel("Address:");
        addrLabel.setFont(FONT_BOLD);
        addrLabel.setForeground(SLATE_800);
        addrRow.add(addrLabel, BorderLayout.WEST);
        txtAddress = field("Street, Barangay, Municipality/City, Province", 400);
        addrRow.add(txtAddress, BorderLayout.CENTER);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(addrRow, gbc);
        row++;

        // License / Permit Types
        JPanel licRow = new JPanel(new BorderLayout(6, 0));
        licRow.setBackground(OFFICIAL_PAPER);
        JLabel licLabel = new JLabel("License/Permit:");
        licLabel.setFont(FONT_BOLD);
        licLabel.setForeground(SLATE_800);
        licRow.add(licLabel, BorderLayout.WEST);

        JPanel licInputs = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        licInputs.setBackground(OFFICIAL_PAPER);
        JLabel noText = new JLabel("License/Permit No.:");
        noText.setFont(FONT_SMALL);
        noText.setForeground(TEXT_MUTED);
        txtLicenseNo = field("N01-23-456789", 140);
        licInputs.add(noText);
        licInputs.add(txtLicenseNo);

        String[] licTypes = {"Professional", "Non-Prof", "Conductor", "Student Permit", "Others"};
        for (String lt : licTypes) {
            JCheckBox cb = new JCheckBox(lt);
            cb.setFont(FONT_SMALL);
            cb.setBackground(OFFICIAL_PAPER);
            cb.setForeground(TEXT_DARK);
            cb.setFocusPainted(false);
            licInputs.add(cb);
            violationCheckboxes.add(cb);
            violationCodes.add(lt);
        }

        JLabel otherLabel = new JLabel("Others:");
        otherLabel.setFont(FONT_SMALL);
        otherLabel.setForeground(TEXT_MUTED);
        txtLicenseOther = field("Specify if others", 140);
        licInputs.add(otherLabel);
        licInputs.add(txtLicenseOther);

        licRow.add(licInputs, BorderLayout.CENTER);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(licRow, gbc);
        row++;

        // --- Section II: Motor Vehicle Details ---
        JPanel sectionII = sectionHeader("While driving the motor vehicle described as follows:");
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(sectionII, gbc);
        row++;

        // Row 1: Plate, File, Make/Type
        JPanel mvRow1 = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 12, 2));
        mvRow1.setBackground(OFFICIAL_PAPER);
        mvRow1.add(labeledField("Plate No.:", txtPlateNo = field("ABC 1234", 140)));
        mvRow1.add(labeledField("File No.:", txtFileNo = field("", 100)));
        mvRow1.add(labeledField("Make and Type:", txtMakeAndType = field("HONDA / MC", 160)));
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(mvRow1, gbc);
        row++;

        // Row 2: Engine, Chassis
        JPanel mvRow2 = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 12, 2));
        mvRow2.setBackground(OFFICIAL_PAPER);
        mvRow2.add(labeledField("Engine No.:", txtEngineNo = field("", 160)));
        mvRow2.add(labeledField("Chassis No.:", txtChassisNo = field("", 160)));
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(mvRow2, gbc);
        row++;

        // Registered Owner
        JPanel ownerRow = new JPanel(new BorderLayout(6, 0));
        ownerRow.setBackground(OFFICIAL_PAPER);
        JLabel ownerLabel = new JLabel("Registered Owner:");
        ownerLabel.setFont(FONT_SMALL);
        ownerLabel.setForeground(TEXT_MUTED);
        ownerRow.add(ownerLabel, BorderLayout.WEST);
        txtRegisteredOwner = field("", 400);
        ownerRow.add(txtRegisteredOwner, BorderLayout.CENTER);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(ownerRow, gbc);
        row++;

        // Owner Address
        JPanel ownerAddrRow = new JPanel(new BorderLayout(6, 0));
        ownerAddrRow.setBackground(OFFICIAL_PAPER);
        JLabel ownerAddrLabel = new JLabel("Address:");
        ownerAddrLabel.setFont(FONT_SMALL);
        ownerAddrLabel.setForeground(TEXT_MUTED);
        ownerAddrRow.add(ownerAddrLabel, BorderLayout.WEST);
        txtOwnerAddress = field("", 400);
        ownerAddrRow.add(txtOwnerAddress, BorderLayout.CENTER);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(ownerAddrRow, gbc);
        row++;

        // --- Violations Section (3-Column Official Layout) ---
        JPanel sectionIV = sectionHeader("You are hereby charged with the following violation/s:");
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(sectionIV, gbc);
        row++;

        JPanel violationsGrid = new JPanel(new java.awt.GridLayout(1, 3, 10, 8));
        violationsGrid.setBackground(OFFICIAL_PAPER);

        // Column 1
        JPanel col1 = new JPanel();
        col1.setLayout(new BoxLayout(col1, BoxLayout.Y_AXIS));
        col1.setBackground(OFFICIAL_PAPER);
        JLabel hA = new JLabel("A. License-Related Violations");
        hA.setFont(FONT_SMALL_B);
        hA.setForeground(TEXT_DARK);
        hA.setAlignmentX(JLabel.LEFT_ALIGNMENT);
        col1.add(hA);
        col1.add(Box.createRigidArea(new Dimension(0, 2)));
        addViolationCheckbox(col1, "Driving w/o a valid driver's license/conductor's permit", "A1");
        addViolationCheckbox(col1, "Driving MV used in the commission of crime", "A2");
        addViolationCheckbox(col1, "Commission of a crime in the course of apprehension", "A3");
        addViolationCheckbox(col1, "Driving MV under the influence of alcohol, dangerous drugs", "A4");
        addViolationCheckbox(col1, "Reckless Driving", "A5");
        addViolationCheckbox(col1, "Submission of fake documents in relation to application for a DL (New/Renewal)", "A6");
        addViolationCheckbox(col1, "Failure to wear the prescribed seat belt device", "A7");
        addViolationCheckbox(col1, "Failure to require his/her passenger to wear the prescribed seat belt device", "A8");
        violationsGrid.add(col1);

        // Column 2
        JPanel col2 = new JPanel();
        col2.setLayout(new BoxLayout(col2, BoxLayout.Y_AXIS));
        col2.setBackground(OFFICIAL_PAPER);
        addViolationCheckbox(col2, "Failure to wear the standard helmet (driver/backrider)", "A9");
        addViolationCheckbox(col2, "Failure to carry DL, OR/CR while driving", "A10");
        JLabel hB = new JLabel("B. MV Registration Violations");
        hB.setFont(FONT_SMALL_B);
        hB.setForeground(TEXT_DARK);
        hB.setAlignmentX(JLabel.LEFT_ALIGNMENT);
        col2.add(Box.createRigidArea(new Dimension(0, 4)));
        col2.add(hB);
        col2.add(Box.createRigidArea(new Dimension(0, 2)));
        addViolationCheckbox(col2, "Driving an unregistered MV", "B1");
        addViolationCheckbox(col2, "Unauthorized MV modification", "B2");
        addViolationCheckbox(col2, "Operating a right hand drive MV", "B3");
        addViolationCheckbox(col2, "MV w/o or defective / improper / unauthorized accessories, devices, equipment and parts", "B4");
        addViolationCheckbox(col2, "Failure to attach or improper attachment / tampering of authorized MV plates and/or 3rd plate sticker", "B5");
        addViolationCheckbox(col2, "Smoke belching", "B6");
        violationsGrid.add(col2);

        // Column 3
        JPanel col3 = new JPanel();
        col3.setLayout(new BoxLayout(col3, BoxLayout.Y_AXIS));
        col3.setBackground(OFFICIAL_PAPER);
        addViolationCheckbox(col3, "Fraud in relation to MV registration", "B7");
        JLabel hC = new JLabel("C. Violation in connection with dimension, specifications, weight and load limit");
        hC.setFont(FONT_SMALL_B);
        hC.setForeground(TEXT_DARK);
        hC.setAlignmentX(JLabel.LEFT_ALIGNMENT);
        col3.add(Box.createRigidArea(new Dimension(0, 4)));
        col3.add(hC);
        col3.add(Box.createRigidArea(new Dimension(0, 2)));
        addViolationCheckbox(col3, "Load extending beyond projected width without permit", "C1");
        addViolationCheckbox(col3, "Axle overloading", "C2");
        addViolationCheckbox(col3, "Operating a passenger bus/truck with cargo exceeding 160 kilograms", "C3");
        JLabel hD = new JLabel("D. Other Violation/s (Pls. specify)");
        hD.setFont(FONT_SMALL_B);
        hD.setForeground(TEXT_DARK);
        hD.setAlignmentX(JLabel.LEFT_ALIGNMENT);
        col3.add(Box.createRigidArea(new Dimension(0, 4)));
        col3.add(hD);
        col3.add(Box.createRigidArea(new Dimension(0, 2)));
        txtOther1 = field("Specify violation line 1...", 200);
        txtOther2 = field("Specify violation line 2...", 200);
        txtOther3 = field("Specify violation line 3...", 200);
        col3.add(txtOther1);
        col3.add(Box.createRigidArea(new Dimension(0, 2)));
        col3.add(txtOther2);
        col3.add(Box.createRigidArea(new Dimension(0, 2)));
        col3.add(txtOther3);
        violationsGrid.add(col3);

        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        formCard.add(violationsGrid, gbc);
        row++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0;

        // --- Apprehension, Confiscation & Legal Clauses ---
        JPanel sectionV = sectionHeader("Apprehension, Confiscation & Legal Clauses");
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(sectionV, gbc);
        row++;

        // Place, Date, Time
        JPanel pdtRow = new JPanel(new BorderLayout(6, 0));
        pdtRow.setBackground(OFFICIAL_PAPER);
        JLabel pdtLabel = new JLabel("Place of Apprehension:");
        pdtLabel.setFont(FONT_BOLD);
        pdtLabel.setForeground(SLATE_800);
        pdtRow.add(pdtLabel, BorderLayout.WEST);
        txtPlaceApprehension = field("Highway / Street / Municipality", 300);
        pdtRow.add(txtPlaceApprehension, BorderLayout.CENTER);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(pdtRow, gbc);
        row++;

        JPanel dateTimeRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 12, 2));
        dateTimeRow.setBackground(OFFICIAL_PAPER);
        dateTimeRow.add(labeledField("Date:", txtApprehensionDate = field("", 120)));
        dateTimeRow.add(labeledField("Time:", txtApprehensionTime = field("", 100)));
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(dateTimeRow, gbc);
        row++;

        // Confiscated Items
        JPanel confiscRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        confiscRow.setBackground(OFFICIAL_PAPER);
        JLabel confLabel = new JLabel("II. CONFISCATED ITEM(S):");
        confLabel.setFont(FONT_SMALL_B);
        confLabel.setForeground(TEXT_DARK);
        confiscRow.add(confLabel);
        chkLicense = new JCheckBox("Driver's License");
        chkLicense.setFont(FONT_SMALL);
        chkLicense.setBackground(OFFICIAL_PAPER);
        chkLicense.setForeground(TEXT_DARK);
        chkLicense.setFocusPainted(false);
        chkVehicle = new JCheckBox("Motor Vehicle");
        chkVehicle.setFont(FONT_SMALL);
        chkVehicle.setBackground(OFFICIAL_PAPER);
        chkVehicle.setForeground(TEXT_DARK);
        chkVehicle.setFocusPainted(false);
        confiscRow.add(chkLicense);
        confiscRow.add(chkVehicle);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(confiscRow, gbc);
        row++;

        // Redemption Office
        JPanel redeemRow = new JPanel(new BorderLayout(6, 0));
        redeemRow.setBackground(OFFICIAL_PAPER);
        JLabel redeemLabel = new JLabel("III.  Your driver/conductor's license/student permit may be redeemed/claimed at LTO");
        redeemLabel.setFont(FONT_SMALL);
        redeemLabel.setForeground(TEXT_DARK);
        redeemRow.add(redeemLabel, BorderLayout.WEST);
        txtRedemptionOffice = field("District Office / Agency", 250);
        redeemRow.add(txtRedemptionOffice, BorderLayout.CENTER);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(redeemRow, gbc);
        row++;

        // Legal Notice
        JPanel legalPanel = new JPanel(new BorderLayout(4, 0));
        legalPanel.setBackground(new Color(241, 245, 249));
        legalPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1), new EmptyBorder(6, 8, 6, 8)));
        JLabel ivLabel = new JLabel("IV.");
        ivLabel.setFont(FONT_SMALL_B);
        ivLabel.setForeground(TEXT_DARK);
        String legalText = "This Temporary Operator's Permit (TOP) shall authorize the driver to operate a motor vehicle for a period of seventy-two (72) hours only. Further, all apprehensions are deemed admitted unless contested by filing a written contest within five (5) days from date of apprehension. However, failure of the driver to pay the corresponding penalty within fifteen (15) days from the date of apprehension shall cause the automatic suspension of his driver's license for a period of thirty (30) days from the date of apprehension, in addition to the fines and penalties prescribed hereunder. The LTO shall resolve any contested case within five (5) days from receipt of said written contest.";
        JTextArea legalTextLabel = new JTextArea(legalText);
        legalTextLabel.setFont(FONT_SMALL);
        legalTextLabel.setForeground(TEXT_MUTED);
        legalTextLabel.setBackground(new Color(241, 245, 249));
        legalTextLabel.setLineWrap(true);
        legalTextLabel.setWrapStyleWord(true);
        legalTextLabel.setEditable(false);
        legalTextLabel.setFocusable(false);
        legalTextLabel.setBorder(BorderFactory.createEmptyBorder());
        JPanel legalInner = new JPanel(new BorderLayout(4, 0));
        legalInner.setBackground(new Color(241, 245, 249));
        legalInner.add(ivLabel, BorderLayout.WEST);
        legalInner.add(legalTextLabel, BorderLayout.CENTER);
        legalPanel.add(legalInner, BorderLayout.CENTER);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(legalPanel, gbc);
        row++;

        // --- Signatures & Notes ---
        JPanel sectionVI = sectionHeader("Signatures & Notes");
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 4;
        formCard.add(sectionVI, gbc);
        row++;

        // Driver Signature
        JPanel driverSigRow = new JPanel(new BorderLayout(6, 0));
        driverSigRow.setBackground(OFFICIAL_PAPER);
        JPanel driverSigCard = new JPanel();
        driverSigCard.setLayout(new BoxLayout(driverSigCard, BoxLayout.Y_AXIS));
        driverSigCard.setBackground(OFFICIAL_PAPER);
        driverSigCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, SLATE_800), new EmptyBorder(2, 0, 4, 0)));
        driverSigCard.setPreferredSize(new Dimension(288, 55));
        driverSigCard.add(Box.createVerticalGlue());
        driverSigCard.add(Box.createVerticalGlue());
        driverSigRow.add(driverSigCard, BorderLayout.CENTER);
        JLabel driverSigLabel = new JLabel("(Signature of Driver)");
        driverSigLabel.setFont(FONT_SMALL);
        driverSigLabel.setForeground(TEXT_MUTED);
        driverSigLabel.setAlignmentX(JLabel.CENTER_ALIGNMENT);
        JPanel driverSigWrap = new JPanel(new BorderLayout());
        driverSigWrap.setBackground(OFFICIAL_PAPER);
        driverSigWrap.add(driverSigCard, BorderLayout.CENTER);
        driverSigWrap.add(driverSigLabel, BorderLayout.SOUTH);
        driverSigRow.add(driverSigWrap, BorderLayout.CENTER);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        formCard.add(driverSigRow, gbc);

        // Notes / Remarks
        JPanel notesRow = new JPanel(new BorderLayout(6, 0));
        notesRow.setBackground(OFFICIAL_PAPER);
        notesRow.setBorder(new EmptyBorder(0, 8, 0, 0));
        JLabel notesLabel = new JLabel("NOTES / REMARKS");
        notesLabel.setFont(FONT_BOLD);
        notesLabel.setForeground(SLATE_800);
        notesRow.add(notesLabel, BorderLayout.NORTH);
        txtNotesRemarks = new JTextArea(2, 40);
        txtNotesRemarks.setFont(FONT_MONO);
        txtNotesRemarks.setForeground(BLUE_900);
        txtNotesRemarks.setLineWrap(true);
        txtNotesRemarks.setWrapStyleWord(true);
        txtNotesRemarks.setBorder(BorderFactory.createLineBorder(GRAY_LINE, 1));
        notesRow.add(new JScrollPane(txtNotesRemarks), BorderLayout.CENTER);
        gbc.gridx = 2; gbc.gridy = row; gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        formCard.add(notesRow, gbc);
        row++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0;

        // Officer Signature
        JPanel officerSigRow = new JPanel(new BorderLayout(6, 0));
        officerSigRow.setBackground(OFFICIAL_PAPER);
        JPanel officerSigCard = new JPanel();
        officerSigCard.setLayout(new BoxLayout(officerSigCard, BoxLayout.Y_AXIS));
        officerSigCard.setBackground(OFFICIAL_PAPER);
        officerSigCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, SLATE_800), new EmptyBorder(2, 0, 4, 0)));
        officerSigCard.setPreferredSize(new Dimension(400, 55));
        officerSigCard.add(Box.createVerticalGlue());
        officerSigCard.add(Box.createVerticalGlue());
        officerSigRow.add(officerSigCard, BorderLayout.CENTER);
        JLabel officerSigLabel = new JLabel("(Signature over Printed Name)");
        officerSigLabel.setFont(FONT_SMALL);
        officerSigLabel.setForeground(TEXT_MUTED);
        officerSigLabel.setAlignmentX(JLabel.CENTER_ALIGNMENT);
        JPanel officerSigWrap = new JPanel(new BorderLayout());
        officerSigWrap.setBackground(OFFICIAL_PAPER);
        officerSigWrap.add(officerSigCard, BorderLayout.CENTER);
        officerSigWrap.add(officerSigLabel, BorderLayout.SOUTH);
        officerSigRow.add(officerSigWrap, BorderLayout.CENTER);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        formCard.add(officerSigRow, gbc);

        // Officer Details
        JPanel officerDetails = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 12, 2));
        officerDetails.setBackground(OFFICIAL_PAPER);
        officerDetails.add(labeledField("Dep. ID No.:", txtDepIdNo = field("", 100)));
        officerDetails.add(labeledField("Unit/Station:", txtUnitStation = field("", 140)));
        officerDetails.add(labeledField("Printed Name:", txtOfficerPrintedName = field("", 160)));
        gbc.gridx = 2; gbc.gridy = row; gbc.gridwidth = 2;
        formCard.add(officerDetails, gbc);

        // Add form card to scroll pane — vertical scroll only, no horizontal
        JScrollPane scrollPane = new JScrollPane(formCard);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        // Constrain content width to viewport so text never forces horizontal scroll
        scrollPane.getViewport().addChangeListener(e -> {
            int vw = scrollPane.getViewport().getExtentSize().width;
            formCard.setPreferredSize(new Dimension(vw, formCard.getPreferredSize().height));
        });
        add(scrollPane, BorderLayout.CENTER);

        // Bottom action buttons
        JPanel bottomBtns = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        bottomBtns.setBackground(GRAY_BG);
        bottomBtns.setBorder(new EmptyBorder(8, 0, 0, 0));
        JButton btnSave = styleBtn("Save TOP Record", true);
        JButton btnClear = styleBtn("Clear", false);
        bottomBtns.add(btnClear);
        bottomBtns.add(btnSave);
        add(bottomBtns, BorderLayout.SOUTH);

        btnSave.addActionListener(e -> saveRecord());
        btnClear.addActionListener(e -> clearForm());
    }

    private JPanel sectionHeader(String text) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(OFFICIAL_PAPER);
        panel.setBorder(new EmptyBorder(8, 0, 6, 0));
        JLabel label = new JLabel(text);
        label.setFont(FONT_SMALL_B);
        label.setForeground(TEXT_DARK);
        panel.add(label, BorderLayout.WEST);
        return panel;
    }

    private JPanel labeledField(String label, JTextField field) {
        JPanel p = new JPanel(new BorderLayout(2, 0));
        p.setBackground(OFFICIAL_PAPER);
        JLabel l = new JLabel(label);
        l.setFont(FONT_SMALL);
        l.setForeground(TEXT_MUTED);
        p.add(l, BorderLayout.WEST);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private JTextField field(String placeholder, int width) {
        JTextField f = new JTextField(placeholder);
        f.setFont(FONT_BASE);
        f.setPreferredSize(new Dimension(width, 24));
        f.setForeground(TEXT_MUTED);
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) {
                if (f.getText().equals(placeholder)) { f.setText(""); f.setForeground(TEXT_DARK); }
            }
            public void focusLost(java.awt.event.FocusEvent e) {
                if (f.getText().isEmpty()) { f.setText(placeholder); f.setForeground(TEXT_MUTED); }
            }
        });
        return f;
    }

    private void addViolationCheckbox(JPanel panel, String text, String code) {
        JCheckBox cb = new JCheckBox(text);
        cb.setFont(FONT_SMALL);
        cb.setBackground(OFFICIAL_PAPER);
        cb.setForeground(TEXT_DARK);
        cb.setFocusPainted(false);
        cb.setAlignmentX(JLabel.LEFT_ALIGNMENT);
        panel.add(cb);
        panel.add(Box.createRigidArea(new Dimension(0, 1)));
        violationCheckboxes.add(cb);
        violationCodes.add(code);
    }

    private JTextField txtOther1, txtOther2, txtOther3, txtApprehensionDate, txtApprehensionTime;

    private JButton styleBtn(String text, boolean primary) {
        JButton b = new JButton(text);
        b.setFont(FONT_SMALL_B);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new Insets(4, 12, 4, 12));
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        if (primary) {
            b.setBackground(BLUE_600);
            b.setForeground(WHITE);
            b.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(BLUE_700); }
                public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(BLUE_600); }
            });
        } else {
            b.setBackground(new Color(30, 41, 59, 120));
            b.setForeground(WHITE);
            b.setBorder(BorderFactory.createLineBorder(new Color(30, 41, 59), 1));
            b.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(new Color(30, 41, 59)); }
                public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(new Color(30, 41, 59, 120)); }
            });
        }
        return b;
    }

    private Tag tag(String t) {
        return new Tag(t);
    }

    private static class Tag extends JLabel {
        Tag(String text) {
            super(text);
            setFont(FONT_SMALL);
            setForeground(TEXT_MUTED);
        }
    }

    private void clearForm() {
        txtPermitNo.setText("");
        txtLastName.setText(""); txtFirstName.setText(""); txtMiddleName.setText("");
        txtAddress.setText("");
        txtLicenseNo.setText(""); txtLicenseOther.setText("");
        txtPlateNo.setText(""); txtFileNo.setText(""); txtMakeAndType.setText("");
        txtEngineNo.setText(""); txtChassisNo.setText("");
        txtRegisteredOwner.setText(""); txtOwnerAddress.setText("");
        txtPlaceApprehension.setText("");
        txtApprehensionDate.setText(""); txtApprehensionTime.setText("");
        txtRedemptionOffice.setText("");
        txtOfficerPrintedName.setText(""); txtDepIdNo.setText(""); txtUnitStation.setText("");
        txtNotesRemarks.setText("");
        txtOther1.setText(""); txtOther2.setText(""); txtOther3.setText("");
        for (JCheckBox cb : violationCheckboxes) cb.setSelected(false);
        chkLicense.setSelected(false); chkVehicle.setSelected(false);
        editMode = false; editingId = -1;
    }

    private void saveRecord() {
        String permitNo = txtPermitNo.getText().trim();
        if (permitNo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Permit Number is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        TopPermit p = new TopPermit();
        p.setPermitNumber(permitNo);
        p.setLastName(txtLastName.getText().trim());
        p.setFirstName(txtFirstName.getText().trim());
        p.setMiddleName(txtMiddleName.getText().trim());
        p.setAddress(txtAddress.getText().trim());

        StringBuilder licType = new StringBuilder();
        boolean first = true;
        for (int i = 0; i < violationCheckboxes.size(); i++) {
            JCheckBox cb = violationCheckboxes.get(i);
            if (cb.isSelected()) {
                if (!first) licType.append(", ");
                licType.append(violationCodes.get(i));
                first = false;
            }
        }
        p.setLicenseType(licType.toString());
        p.setLicenseNumber(txtLicenseNo.getText().trim());
        p.setLicenseOther(txtLicenseOther.getText().trim());

        p.setPlateNo(txtPlateNo.getText().trim());
        p.setFileNo(txtFileNo.getText().trim());
        p.setMakeAndType(txtMakeAndType.getText().trim());
        p.setEngineNo(txtEngineNo.getText().trim());
        p.setChassisNo(txtChassisNo.getText().trim());
        p.setRegisteredOwner(txtRegisteredOwner.getText().trim());
        p.setOwnerAddress(txtOwnerAddress.getText().trim());

        p.setPlaceApprehension(txtPlaceApprehension.getText().trim());
        p.setApprehensionDate(null);
        p.setApprehensionTime(null);
        StringBuilder conf = new StringBuilder();
        if (chkLicense.isSelected()) conf.append("Driver's License");
        if (chkVehicle.isSelected()) {
            if (conf.length() > 0) conf.append(", ");
            conf.append("Motor Vehicle");
        }
        p.setConfiscatedItems(conf.toString());
        p.setRedemptionOffice(txtRedemptionOffice.getText().trim());
        p.setNotesRemarks(txtNotesRemarks.getText().trim());
        p.setOfficerName(txtOfficerPrintedName.getText().trim());
        p.setDepIdNo(txtDepIdNo.getText().trim());
        p.setUnitStation(txtUnitStation.getText().trim());
        p.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        p.setCreatedBy(Session.getInstance().getPersonnelId());

        if (editMode) {
            boolean ok = dao.update(editingId, p.getPermitNumber(), p.getLastName(), p.getFirstName(),
                p.getMiddleName(), p.getAddress(), p.getLicenseType(), p.getLicenseNumber(),
                p.getLicenseOther(), p.getPlateNo(), p.getFileNo(), p.getMakeAndType(),
                p.getEngineNo(), p.getChassisNo(), p.getRegisteredOwner(), p.getOwnerAddress(),
                p.getPlaceApprehension(), p.getApprehensionDate(), p.getApprehensionTime(),
                p.getConfiscatedItems(), p.getRedemptionOffice(), p.getNotesRemarks(),
                p.getOfficerName(), p.getDepIdNo(), p.getUnitStation());
            if (ok) {
                JOptionPane.showMessageDialog(this, "TOP record updated successfully.");
            } else {
                JOptionPane.showMessageDialog(this, "Failed to update TOP record.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            boolean ok = dao.save(p.getPermitNumber(), p.getLastName(), p.getFirstName(),
                p.getMiddleName(), p.getAddress(), p.getLicenseType(), p.getLicenseNumber(),
                p.getLicenseOther(), p.getPlateNo(), p.getFileNo(), p.getMakeAndType(),
                p.getEngineNo(), p.getChassisNo(), p.getRegisteredOwner(), p.getOwnerAddress(),
                p.getPlaceApprehension(), p.getApprehensionDate(), p.getApprehensionTime(),
                p.getConfiscatedItems(), p.getRedemptionOffice(), p.getNotesRemarks(),
                p.getOfficerName(), p.getDepIdNo(), p.getUnitStation(),
                Session.getInstance().getPersonnelId());
            if (ok) {
                JOptionPane.showMessageDialog(this, "TOP record saved successfully. Permit No: " + permitNo);
            } else {
                JOptionPane.showMessageDialog(this, "Failed to save TOP record. Permit number may already exist.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
        clearForm();
    }
}

package tvmis_villegas;

import javax.swing.*;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.images.Images;
import tvmis_villegas.region.LtoOffice;
import tvmis_villegas.ui.UiKit;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.util.ErrorReporter;

/**
 * TVMIS registration screen — exclusive to LTO Region XI (Davao Region).
 *
 * <p>Professional government personnel registration portal with a card-based
 * layout organized into three sections:</p>
 *
 * <ul>
 *   <li><b>Personal Information</b> — Full Name, Email Address, Contact Number,
 *       Province, City / Municipality, Barangay, ZIP Code.</li>
 *   <li><b>Office Information</b> — Employee ID Number, Position / Designation,
 *       Office / Branch, Assigned Province, Assigned City / Municipality,
 *       Region XI.</li>
 *   <li><b>Account Credentials</b> — Username, Password, Confirm Password,
 *       plus account approval status information.</li>
 * </ul>
 *
 * <p>All layout is done with {@link BorderLayout}, {@link GridBagLayout}, and
 * nested {@link JPanel} containers — no absolute positioning. The form sits
 * inside a scrollable pane so it adapts to smaller screens, and the card is
 * horizontally centered on the window.</p>
 *
 * <p>Registration creates the legacy {@code personnel}/{@code users} records
 * and the new {@code employees}/{@code user_accounts} records in one
 * transaction. The new account starts PENDING and cannot sign in until an
 * administrator approves it.</p>
 *
 * @author Dell
 */
public class SignUp extends javax.swing.JFrame {

    private static final long serialVersionUID = 1L;

    private static final java.util.logging.Logger logger =
            java.util.logging.Logger.getLogger(SignUp.class.getName());

    // Field height for all inputs
    private static final int FIELD_HEIGHT = 40;

    // Colors — LTO government palette
    private static final Color NAVY = new Color(11, 27, 43);        // #0B1B2B
    private static final Color NAVY_LIGHT = new Color(22, 78, 154); // #164E9A
    private static final Color LTO_BLUE = new Color(0, 56, 168);    // #0038A8
    private static final Color LTO_GOLD = new Color(252, 209, 22);  // #FCD116
    private static final Color CARD_BG = Color.WHITE;
    private static final Color CARD_BORDER = new Color(226, 232, 240); // #E2E8F0
    private static final Color SECTION_BG = new Color(241, 245, 249);  // #F1F5F9
    private static final Color LABEL_COLOR = new Color(100, 116, 139); // #64748B
    private static final Color TEXT_COLOR = new Color(30, 41, 59);    // #1E293B
    private static final Color MUTED = new Color(148, 163, 184);      // #94A3B8

    // Typography
    private static final Font F_TITLE = UiKit.lato(Font.BOLD, 24f);
    private static final Font F_SUBTITLE = UiKit.lato(Font.PLAIN, 13f);
    private static final Font F_SECTION = UiKit.lato(Font.BOLD, 14f);
    private static final Font F_LABEL = UiKit.lato(Font.BOLD, 12f);
    private static final Font F_FIELD = UiKit.lato(Font.PLAIN, 14f);
    private static final Font F_FOOTNOTE = UiKit.lato(Font.PLAIN, 11f);

    private javax.swing.JTextField txtFullName;
    private javax.swing.JTextField txtEmployeeId;
    private javax.swing.JComboBox<String> cmbPosition;
    private javax.swing.JComboBox<String> cmbOffice;
    private javax.swing.JComboBox<String> cmbProvince;
    private javax.swing.JComboBox<String> cmbCityMunicipality;
    private javax.swing.JComboBox<String> cmbBarangay;
    private javax.swing.JTextField txtZipCode;

    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtContact;
    private javax.swing.JTextField txtUsername;
    private javax.swing.JPasswordField txtPassword;
    private javax.swing.JPasswordField txtConfirmPassword;
    private javax.swing.JTextField txtRegion;

    private javax.swing.JButton btnRegister;
    private javax.swing.JButton btnBack;

    // Read-only display labels in the Office Information section
    private JLabel lblAssignedProvince;
    private JLabel lblAssignedCity;

    // Fallback office/province options shown when the database is unavailable,
    // so the combo boxes are never blank.
    private static final String[] FALLBACK_OFFICES = {
        "LTO Davao City North", "LTO Davao City South", "LTO Digos District Office",
        "LTO Davao de Oro District Office", "LTO Tagum District Office",
        "LTO Panabo District Office", "LTO Samal District Office",
        "LTO Malita District Office", "LTO Mati District Office"
    };
    private static final String[] FALLBACK_PROVINCES = {
        "Davao del Sur", "Davao del Norte", "Davao de Oro",
        "Davao Occidental", "Davao Oriental"
    };

    private final List<LtoOffice> offices = new ArrayList<>();

    /** Creates new form SignUp. */
    public SignUp() {
        initComponents();
        setLocationRelativeTo(null);
        loadOffices();
    }

    /**
     * Loads the authorized offices and the official region name from the
     * database. Nothing in this list is hardcoded in the UI.
     */
    private void loadOffices() {
        try {
            offices.clear();
            offices.addAll(RegionXiService.listOffices());
            cmbOffice.removeAllItems();
            cmbOffice.addItem("");
            for (LtoOffice office : offices) {
                cmbOffice.addItem(office.getOfficeName());
            }
            txtRegion.setText(RegionXiService.regionName());

            // Load provinces into the Province combo box
            cmbProvince.removeAllItems();
            cmbProvince.addItem("");
            List<String> provinces = RegionXiService.listProvinces();
            for (String p : provinces) {
                cmbProvince.addItem(p);
            }

            if (offices.isEmpty()) {
                showMsg("No authorized LTO Region XI offices are configured in the database.",
                        false);
            }
        } catch (SQLException e) {
            // Database unavailable — populate fallback options so the UI is
            // never blank. Start MySQL to load live data from the database.
            cmbOffice.removeAllItems();
            cmbOffice.addItem("");
            for (String f : FALLBACK_OFFICES) {
                cmbOffice.addItem(f);
            }
            txtRegion.setText("REGION XI – DAVAO REGION");

            cmbProvince.removeAllItems();
            cmbProvince.addItem("");
            for (String p : FALLBACK_PROVINCES) {
                cmbProvince.addItem(p);
            }

            showMsg("Database unavailable — showing fallback office/province options.\n"
                    + "Start MySQL to load live data from the database.", false);
        }
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("TVMIS - LTO Region XI Registration");
        setResizable(true);
        setMinimumSize(new Dimension(900, 700));
        setSize(1000, 850);
        setLocationRelativeTo(null);

        // Main pane — solid navy blue background
        JPanel mainPane = new JPanel(new BorderLayout(0, 0));
        mainPane.setBackground(NAVY);
        setContentPane(mainPane);

        // Scrollable area — allows the form to scroll on smaller screens
        JScrollPane scroll = new JScrollPane();
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(NAVY);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        // Right-side scrollbar unit increment for smooth scrolling
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        // Center wrapper — centers the form card horizontally regardless of
        // window width.
        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setBackground(NAVY);

        // Form card — white rounded card, primary focus of the screen
        JPanel formCard = buildFormCard();
        formCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.ipadx = 0;
        gbc.insets = new Insets(40, 20, 40, 20);
        centerWrapper.add(formCard, gbc);

        scroll.setViewportView(centerWrapper);
        mainPane.add(scroll, BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }

    /* ========================================================================
     * Form card builder
     * ======================================================================== */

    /** Builds the white registration card with header, three sections, and footer. */
    private JPanel buildFormCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(CARD_BORDER, 1),
            new EmptyBorder(24, 24, 24, 24)
        ));
        card.setMaximumSize(new Dimension(960, Integer.MAX_VALUE));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        // --- Header ---
        card.add(buildHeaderPanel());
        card.add(Box.createVerticalStrut(20));

        // --- Section 1: Personal Information ---
        card.add(buildSectionCard(
            "Personal Information",
            "Your personal details as they appear on official documents",
            Icons.get(Icons.Kind.USER, 22, LTO_BLUE),
            buildPersonalPanel()
        ));
        card.add(Box.createVerticalStrut(16));

        // --- Section 2: Office Information ---
        card.add(buildSectionCard(
            "Office Information",
            "Your LTO Region XI assignment and designation",
            Icons.get(Icons.Kind.ID_CARD, 22, LTO_BLUE),
            buildOfficePanel()
        ));
        card.add(Box.createVerticalStrut(16));

        // --- Section 3: Account Credentials ---
        card.add(buildSectionCard(
            "Account Credentials",
            "Create your login credentials. All new accounts require administrator approval.",
            Icons.get(Icons.Kind.REGISTER, 22, LTO_BLUE),
            buildCredentialsPanel()
        ));
        card.add(Box.createVerticalStrut(24));

        // --- Footer ---
        card.add(buildFooterPanel());

        return card;
    }

    /* ========================================================================
     * Header
     * ======================================================================== */

    /** Builds the LTO-branded header at the top of the form card. */
    private JPanel buildHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(CARD_BG);
        panel.setBorder(new EmptyBorder(0, 0, 10, 0));

        // TVMIS badge logo
        JLabel badge = new JLabel(Images.badge(72));
        if (badge.getIcon() == null) {
            // Fallback text seal when the badge image is unavailable
            badge = new JLabel("DOTr\nLTO-XI");
            badge.setFont(UiKit.lato(Font.BOLD, 13f));
            badge.setForeground(Color.WHITE);
            badge.setBackground(NAVY);
            badge.setOpaque(true);
            badge.setHorizontalAlignment(SwingConstants.CENTER);
            badge.setPreferredSize(new Dimension(56, 56));
            badge.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(LTO_GOLD, 2),
                new EmptyBorder(4, 4, 4, 4)
            ));
        }
        badge.setHorizontalAlignment(SwingConstants.CENTER);

        // Text block
        JPanel textBlock = new JPanel();
        textBlock.setLayout(new BoxLayout(textBlock, BoxLayout.Y_AXIS));
        textBlock.setBackground(CARD_BG);
        textBlock.setBorder(new EmptyBorder(0, 12, 0, 0));

        JLabel rep = new JLabel("Republic of the Philippines");
        rep.setFont(UiKit.lato(Font.BOLD, 11f));
        rep.setForeground(NAVY);

        JLabel dept = new JLabel("Department of Transportation • Land Transportation Office");
        dept.setFont(UiKit.lato(Font.BOLD, 12f));
        dept.setForeground(TEXT_COLOR);

        JLabel office = new JLabel("Regional Office No. XI — Davao Region");
        office.setFont(UiKit.lato(Font.BOLD, 10f));
        office.setForeground(LABEL_COLOR);

        JLabel topTitle = new JLabel("TVMIS — LTO Region XI Registration");
        topTitle.setFont(UiKit.lato(Font.BOLD, 18f));
        topTitle.setForeground(TEXT_COLOR);

        textBlock.add(rep);
        textBlock.add(Box.createVerticalStrut(1));
        textBlock.add(dept);
        textBlock.add(Box.createVerticalStrut(4));
        textBlock.add(office);
        textBlock.add(Box.createVerticalStrut(8));
        textBlock.add(topTitle);

        panel.add(badge, BorderLayout.WEST);
        panel.add(textBlock, BorderLayout.CENTER);

        // Subtitle line
        JLabel subtitle = new JLabel(
            "<html>Authorized portal for traffic law enforcement, citation recording, "
            + "and official personnel registration.</html>");
        subtitle.setFont(F_SUBTITLE);
        subtitle.setForeground(MUTED);
        subtitle.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel headerWrap = new JPanel(new BorderLayout(0, 0));
        headerWrap.setBackground(CARD_BG);
        headerWrap.add(panel, BorderLayout.NORTH);
        headerWrap.add(subtitle, BorderLayout.SOUTH);

        return headerWrap;
    }

    /* ========================================================================
     * Section cards
     * ======================================================================== */

    /** Builds a section card: navy title bar + white body containing the given panel. */
    private JPanel buildSectionCard(String title, String subtitle, Icon icon, JPanel body) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(CARD_BORDER, 1),
            new EmptyBorder(0, 0, 0, 0)
        ));

        // Title bar
        JPanel titleBar = new JPanel(new BorderLayout(10, 0));
        titleBar.setBackground(NAVY);
        titleBar.setBorder(new EmptyBorder(10, 16, 10, 16));

        if (icon != null) {
            JLabel ic = new JLabel(icon);
            titleBar.add(ic, BorderLayout.WEST);
        }

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setBackground(NAVY);
        text.setBorder(new EmptyBorder(0, 0, 0, 0));

        JLabel t = new JLabel(title);
        t.setFont(F_SECTION);
        t.setForeground(Color.WHITE);

        JLabel s = new JLabel(subtitle);
        s.setFont(F_FOOTNOTE);
        s.setForeground(new Color(174, 194, 216));
        s.setBorder(new EmptyBorder(2, 0, 0, 0));

        text.add(t);
        text.add(s);

        titleBar.add(text, BorderLayout.CENTER);
        card.add(titleBar, BorderLayout.NORTH);

        // Body
        body.setBackground(CARD_BG);
        body.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.add(body, BorderLayout.CENTER);

        return card;
    }

    /* ========================================================================
     * Section 1 — Personal Information
     * ======================================================================== */

    /** Builds the Personal Information section body (two-column grid). */
    private JPanel buildPersonalPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(CARD_BG);

        // Full Name
        txtFullName = textField();
        addField(panel, "Full Name", txtFullName, 0, 0, 2);

        // Email Address
        txtEmail = textField();
        addField(panel, "Email Address", txtEmail, 1, 0, 1);

        // Contact Number
        txtContact = textField();
        addField(panel, "Contact Number", txtContact, 1, 1, 1);

        // Province
        cmbProvince = new javax.swing.JComboBox<>(new String[]{""});
        styleComboForCard(cmbProvince, "Select province");
        cmbProvince.setToolTipText("Select your province");
        cmbProvince.addActionListener(e -> provinceChanged());
        addField(panel, "Province", cmbProvince, 2, 0, 1);

        // City / Municipality
        cmbCityMunicipality = new javax.swing.JComboBox<>(new String[]{""});
        styleComboForCard(cmbCityMunicipality, "Select city / municipality");
        cmbCityMunicipality.setToolTipText("Select your city / municipality");
        cmbCityMunicipality.addActionListener(e -> municipalityChanged());
        addField(panel, "City / Municipality", cmbCityMunicipality, 2, 1, 1);

        // Barangay
        cmbBarangay = new javax.swing.JComboBox<>(new String[]{""});
        styleComboForCard(cmbBarangay, "Select barangay");
        cmbBarangay.setToolTipText("Select your barangay");
        addField(panel, "Barangay", cmbBarangay, 3, 0, 1);

        // ZIP Code
        txtZipCode = textField();
        addField(panel, "ZIP Code", txtZipCode, 3, 1, 1);

        // Column weights
        panel.add(new JLabel(), createGBC(4, 0, 1, 1, 1.0, 0.0));
        panel.add(new JLabel(), createGBC(4, 1, 1, 1, 1.0, 0.0));

        return panel;
    }

    /* ========================================================================
     * Section 2 — Office Information
     * ======================================================================== */

    /** Builds the Office Information section body (two-column grid). */
    private JPanel buildOfficePanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(CARD_BG);

        // Employee ID Number
        txtEmployeeId = textField();
        addField(panel, "Employee ID Number", txtEmployeeId, 0, 0, 1);

        // Position / Designation
        cmbPosition = new javax.swing.JComboBox<>();
        styleComboForCard(cmbPosition, "Select position / designation");
        cmbPosition.addItem("Administrator");
        cmbPosition.addItem("LTO Field Officer");
        cmbPosition.addItem("LTO Traffic Enforcer");
        cmbPosition.setToolTipText("Select your position or designation");
        addField(panel, "Position / Designation", cmbPosition, 0, 1, 1);

        // Office / Branch
        cmbOffice = new javax.swing.JComboBox<>(new String[]{""});
        styleComboForCard(cmbOffice, "Select authorized office");
        cmbOffice.setToolTipText("Only LTO Region XI offices are available");
        cmbOffice.addActionListener(e -> officeChanged());
        addField(panel, "Office / Branch", cmbOffice, 1, 0, 1);

        // Assigned Province (read-only display)
        lblAssignedProvince = new JLabel("—");
        lblAssignedProvince.setFont(F_FIELD);
        lblAssignedProvince.setForeground(TEXT_COLOR);
        addField(panel, "Assigned Province", lblAssignedProvince, 1, 1, 1);

        // Assigned City / Municipality (read-only display)
        lblAssignedCity = new JLabel("—");
        lblAssignedCity.setFont(F_FIELD);
        lblAssignedCity.setForeground(TEXT_COLOR);
        addField(panel, "Assigned City / Municipality", lblAssignedCity, 2, 0, 1);

        // Region XI (read-only display)
        txtRegion = readOnlyField();
        addField(panel, "Region", txtRegion, 2, 1, 1);

        // Column weights
        panel.add(new JLabel(), createGBC(3, 0, 1, 1, 1.0, 0.0));
        panel.add(new JLabel(), createGBC(3, 1, 1, 1, 1.0, 0.0));

        return panel;
    }

    /* ========================================================================
     * Section 3 — Account Credentials
     * ======================================================================== */

    /** Builds the Account Credentials section body (full-width grid). */
    private JPanel buildCredentialsPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(CARD_BG);

        // Username
        txtUsername = textField();
        addField(panel, "Username", txtUsername, 0, 0, 1);

        // Password
        txtPassword = passwordField();
        addField(panel, "Password", txtPassword, 0, 1, 1);

        // Confirm Password
        txtConfirmPassword = passwordField();
        addField(panel, "Confirm Password", txtConfirmPassword, 0, 2, 1);

        // Column weights — three equal columns
        panel.add(new JLabel(), createGBC(1, 0, 1, 1, 1.0, 0.0));
        panel.add(new JLabel(), createGBC(1, 1, 1, 1, 1.0, 0.0));
        panel.add(new JLabel(), createGBC(1, 2, 1, 1, 1.0, 0.0));

        // Approval status footnote (full width)
        JPanel footnotePanel = new JPanel(new BorderLayout(0, 6));
        footnotePanel.setBackground(SECTION_BG);
        footnotePanel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(CARD_BORDER, 1),
            new EmptyBorder(12, 14, 12, 14)
        ));

        Icon infoIcon = Icons.get(Icons.Kind.INFO, 16, new Color(100, 116, 139));
        JLabel infoLabel = new JLabel(infoIcon);
        JLabel footnote = new JLabel(
            "<html><b>Account Approval Required.</b> All new registrations start as "
            + "<b>PENDING</b> and cannot sign in until an LTO Region XI administrator "
            + "approves the account. Approved accounts receive ACTIVE status.</html>");
        footnote.setFont(F_FOOTNOTE);
        footnote.setForeground(LABEL_COLOR);

        footnotePanel.add(infoLabel, BorderLayout.WEST);
        footnotePanel.add(footnote, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(16, 0, 0, 0);
        panel.add(footnotePanel, gbc);

        return panel;
    }

    /* ========================================================================
     * Footer
     * ======================================================================== */

    /** Builds the footer with approval note and action buttons. */
    private JPanel buildFooterPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBackground(CARD_BG);
        panel.setBorder(new EmptyBorder(10, 0, 0, 0));

        // Approval note
        JLabel approvalNote = new JLabel(
            "<html>All registrations are exclusive to <b>LTO Region XI – Davao Region</b> "
            + "and require administrator approval before sign-in.</html>");
        approvalNote.setFont(F_FOOTNOTE);
        approvalNote.setForeground(MUTED);
        panel.add(approvalNote, BorderLayout.WEST);

        // Button row
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setBackground(CARD_BG);

        btnBack = new login.LoginButton("Back to Login");
        btnBack.setFont(UiKit.lato(Font.PLAIN, 12f));
        btnBack.addActionListener(this::btnBackActionPerformed);
        btnRow.add(btnBack);

        btnRegister = new login.LoginButton("Submit Registration");
        btnRegister.addActionListener(this::btnRegisterActionPerformed);
        btnRow.add(btnRegister);

        panel.add(btnRow, BorderLayout.EAST);

        getRootPane().setDefaultButton(btnRegister);
        return panel;
    }

    /* ========================================================================
     * Field helpers
     * ======================================================================== */

    /** Adds a labeled field to a GridBagLayout panel. Label sits above the input. */
    private void addField(JPanel panel, String labelText, JComponent field,
                          int row, int col, int colSpan) {
        // Label
        JLabel label = new JLabel(labelText);
        label.setFont(F_LABEL);
        label.setForeground(LABEL_COLOR);
        label.setBorder(new EmptyBorder(0, 0, 4, 0));

        GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.gridx = col;
        labelGbc.gridy = row * 2;
        labelGbc.gridwidth = colSpan;
        labelGbc.anchor = GridBagConstraints.WEST;
        labelGbc.fill = GridBagConstraints.HORIZONTAL;
        labelGbc.weightx = 1.0;
        labelGbc.insets = new Insets(0, 0, 0, 8);
        panel.add(label, labelGbc);

        // Field wrapper
        JPanel fieldWrap = new JPanel(new BorderLayout(0, 0));
        fieldWrap.setBackground(CARD_BG);

        if (field instanceof JComboBox) {
            JComboBox<?> cb = (JComboBox<?>) field;
            cb.setOpaque(true);
            cb.setBackground(CARD_BG);
            cb.setForeground(TEXT_COLOR);
            cb.setBorder(new CompoundBorder(
                new LineBorder(CARD_BORDER, 1),
                new EmptyBorder(6, 10, 6, 10)
            ));
            cb.setPreferredSize(new Dimension(200, FIELD_HEIGHT));
            cb.setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
        } else if (field instanceof JTextField || field instanceof JPasswordField) {
            field.setPreferredSize(new Dimension(200, FIELD_HEIGHT));
            field.setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
        }

        fieldWrap.add(field, BorderLayout.CENTER);

        GridBagConstraints fieldGbc = new GridBagConstraints();
        fieldGbc.gridx = col;
        fieldGbc.gridy = row * 2 + 1;
        fieldGbc.gridwidth = colSpan;
        fieldGbc.fill = GridBagConstraints.HORIZONTAL;
        fieldGbc.weightx = 1.0;
        fieldGbc.insets = new Insets(0, 0, 14, 8);
        panel.add(fieldWrap, fieldGbc);
    }

    /** Simple combo box styling for the white card — uses default UI so the
     *  dropdown popup opens correctly. Does NOT install the dark-themed custom
     *  UI from {@code login.styleCombo()}. */
    private void styleComboForCard(JComboBox<String> combo, String placeholder) {
        combo.removeAllItems();
        combo.addItem(placeholder);
        combo.setOpaque(true);
        combo.setBackground(CARD_BG);
        combo.setForeground(TEXT_COLOR);
        combo.setFont(F_FIELD);
        combo.setFocusable(true);
        combo.setBorder(new CompoundBorder(
            new LineBorder(CARD_BORDER, 1),
            new EmptyBorder(6, 10, 6, 10)
        ));
    }

    /** Creates GridBagConstraints for a spacer cell. */
    private GridBagConstraints createGBC(int row, int col, int w, int h,
                                         double wx, double wy) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = col;
        gbc.gridy = row;
        gbc.gridwidth = w;
        gbc.gridheight = h;
        gbc.weightx = wx;
        gbc.weighty = wy;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        return gbc;
    }

    /** A borderless text field styled for the white card. */
    private static javax.swing.JTextField textField() {
        javax.swing.JTextField field = new javax.swing.JTextField();
        field.setUI(new BasicTextFieldUI());
        field.setFont(F_FIELD);
        return field;
    }

    /** A read-only field used for DB-derived values. */
    private static javax.swing.JTextField readOnlyField() {
        javax.swing.JTextField field = textField();
        field.setEditable(false);
        field.setFocusable(false);
        field.setForeground(TEXT_COLOR);
        field.setBackground(SECTION_BG);
        return field;
    }

    private static javax.swing.JPasswordField passwordField() {
        javax.swing.JPasswordField field = new javax.swing.JPasswordField();
        field.setUI(new BasicPasswordFieldUI());
        field.setFont(F_FIELD);
        return field;
    }

    /* ========================================================================
     * Cascading address logic
     * ======================================================================== */

    /** Pre-selects province/city from the selected DB office row and loads region. */
    private void officeChanged() {
        String name = selectedItem(cmbOffice);
        LtoOffice office = findOffice(name);
        if (office == null) {
            cmbProvince.setSelectedIndex(0);
            cmbCityMunicipality.setSelectedIndex(0);
            cmbBarangay.setSelectedIndex(0);
            txtZipCode.setText("");
            txtRegion.setText("");
            lblAssignedProvince.setText("—");
            lblAssignedCity.setText("—");
            return;
        }
        // Pre-select province in combo
        for (int i = 0; i < cmbProvince.getItemCount(); i++) {
            if (office.getProvince().equalsIgnoreCase((String) cmbProvince.getItemAt(i))) {
                cmbProvince.setSelectedIndex(i);
                break;
            }
        }
        // Load municipalities for the province and pre-select city
        try {
            int provinceId = RegionXiService.provinceIdByName(office.getProvince());
            List<String> municipalities = RegionXiService.listMunicipalities(provinceId);
            cmbCityMunicipality.removeAllItems();
            cmbCityMunicipality.addItem("");
            for (String m : municipalities) cmbCityMunicipality.addItem(m);
            for (int i = 0; i < cmbCityMunicipality.getItemCount(); i++) {
                if (office.getCityMunicipality().equalsIgnoreCase((String) cmbCityMunicipality.getItemAt(i))) {
                    cmbCityMunicipality.setSelectedIndex(i);
                    break;
                }
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("officeChanged municipalities", ex);
        }
        cmbBarangay.setSelectedIndex(0);
        txtZipCode.setText("");
        txtRegion.setText(office.getRegionName());

        // Update office section read-only displays
        lblAssignedProvince.setText(office.getProvince());
        lblAssignedCity.setText(office.getCityMunicipality());
    }

    /** Loads municipalities when a province is selected. */
    private void provinceChanged() {
        String province = selectedItem(cmbProvince);
        if (province.isEmpty()) {
            cmbCityMunicipality.removeAllItems();
            cmbCityMunicipality.addItem("");
            cmbBarangay.removeAllItems();
            cmbBarangay.addItem("");
            txtZipCode.setText("");
            return;
        }
        try {
            int provinceId = RegionXiService.provinceIdByName(province);
            List<String> municipalities = RegionXiService.listMunicipalities(provinceId);
            cmbCityMunicipality.removeAllItems();
            cmbCityMunicipality.addItem("");
            for (String m : municipalities) cmbCityMunicipality.addItem(m);
            cmbBarangay.removeAllItems();
            cmbBarangay.addItem("");
            txtZipCode.setText("");
        } catch (SQLException ex) {
            ErrorReporter.unexpected("provinceChanged", ex);
        }
    }

    /** Loads barangays when a municipality is selected. */
    private void municipalityChanged() {
        String province = selectedItem(cmbProvince);
        String municipality = selectedItem(cmbCityMunicipality);
        if (province.isEmpty() || municipality.isEmpty()) {
            cmbBarangay.removeAllItems();
            cmbBarangay.addItem("");
            txtZipCode.setText("");
            return;
        }
        try {
            int provinceId = RegionXiService.provinceIdByName(province);
            int municipalityId = RegionXiService.municipalityIdByName(provinceId, municipality);
            List<String> barangays = RegionXiService.listBarangays(municipalityId);
            cmbBarangay.removeAllItems();
            cmbBarangay.addItem("");
            for (String b : barangays) cmbBarangay.addItem(b);
            txtZipCode.setText("");
        } catch (SQLException ex) {
            ErrorReporter.unexpected("municipalityChanged", ex);
        }
    }

    private LtoOffice findOffice(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        for (LtoOffice office : offices) {
            if (office.getOfficeName().equalsIgnoreCase(name.trim())) {
                return office;
            }
        }
        return null;
    }

    private void btnRegisterActionPerformed(ActionEvent evt) {
        String fullName = txtFullName.getText().trim();
        String employeeId = txtEmployeeId.getText().trim();
        String position = (String) cmbPosition.getSelectedItem();
        if (position == null || position.trim().isEmpty()
                || "Select position / designation".equals(position)) {
            showMsg("Please select a Position / Designation.", false);
            return;
        }
        LtoOffice office = findOffice(selectedItem(cmbOffice));
        String email = txtEmail.getText().trim();
        String contact = txtContact.getText().trim();
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        String confirm = new String(txtConfirmPassword.getPassword());

        if (office == null) {
            showMsg("Please select an authorized LTO Region XI Office / Branch.", false);
            return;
        }
        String province = selectedItem(cmbProvince);
        String cityMunicipality = selectedItem(cmbCityMunicipality);
        String barangay = selectedItem(cmbBarangay);
        String zipCode = txtZipCode.getText().trim();
        if (province.isEmpty() || cityMunicipality.isEmpty() || barangay.isEmpty()) {
            showMsg("Please select Province, City / Municipality, and Barangay.", false);
            return;
        }
        if (!password.equals(confirm)) {
            showMsg("Password and Confirm Password do not match.", false);
            return;
        }

        int provinceId, municipalityId, barangayId;
        try {
            provinceId = RegionXiService.provinceIdByName(province);
            municipalityId = RegionXiService.municipalityIdByName(provinceId, cityMunicipality);
            barangayId = RegionXiService.barangayIdByName(municipalityId, barangay);
        } catch (SQLException ex) {
            ErrorReporter.unexpected("SignUp address lookup", ex);
            showMsg("Failed to resolve address IDs from database.", false);
            return;
        }

        RegistrationResult result = RegionXiService.register(fullName, employeeId, position,
                office.getOfficeId(), email, contact, username, password, confirm,
                provinceId, municipalityId, barangayId, zipCode);
        if (!result.isSuccess()) {
            showMsg(result.getMessage(), false);
            return;
        }

        showMsg(result.getMessage(), true);
        clearFields();
    }

    private void btnBackActionPerformed(ActionEvent evt) {
        // If the login screen is already open behind us, reveal it instead of
        // opening a second copy. Only create one when launched standalone.
        for (Window window : Window.getWindows()) {
            if (window instanceof login && window.isVisible()) {
                window.toFront();
                dispose();
                return;
            }
        }
        new login().setVisible(true);
        dispose();
    }

    private static String selectedItem(javax.swing.JComboBox<String> combo) {
        Object value = combo.getSelectedItem();
        return value == null ? "" : value.toString().trim();
    }

    private void showMsg(String msg, boolean success) {
        javax.swing.JOptionPane.showMessageDialog(this, msg,
            success ? "Success" : "Error",
            success ? javax.swing.JOptionPane.INFORMATION_MESSAGE
                    : javax.swing.JOptionPane.ERROR_MESSAGE);
    }

    private void clearFields() {
        txtFullName.setText("");
        txtEmployeeId.setText("");
        cmbPosition.setSelectedIndex(0);
        cmbProvince.setSelectedIndex(0);
        cmbCityMunicipality.setSelectedIndex(0);
        cmbBarangay.setSelectedIndex(0);
        txtZipCode.setText("");
        txtEmail.setText("");
        txtContact.setText("");
        txtUsername.setText("");
        txtPassword.setText("");
        txtConfirmPassword.setText("");
        if (cmbOffice.getItemCount() > 0) {
            cmbOffice.setSelectedIndex(0);
        }
        try {
            txtRegion.setText(RegionXiService.regionName());
        } catch (SQLException e) {
            ErrorReporter.unexpected("regionName()", e);
            txtRegion.setText("");
        }
    }

    /** @param args the command line arguments */
    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        java.awt.EventQueue.invokeLater(() -> new SignUp().setVisible(true));
    }
}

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
import java.sql.Date;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.TopPermitService;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.ui.Icons;

/**
 * Digital T.O.P. panel — citation entry form modeled on the official LTO
 * Digital Temporary Operator's Permit reference design.
 *
 * <ul>
 *   <li>Control bar: Generate T.O.P., Print / Save Record, Clear Preview.</li>
 *   <li>Header: SAMPLE academic badge + T.O.P. title + T.O.P. Reference /
 *       Date Issued read-only fields.</li>
 *   <li>SELECT APPREHENSION RECORD: searchable combo box of saved violations;
 *       selecting one auto-populates Sections 1-3 from the database.</li>
 *   <li>Three sectioned grids: Registered Violator Information; Vehicle
 *       Identification &amp; Technical Details; Traffic Violation Details.</li>
 *   <li>Footer disclaimer + Apprehending Officer / Receiving Driver signature lines.</li>
 *   <li>All writes go through {@link TopPermitService}: one row in
 *       {@code top_permits} plus one row per violation in {@code top_violations}.
 *       No raw SQL in the UI layer.</li>
 * </ul>
 */
public class DigitalTopPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    // ---- Light UiKit theme palette ----
    private static final Color BG = UiKit.GRAY_BG;           // #EFF6FF
    private static final Color CARD = UiKit.OFF_PAPER;       // #FFFFFF
    private static final Color SECTION_BG = new Color(233, 239, 245); // #E9EFF5
    private static final Color BORDER = UiKit.GRAY_LINE;     // #BFDBFE
    private static final Color TEXT_DARK = UiKit.TEXT_DARK;  // #1F2937
    private static final Color TEXT_MUTED = UiKit.TEXT_MUTED;// #475569
    private static final Color PRIMARY = UiKit.NAVY;         // #1E40AF
    private static final Color PRIMARY_HOVER = UiKit.ROYAL_HOVER; // #1E3A8A
    private static final Color SUCCESS = UiKit.GREEN;        // #16A34A
    private static final Color DEMO = new Color(245, 158, 11); // #F59E0B (sample amber)

    // ---- Lato typography ----
    private static final Font FONT_TITLE = UiKit.lato(Font.BOLD, 17f);
    private static final Font FONT_SUB = UiKit.lato(Font.PLAIN, 12f);
    private static final Font FONT_LABEL = UiKit.lato(Font.BOLD, 11f);
    private static final Font FONT_FIELD = UiKit.lato(Font.PLAIN, 13f);
    private static final Font FONT_SMALL = UiKit.lato(Font.PLAIN, 10f);
    private static final Font FONT_SECTION = UiKit.lato(Font.BOLD, 11f);
    private static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 11);

    private TopPermitService dao = ServiceFactory.getTopPermitService();
    private final ViolationService vdao = ServiceFactory.getViolationService();
    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private final VehicleService veDao = ServiceFactory.getVehicleService();

    // ---- Violation catalog (code -> [description, fine]) loaded from DB ----
    private final Map<String, Object[]> violationCatalog = new LinkedHashMap<>();

    // ---- Form fields ----
    private JTextField txtSerial, txtPermitNo, txtTopRef, txtDateIssued;
    private JTextField txtViolatorName, txtLicenseNo, txtLicenseType, txtAddress, txtViolatorId;
    private JTextField txtPlateNo, txtVehicleType, txtOrcrStatus;
    private JTextField txtMakeModel, txtBodyType, txtYearModel, txtChassisNo, txtEngineNo;
    private JTextField txtFuelType, txtClassification, txtFileNo, txtMvFileNo, txtColor, txtRegisteredOwner, txtOwnerAddress;
    private JTextField txtDateTime, txtLocation, txtOfficerName, txtOfficerBadge;
    private JTextField txtConfiscated, txtPaymentReference, txtFineAmount, txtPaymentStatus, txtIssuingOffice;
    private JComboBox<String> cmbSelectViolator;
    private JComboBox<String> cmbPaymentStatus;
    private JComboBox<String> cmbSettlementStatus;
    private JTextArea txtDescription;

    private boolean editMode = false;
    private int editingId = -1;

    public DigitalTopPanel() {
        setBackground(BG);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(8, 8, 8, 8));

        // ============ CONTROL BAR ============
        JPanel controlBar = UiKit.buttonRow(
            UiKit.primaryButton("Generate T.O.P.",
                Icons.get(Icons.Kind.DOCUMENT, 16, UiKit.WHITE)),
            UiKit.successButton("Print / Save Record",
                Icons.get(Icons.Kind.PRINT, 16, UiKit.WHITE)),
            UiKit.ghostButton("Clear Preview",
                Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK))
        );
        controlBar.setOpaque(false);
        controlBar.setBorder(new EmptyBorder(0, 0, 10, 0));

        // Rewire buttons with our actions
        for (int i = 0; i < controlBar.getComponentCount(); i++) {
            if (controlBar.getComponent(i) instanceof JButton b) {
                String text = b.getText();
                if ("Generate T.O.P.".equals(text)) {
                    b.addActionListener(e -> generateTop());
                } else if ("Print / Save Record".equals(text)) {
                    b.addActionListener(e -> saveRecord());
                } else if ("Clear Preview".equals(text)) {
                    b.addActionListener(e -> clearPreview());
                }
            }
        }
        add(controlBar, BorderLayout.NORTH);

        // ============ HEADER (SAMPLE badge + T.O.P. title + reference / date) ============
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 10, 0));

        JLabel demoBadge = UiKit.infoChip("SAMPLE  *  ACADEMIC DEMONSTRATION", DEMO);

        JLabel titleBar = new JLabel(
                "<html><span style='color:#1F2937;font-weight:700'>TOR'S PERMIT</span>"
                + " <span style='color:#64748b;font-weight:400;font-size:11px'>TRAFFIC VIOLATION MANAGEMENT INFORMATION SYSTEM</span></html>");
        titleBar.setFont(UiKit.lato(Font.BOLD, 16f));

        JPanel titleWrap = new JPanel(new BorderLayout(8, 0));
        titleWrap.setOpaque(false);
        titleWrap.add(demoBadge, BorderLayout.WEST);
        titleWrap.add(titleBar, BorderLayout.CENTER);

        JPanel refDateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 4));
        refDateRow.setOpaque(false);

        txtTopRef = field("Not generated");
        txtTopRef.setEditable(false);
        txtTopRef.setFont(FONT_MONO);
        txtTopRef.setForeground(TEXT_DARK);

        txtDateIssued = field("\u2014");
        txtDateIssued.setEditable(false);
        txtDateIssued.setFont(FONT_MONO);
        txtDateIssued.setForeground(TEXT_DARK);

        refDateRow.add(labeledCompact("T.O.P. Reference:", txtTopRef));
        refDateRow.add(labeledCompact("Date Issued:", txtDateIssued));

        header.add(titleWrap, BorderLayout.NORTH);
        header.add(refDateRow, BorderLayout.SOUTH);

        // ============ SCROLLABLE CONTENT STACK ============
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        content.add(header);
        content.add(Box.createVerticalStrut(10));

        // ============ SELECT APPREHENSION RECORD ============
        JPanel selectWrap = new JPanel(new BorderLayout(0, 6));
        selectWrap.setOpaque(false);
        selectWrap.setBorder(new EmptyBorder(0, 0, 0, 0));
        JLabel selectLabel = new JLabel("SELECT APPREHENSION RECORD");
        selectLabel.setFont(FONT_SECTION);
        selectLabel.setForeground(PRIMARY);
        selectLabel.setBorder(new EmptyBorder(0, 0, 4, 0));
        selectWrap.add(selectLabel, BorderLayout.NORTH);

        JPanel selectRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        selectRow.setOpaque(false);
        cmbSelectViolator = new JComboBox<>();
        cmbSelectViolator.setPreferredSize(new Dimension(400, 30));
        cmbSelectViolator.setFont(FONT_FIELD);
        JButton btnLoad = UiKit.primaryButton("Load Selected");
        selectRow.add(new JLabel("Saved Record:"));
        selectRow.add(cmbSelectViolator);
        selectRow.add(btnLoad);
        selectWrap.add(selectRow, BorderLayout.CENTER);
        content.add(selectWrap);
        content.add(Box.createVerticalStrut(10));

        loadViolationCombo();
        cmbSelectViolator.addActionListener(e -> loadSelectedApprehension());
        btnLoad.addActionListener(e -> loadSelectedApprehension());

        // Section 1: REGISTERED VIOLATOR INFORMATION
        content.add(UiKit.sectionHeader("REGISTERED VIOLATOR INFORMATION", "Driver and personal details"));
        content.add(Box.createVerticalStrut(4));
        content.add(grid2col(new Object[][] {
            {"Full Name", txtViolatorName = field("e.g., DELA CRUZ, JUAN SANTOS")},
            {"Driver's License Number", txtLicenseNo = field("e.g., N01-23-456789")},
            {"Complete Address", txtAddress = field("e.g., Brgy. Zone 3, Digos City")},
            {"Violator ID", txtViolatorId = field("AUTO")},
        }));
        content.add(Box.createVerticalStrut(10));

        // Section 2: VEHICLE IDENTIFICATION AND TECHNICAL DETAILS
        content.add(UiKit.sectionHeader("VEHICLE IDENTIFICATION AND TECHNICAL DETAILS", "CR-style vehicle information"));
        content.add(Box.createVerticalStrut(4));
        content.add(grid2col(new Object[][] {
            {"Vehicle Type", txtVehicleType = field("MOTORCYCLE")},
            {"Plate Number", txtPlateNo = field("e.g., ABC 1234")},
            {"Make / Brand", txtMakeModel = field("HONDA")},
            {"Model / Series", txtBodyType = field("e.g., BEAT")},
            {"Body Type", txtColor = field("WHITE")},
            {"Color", txtClassification = field("PRIVATE")},
            {"Year Model", txtYearModel = field("2020")},
            {"Engine Number", txtEngineNo = field("e.g., JF12E1234567")},
            {"Chassis Number", txtChassisNo = field("e.g., MD2A11BZ5GW123456")},
            {"MV File Number", txtFileNo = field("LD 77108")},
            {"Fuel Type", txtFuelType = field("GASOLINE")},
            {"Classification", txtClassification = field("PRIVATE")},
        }));
        content.add(Box.createVerticalStrut(10));

        // Section 3: TRAFFIC VIOLATION DETAILS
        content.add(UiKit.sectionHeader("TRAFFIC VIOLATION DETAILS", "Fine, status, and apprehension details"));
        content.add(Box.createVerticalStrut(4));
        content.add(grid2col(new Object[][] {
            {"Violation Type", txtFineAmount = field("Driving Without Valid DL")},
            {"Fine Amount", txtPaymentStatus = field("\u20B9 3,000.00")},
            {"Violation Date", txtIssuingOffice = field("05/27/2022")},
            {"Payment Status", cmbPaymentStatus = new JComboBox<>(new String[]{"UNPAID", "PARTIAL", "PAID"})},
            {"Settlement Status", cmbSettlementStatus = new JComboBox<>(new String[]{"ISSUED", "SETTLED", "ARCHIVED", "CANCELLED", "VOIDED"})},
            {"Apprehending Officer", txtLocation = field("ISULAN")},
            {"Issuing LTO Office", txtOfficerBadge = field("LTO Region XI \u2013 Bansalan DO")},
        }));
        content.add(Box.createVerticalStrut(10));

        // Footer disclaimer
        JPanel disclaimer = new JPanel(new BorderLayout(0, 6));
        disclaimer.setOpaque(false);
        disclaimer.setBorder(new EmptyBorder(8, 0, 0, 0));
        JLabel discText = new JLabel(
                "<html><span style='color:#94A3B8;font-size:10px'>SAMPLE DOCUMENT FOR SYSTEM DEMONSTRATION ONLY. "
                + "This preview does not grant driving privileges, authorize vehicle operation, or replace any "
                + "official permit, receipt, or LTO-issued record.</span></html>");
        discText.setFont(FONT_SMALL);
        disclaimer.add(discText, BorderLayout.WEST);
        content.add(disclaimer);
        content.add(Box.createVerticalStrut(12));

        // Signature lines
        JPanel sigRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 40, 0));
        sigRow.setOpaque(false);
        sigRow.setBorder(new EmptyBorder(0, 0, 4, 0));
        JLabel sigLeft = new JLabel("<html><div style='text-align:center'>"
                + "<div style='border-top:1px solid #94A3B8;width:220px;margin:0 auto;padding-top:2px;'></div>"
                + "<div style='font-size:10px;color:#1F2937;font-weight:600;margin-top:4px'>Apprehending Officer</div>"
                + "</div></html>");
        JLabel sigRight = new JLabel("<html><div style='text-align:center'>"
                + "<div style='border-top:1px solid #94A3B8;width:220px;margin:0 auto;padding-top:2px;'></div>"
                + "<div style='font-size:10px;color:#1F2937;font-weight:600;margin-top:4px'>Receiving / Registered Driver</div>"
                + "</div></html>");
        sigRow.add(sigLeft);
        sigRow.add(sigRight);
        content.add(sigRow);
        content.add(Box.createVerticalStrut(16));

        // Scrollable stack
        JScrollPane scroll = new JScrollPane(content);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        content.setPreferredSize(new Dimension(0, 900));
        add(scroll, BorderLayout.CENTER);
    }

    // ============================================================
    // Helpers
    // ============================================================

    private static JTextField field(String hint) {
        JTextField f = new JTextField(hint);
        f.setFont(FONT_FIELD);
        f.setForeground(TEXT_DARK);
        f.setBackground(UiKit.OFF_PAPER);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(6, 10, 6, 10)));
        f.setCaretColor(PRIMARY);
        final String placeholder = hint;
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                if (placeholder != null && f.getText().equals(placeholder)) {
                    f.setText("");
                    f.setForeground(TEXT_DARK);
                }
                f.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(PRIMARY, 2),
                        new EmptyBorder(5, 9, 5, 9)));
            }
            @Override public void focusLost(FocusEvent e) {
                if (f.getText().trim().isEmpty()) {
                    f.setText(placeholder);
                    f.setForeground(TEXT_MUTED);
                }
                f.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER, 1),
                        new EmptyBorder(6, 10, 6, 10)));
            }
        });
        return f;
    }

    private static JPanel labeledCompact(String labelText, JTextField field) {
        JPanel p = new JPanel(new BorderLayout(2, 2));
        p.setOpaque(false);
        JLabel l = new JLabel(labelText);
        l.setFont(FONT_SMALL);
        l.setForeground(TEXT_MUTED);
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private static JPanel grid2col(Object[][] rows) {
        JPanel grid = new JPanel(new GridLayout(rows.length, 2, 8, 6));
        grid.setOpaque(false);
        for (Object[] row : rows) {
            String label = String.valueOf(row[0]);
            JComponent comp = (JComponent) row[1];
            JPanel cell = new JPanel(new BorderLayout(0, 3));
            cell.setOpaque(true);
            cell.setBackground(new Color(248, 250, 252)); // #F8F5FC light input container
            cell.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(226, 232, 240), 1),
                    new EmptyBorder(8, 10, 8, 10)));
            JLabel l = new JLabel(label);
            l.setFont(FONT_SMALL);
            l.setForeground(TEXT_MUTED);
            cell.add(l, BorderLayout.NORTH);
            cell.add(comp, BorderLayout.CENTER);
            grid.add(cell);
        }
        return grid;
    }

    private void generateTop() {
        String ref = "TOP-" + java.time.LocalDate.now().getYear() + "-"
                + String.format("%06d", 100000 + (int) (Math.random() * 900000));
        txtTopRef.setText(ref);
        txtDateIssued.setText(java.time.LocalDate.now().format(
                java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
        JOptionPane.showMessageDialog(this,
                "T.O.P. Reference generated: " + ref,
                "Generated", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Loads all saved violations into the selection combo box. */
    private void loadViolationCombo() {
        cmbSelectViolator.removeAllItems();
        cmbSelectViolator.addItem("Select an apprehension record...");
        try {
            List<Violation> list = vdao.findAll();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            for (Violation v : list) {
                Violator vlt = violDao.findById(v.getViolatorId());
                Vehicle ve = (v.getVehicleId() > 0) ? veDao.findById(v.getVehicleId()) : null;
                String plate = (ve != null ? ve.getPlateNumber() : "N/A");
                String name = (vlt != null ? vlt.getFullName() : "Unknown");
                String lic = (vlt != null ? vlt.getLicenseNumber() : "N/A");
                String type = v.getDescription();
                cmbSelectViolator.addItem(
                        v.getViolationId() + " | " + name + " | " + lic
                        + " | Plate: " + plate + " | " + type
                        + " | " + sdf.format(v.getViolationDate()));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /** Populates Sections 1-3 from the selected apprehension record. */
    private void loadSelectedApprehension() {
        Object sel = cmbSelectViolator.getSelectedItem();
        if (sel == null || sel.toString().startsWith("Select")) {
            return;
        }
        try {
            int violationId = Integer.parseInt(sel.toString().split("\\|")[0].trim());
            Violation v = vdao.findById(violationId);
            if (v == null) {
                return;
            }

            Violator viol = violDao.findById(v.getViolatorId());
            Vehicle ve = (v.getVehicleId() > 0) ? veDao.findById(v.getVehicleId()) : null;

            // Section 1: Violator info
            if (viol != null) {
                txtViolatorId.setText(String.valueOf(viol.getViolatorId()));
                txtViolatorName.setText(viol.getFullName());
                txtLicenseNo.setText(viol.getLicenseNumber());
                txtAddress.setText(viol.getAddress());
            }

            // Section 2: Vehicle info
            if (ve != null) {
                txtVehicleType.setText(ve.getVehicleType());
                txtPlateNo.setText(ve.getPlateNumber());
                txtMakeModel.setText(ve.getBrand() + " " + ve.getModel());
                txtBodyType.setText(ve.getBodyType());
                txtColor.setText(ve.getColor());
                txtYearModel.setText(ve.getYearModel());
                txtEngineNo.setText(ve.getEngineNo());
                txtChassisNo.setText(ve.getChassisNo());
                txtFileNo.setText(ve.getMvFileNo());
                txtFuelType.setText(ve.getFuelType());
                txtClassification.setText(ve.getClassification());
            }

            // Section 3: Violation details
            txtFineAmount.setText(v.getDescription());
            txtPaymentStatus.setText(String.format("\u20B9 %.2f", v.getFineAmount()));
            SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy");
            txtIssuingOffice.setText(sdf.format(v.getViolationDate()));
            txtLocation.setText(v.getViolationLocation() != null ? v.getViolationLocation() : "");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void saveRecord() {
        if (txtTopRef.getText().trim().isEmpty()
                || txtTopRef.getText().trim().equals("Not generated")) {
            JOptionPane.showMessageDialog(this,
                    "Generate a T.O.P. Reference before saving.",
                    "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String violatorName = txtViolatorName.getText().trim();
        if (violatorName.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Violator name is required.",
                    "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            Date date = Date.valueOf(java.time.LocalDate.now().format(
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            TopPermit p = new TopPermit();
            p.setPermitNumber(txtTopRef.getText().trim());
            p.setLastName(violatorName);
            p.setAddress(txtAddress.getText().trim());
            p.setLicenseType(txtLicenseType != null ? txtLicenseType.getText().trim() : "");
            p.setLicenseNumber(txtLicenseNo.getText().trim());
            p.setPlateNo(txtPlateNo.getText().trim());
            p.setMakeAndType(txtVehicleType.getText().trim());
            p.setPlaceApprehension(txtLocation.getText().trim());
            p.setApprehensionDate(date);
            p.setConfiscatedItems(txtConfiscated != null ? txtConfiscated.getText().trim() : "");
            p.setOfficerName(txtOfficerName.getText().trim());
            p.setDepIdNo(txtOfficerBadge.getText().trim());
            p.setCreatedAt(new Timestamp(System.currentTimeMillis()));
            p.setCreatedBy(Session.getInstance().getPersonnelId());
            // Settlement fields
            p.setPaymentReference(txtPaymentReference != null ? txtPaymentReference.getText().trim() : "");
            p.setPaymentStatus(cmbPaymentStatus != null ? String.valueOf(cmbPaymentStatus.getSelectedItem()) : "UNPAID");
            boolean ok = dao.save(
                    p.getPermitNumber(), p.getLastName(), "", "", p.getAddress(),
                    p.getLicenseType(), p.getLicenseNumber(), "", p.getPlateNo(),
                    "", p.getMakeAndType(), "", "", "", "", p.getPlaceApprehension(),
                    date, null, p.getConfiscatedItems(), "", "", p.getOfficerName(),
                    p.getDepIdNo(), "", "", "", Session.getInstance().getPersonnelId());
            if (ok) {
                TopPermit saved = dao.findByPermitNumber(p.getPermitNumber());
                if (saved != null) {
                    List<String> codes = new ArrayList<>();
                    Object sel = cmbPaymentStatus != null ? cmbPaymentStatus.getSelectedItem() : null;
                    if (sel != null) {
                        String s = String.valueOf(sel);
                        if (!s.isEmpty()) codes.add(s.split(" - ")[0]);
                    }
                    dao.saveViolations(saved.getTopPermitId(), codes);
                }
                JOptionPane.showMessageDialog(this,
                        "T.O.P. record saved: " + p.getPermitNumber(),
                        "Saved", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this,
                        "Failed to save. Permit number may already exist.",
                        "Save Failed", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Save error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearPreview() {
        txtTopRef.setText("Not generated");
        txtDateIssued.setText("\u2014");
        txtViolatorName.setText("");
        txtLicenseNo.setText("");
        txtAddress.setText("");
        txtViolatorId.setText("");
        txtVehicleType.setText("");
        txtPlateNo.setText("");
        txtMakeModel.setText("");
        txtBodyType.setText("");
        txtYearModel.setText("");
        txtChassisNo.setText("");
        txtEngineNo.setText("");
        txtFileNo.setText("");
        txtFuelType.setText("");
        txtClassification.setText("");
        txtColor.setText("");
        if (cmbSelectViolator != null) cmbSelectViolator.setSelectedIndex(0);
        txtLocation.setText("");
        txtOfficerBadge.setText("");
        txtOfficerName.setText("");
        txtConfiscated.setText("");
    }

}

package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ItemEvent;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.RowFilter;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violator;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.ViolationType;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.service.ViolatorService;

import tvmis_villegas.util.ErrorReporter;
public class ViolationsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private ViolatorService violDao = ServiceFactory.getViolatorService();
    private VehicleService vhdao = ServiceFactory.getVehicleService();
    private ViolationTypeService vtdao = ServiceFactory.getViolationTypeService();
    private ViolationService dao = ServiceFactory.getViolationService();

    // Selection state
    private Integer selectedViolatorId = null;
    private Integer selectedVehicleId = null;
    private Integer editingId = null;
    private Integer selectedHistoryViolatorId = null;

    // UI fields
    private JComboBox<String> cmbViolator;
    private JComboBox<String> cmbVehicle;
    private JComboBox<String> cmbViolationType;
    private JTextField txtFineAmount;
    private JTextField txtViolationLocation;
    private JTextField txtViolationDate;
    private JTextArea txtDescription;
    private JComboBox<String> cmbPaymentStatus;

    private JButton btnSave;
    private JButton btnUpdate;
    private JButton btnDelete;
    private JButton btnClear;
    private JButton btnProceedTop;
    private JButton btnViolatorHistory;

    // Repeat offense info banner fields
    private JLabel lblOffenseInfo;
    private JLabel lblOffenseSubRef;
    private JLabel lblOffenseBadgeRef;
    private JPanel offenseBanner;

    // Enforcer "my issued" filter
    private boolean showMyIssuedOnly = false;
    private JCheckBox chkMyIssued;

    // Stat cards
    private JLabel statTotalVal;
    private JLabel statPendingVal;
    private JLabel statPaidVal;
    private JLabel statCollectedVal;

    // Table
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField txtSearch;

    public ViolationsPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(16, 16));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        // Header: title
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setBackground(UiKit.SLATE_100);
        JLabel title = new JLabel("Traffic Apprehension Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.SLATE_900);
        JLabel subtitle = new JLabel("Record and manage traffic violation citations");
        subtitle.setFont(UiKit.F_PAGE_SUB);
        subtitle.setForeground(UiKit.SLATE_500);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // Scrollable content — sections stack vertically
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UiKit.SLATE_100);

        content.add(buildStatCards());
        content.add(Box.createVerticalStrut(16));
        content.add(buildViolatorVehicleSection());
        content.add(Box.createVerticalStrut(16));
        content.add(buildViolationSection());
        content.add(Box.createVerticalStrut(16));
        content.add(buildActionsSection());
        content.add(Box.createVerticalStrut(16));
        content.add(buildRecordsSection());

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        // Initial load
        loadViolators();
        loadVehicles();
        loadViolationTypes();
        loadTable();
        loadStats();
    }

    /* ===================== Stat Cards ===================== */
    private JPanel buildStatCards() {
        JPanel row = new JPanel(new java.awt.GridLayout(1, 4, 12, 0));
        row.setOpaque(false);

        Object[] c1 = UiKit.statCardWithValue("Total Violations", "0", UiKit.LTO_BLUE);
        statTotalVal = (JLabel) c1[1];
        row.add((JPanel) c1[0]);

        Object[] c2 = UiKit.statCardWithValue("Unpaid", "0", UiKit.LTO_RED);
        statPendingVal = (JLabel) c2[1];
        row.add((JPanel) c2[0]);

        Object[] c3 = UiKit.statCardWithValue("Paid", "0", UiKit.EMERALD_700);
        statPaidVal = (JLabel) c3[1];
        row.add((JPanel) c3[0]);

        Object[] c4 = UiKit.statCardWithValue("Total Fines (₱)", "0.00", UiKit.LTO_GOLD);
        statCollectedVal = (JLabel) c4[1];
        row.add((JPanel) c4[0]);

        return row;
    }

    /* ===================== Section 1: Violator & Vehicle ===================== */
    private JPanel buildViolatorVehicleSection() {
        JPanel section = UiKit.sectionPanel("Violator & Vehicle");
        JPanel body = UiKit.sectionBodyOf(section);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        cmbViolator = new JComboBox<>();
        cmbViolator.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(cmbViolator);

        cmbVehicle = new JComboBox<>();
        cmbVehicle.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(cmbVehicle);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        row.setOpaque(false);
        row.add(UiKit.labeled("Violator", cmbViolator, true));
        row.add(UiKit.labeled("Vehicle", cmbVehicle, true));
        body.add(row);

        JLabel selStatus = new JLabel("Select a violator to begin.");
        selStatus.setFont(UiKit.F_LABEL);
        selStatus.setForeground(UiKit.SLATE_500);
        selStatus.setName("selStatus");
        selStatus.setBorder(new EmptyBorder(10, 0, 0, 0));
        body.add(selStatus);

        cmbViolator.addItemListener((ItemEvent ie) -> {
            if (ie.getStateChange() != ItemEvent.SELECTED) return;
            String item = (String) cmbViolator.getSelectedItem();
            if (item == null || item.isEmpty() || item.equals("(load failed)")) return;
            selectedViolatorId = parseId(item);
            selStatus.setText("Violator #" + selectedViolatorId + " selected — now choose a vehicle.");
            btnSave.setEnabled(false);
            btnUpdate.setEnabled(false);
            btnDelete.setEnabled(false);
            updateOffenseInfo();
        });

        cmbVehicle.addItemListener((ItemEvent ie) -> {
            if (ie.getStateChange() != ItemEvent.SELECTED) return;
            String item = (String) cmbVehicle.getSelectedItem();
            if (item == null || item.isEmpty() || item.equals("(load failed)")) return;
            selectedVehicleId = parseId(item);
            selStatus.setText("Violator #" + (selectedViolatorId != null ? selectedViolatorId : "?")
                    + " | Vehicle #" + selectedVehicleId + " — ready to record violation.");
            if (selectedViolatorId != null) {
                btnSave.setEnabled(true);
            }
        });

        return section;
    }

    /* ===================== Section 2: Violation Details ===================== */
    private JPanel buildViolationSection() {
        JPanel section = UiKit.sectionPanel("Violation Details");
        JPanel body = UiKit.sectionBodyOf(section);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        String[] statuses = {"UNPAID", "PAID"};

        // Row 1: Violation Type + Fine Amount
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        row1.setOpaque(false);
        cmbViolationType = new JComboBox<>();
        cmbViolationType.setPreferredSize(new Dimension(380, 36));
        UiKit.setFieldHeight(cmbViolationType);
        txtFineAmount = UiKit.field("0.00");
        txtFineAmount.setPreferredSize(new Dimension(160, 36));
        row1.add(UiKit.labeled("Violation Type", cmbViolationType, true));
        row1.add(UiKit.labeled("Fine Amount (₱)", txtFineAmount, true));
        body.add(row1);

        // Location (full width row)
        JPanel locRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        locRow.setOpaque(false);
        txtViolationLocation = UiKit.field("e.g. Quimpo Blvd., Davao City");
        txtViolationLocation.setPreferredSize(new Dimension(460, 36));
        locRow.add(UiKit.labeled("Location", txtViolationLocation, true));
        body.add(locRow);

        // Row 3: Date + Payment Status
        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        row3.setOpaque(false);
        txtViolationDate = UiKit.field(LocalDateTime.now().toLocalDate().toString());
        txtViolationDate.setPreferredSize(new Dimension(170, 36));
        cmbPaymentStatus = new JComboBox<>(statuses);
        cmbPaymentStatus.setPreferredSize(new Dimension(160, 36));
        cmbPaymentStatus.setSelectedItem("UNPAID");
        UiKit.setFieldHeight(cmbPaymentStatus);
        row3.add(UiKit.labeled("Date (YYYY-MM-DD)", txtViolationDate, true));
        row3.add(UiKit.labeled("Payment Status", cmbPaymentStatus, true));
        body.add(row3);

        // Description
        JPanel descRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        descRow.setOpaque(false);
        txtDescription = new JTextArea(3, 30);
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setFont(UiKit.F_FIELD);
        txtDescription.setBorder(BorderFactory.createCompoundBorder(
                new javax.swing.border.LineBorder(UiKit.SLATE_200, 1),
                new EmptyBorder(8, 12, 8, 12)));
        JScrollPane descScroll = new JScrollPane(txtDescription);
        descScroll.setPreferredSize(new Dimension(0, 80));
        descRow.add(UiKit.labeled("Description", descScroll));
        body.add(descRow);

        // Repeat offense info banner — prominent colored card showing offense # and tiered fine
        JPanel offenseBanner = new JPanel(new BorderLayout(12, 8));
        offenseBanner.setOpaque(false);
        offenseBanner.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.LineBorder(UiKit.SLATE_200, 1),
            new EmptyBorder(12, 16, 12, 16)));
        lblOffenseInfo = new JLabel("Select a violator and violation type to see repeat offense info.");
        lblOffenseInfo.setFont(UiKit.F_LABEL.deriveFont(Font.BOLD, 13f));
        lblOffenseInfo.setForeground(UiKit.SLATE_700);
        JLabel lblOffenseSub = new JLabel("Fine auto-fills with tiered amount when both are selected.");
        lblOffenseSub.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 11f));
        lblOffenseSub.setForeground(UiKit.SLATE_500);
        JPanel offenseText = new JPanel();
        offenseText.setLayout(new BoxLayout(offenseText, BoxLayout.Y_AXIS));
        offenseText.setOpaque(false);
        offenseText.add(lblOffenseInfo);
        offenseText.add(Box.createVerticalStrut(4));
        offenseText.add(lblOffenseSub);
        offenseBanner.add(offenseText, BorderLayout.CENTER);

        // Badge showing current offense number (filled when data available)
        JLabel lblOffenseBadge = new JLabel("—");
        lblOffenseBadge.setFont(UiKit.F_STAT.deriveFont(Font.BOLD, 20f));
        lblOffenseBadge.setForeground(UiKit.SLATE_500);
        lblOffenseBadge.setHorizontalAlignment(SwingConstants.CENTER);
        lblOffenseBadge.setBorder(new EmptyBorder(8, 16, 8, 16));
        offenseBanner.add(lblOffenseBadge, BorderLayout.EAST);

        body.add(offenseBanner);

        // Store sub-label reference for updates
        lblOffenseSubRef = lblOffenseSub;
        lblOffenseBadgeRef = lblOffenseBadge;

        // Auto-fill fine when type changes — use tiered repeat-offender fine
        cmbViolationType.addItemListener((ItemEvent ie) -> {
            if (ie.getStateChange() != ItemEvent.SELECTED) return;
            String sel = (String) cmbViolationType.getSelectedItem();
            if (sel != null && !sel.equals("(load failed)")) {
                updateOffenseInfo();
            }
        });

        return section;
    }

    /* ===================== Section 3: Actions ===================== */
    private JPanel buildActionsSection() {
        JPanel section = UiKit.sectionPanel("Actions");
        JPanel body = UiKit.sectionBodyOf(section);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // Primary action row
        JPanel primaryRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        primaryRow.setOpaque(false);
        btnSave = UiKit.primaryButton("Save Violation");
        btnSave.setEnabled(false);
        primaryRow.add(btnSave);
        body.add(primaryRow);
        body.add(Box.createVerticalStrut(8));

        // Secondary action row
        JPanel secondaryRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        secondaryRow.setOpaque(false);
        btnUpdate = UiKit.ghostButton("Update Violation");
        btnUpdate.setEnabled(false);
        btnDelete = UiKit.dangerButton("Delete Violation");
        btnDelete.setEnabled(false);
        btnClear = UiKit.ghostButton("Clear Form");
        btnProceedTop = UiKit.primaryButton("Proceed to Digital T.O.P.");
        btnViolatorHistory = UiKit.ghostButton("View Violator History");
        btnViolatorHistory.setEnabled(false);
        secondaryRow.add(btnUpdate);
        secondaryRow.add(btnDelete);
        secondaryRow.add(btnClear);
        secondaryRow.add(btnProceedTop);
        secondaryRow.add(btnViolatorHistory);
        body.add(secondaryRow);

        btnSave.addActionListener(e -> onSave());
        btnUpdate.addActionListener(e -> onUpdate());
        btnDelete.addActionListener(e -> onDelete());
        btnClear.addActionListener(e -> clearForm());
        btnProceedTop.addActionListener(e -> proceedToTop());
        btnViolatorHistory.addActionListener(e -> showViolatorHistory());

        return section;
    }

    /* ===================== Section 4: Records Table ===================== */
    private JPanel buildRecordsSection() {
        JPanel section = UiKit.sectionPanel("Violation Records");
        JPanel body = UiKit.sectionBodyOf(section);
        body.setLayout(new BorderLayout(0, 12));

        // Search row
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        searchRow.setOpaque(false);
        searchRow.add(UiKit.label("Search:"));
        txtSearch = UiKit.field("search violator, plate, type…");
        txtSearch.setPreferredSize(new Dimension(280, 32));
        searchRow.add(txtSearch);

        // Enforcer filter: show only violations issued by the logged-in user
        chkMyIssued = new JCheckBox("Show only my issued violations");
        chkMyIssued.setFont(UiKit.F_LABEL.deriveFont(Font.PLAIN, 12f));
        chkMyIssued.setOpaque(false);
        chkMyIssued.setFocusPainted(false);
        // Enforcers default to seeing their own issued violations
        chkMyIssued.setSelected(Session.getInstance().isEnforcer() || Session.getInstance().isFieldOfficer());
        chkMyIssued.addItemListener(e -> {
            showMyIssuedOnly = chkMyIssued.isSelected();
            loadTable();
        });
        searchRow.add(chkMyIssued);
        body.add(searchRow, BorderLayout.NORTH);

        String[] cols = {"ID", "Violator", "Vehicle", "Type", "Offense", "Fine", "Date", "Location", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        UiKit.styleTable(table);
        table.getColumnModel().getColumn(4).setPreferredWidth(70);
        table.getColumnModel().getColumn(4).setCellRenderer(new OffenseNumberRenderer());
        table.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        body.add(scroll, BorderLayout.CENTER);

        // Row selection -> populate edit form
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();
            if (row < 0) {
                btnViolatorHistory.setEnabled(false);
                return;
            }
            int id;
            try {
                id = Integer.parseInt(model.getValueAt(row, 0).toString());
            } catch (NumberFormatException ex) {
                showMsg("Invalid violation record.", false);
                return;
            }
            loadViolationForEdit(id);

            // Enable violator history button — resolve violator ID from name column
            String violatorName = String.valueOf(model.getValueAt(row, 1));
            Integer vid = resolveViolatorIdByName(violatorName);
            selectedHistoryViolatorId = vid;
            btnViolatorHistory.setEnabled(vid != null);
        });

        // Search filter
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterTable(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterTable(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterTable(); }
        });

        return section;
    }

    /* ===================== Data Loading ===================== */
    private void loadViolators() {
        cmbViolator.removeAllItems();
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                cmbViolator.addItem(v.getViolatorId() + " — " + v.getFullName());
            }
        } catch (Exception ex) {
            cmbViolator.addItem("(load failed)");
        }
    }

    private void loadVehicles() {
        cmbVehicle.removeAllItems();
        try {
            List<Vehicle> list = vhdao.findAll();
            for (Vehicle v : list) {
                cmbVehicle.addItem(v.getVehicleId() + " — " + v.getPlateNumber());
            }
        } catch (Exception ex) {
            cmbVehicle.addItem("(load failed)");
        }
    }

    private void loadViolationTypes() {
        cmbViolationType.removeAllItems();
        try {
            List<ViolationType> list = vtdao.findAll();
            for (ViolationType vt : list) {
                cmbViolationType.addItem(vt.getViolationTypeId() + " — " + vt.getViolationCode()
                        + " (₱" + String.format("%.2f", vt.getFineAmount()) + ")");
            }
            if (vtdao.findAll() != null && !vtdao.findAll().isEmpty()) {
                double fine = vtdao.getFineAmount(vtdao.findAll().get(0).getViolationTypeId());
                txtFineAmount.setText(String.format("%.2f", fine));
            }
        } catch (Exception ex) {
            cmbViolationType.addItem("(load failed)");
        }
    }

    private void loadTable() {
        model.setRowCount(0);
        try {
            int myPersonnelId = Session.getInstance().getPersonnelId();
            List<Violation> list = dao.findAll();
            for (Violation v : list) {
                // Enforcer filter: only show violations issued by the logged-in user
                if (showMyIssuedOnly && v.getPersonnelId() != myPersonnelId) {
                    continue;
                }
                String violatorName = resolveViolatorName(v.getViolatorId());
                String plate = resolvePlate(v.getVehicleId() != null ? v.getVehicleId() : 0);
                String typeCode = resolveTypeCode(v.getViolationTypeId());
                int offenseNumber = v.getOffenseNumber();
                String offenseLabel = offenseNumber == 1 ? "1st"
                    : offenseNumber == 2 ? "2nd"
                    : offenseNumber == 3 ? "3rd"
                    : offenseNumber + "th";
                model.addRow(new Object[]{
                        v.getViolationId(), violatorName, plate, typeCode, offenseLabel,
                        String.format("₱ %.2f", v.getFineAmount()), v.getViolationDate().toString().substring(0, 10),
                        v.getViolationLocation(), v.getPaymentStatus()
                });
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
        loadStats();
    }

    private void filterTable() {
        String q = txtSearch.getText().trim();
        if (q.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
        }
        table.clearSelection();
    }

    private void loadStats() {
        try {
            int myPersonnelId = Session.getInstance().getPersonnelId();
            List<Violation> all = dao.findAll();
            int total = 0;
            int unpaid = 0, paid = 0;
            double collected = 0.0;
            for (Violation v : all) {
                if (showMyIssuedOnly && v.getPersonnelId() != myPersonnelId) {
                    continue;
                }
                total++;
                if ("PAID".equalsIgnoreCase(v.getPaymentStatus())) {
                    paid++;
                    collected += v.getFineAmount();
                } else {
                    unpaid++;
                }
            }
            statTotalVal.setText(String.valueOf(total));
            statPendingVal.setText(String.valueOf(unpaid));
            statPaidVal.setText(String.valueOf(paid));
            statCollectedVal.setText(String.format("₱ %.2f", collected));
        } catch (Exception e) {
            statTotalVal.setText("—");
            statPendingVal.setText("—");
            statPaidVal.setText("—");
            statCollectedVal.setText("—");
        }
    }

    /* ===================== Repeat Offense Info ===================== */

    /**
     * Calculates and displays the offense number and tiered fine for the
     * currently selected violator + violation type combination.
     * Called whenever the user picks a violator or a violation type.
     */
    private void updateOffenseInfo() {
        if (selectedViolatorId == null) {
            lblOffenseInfo.setText("Select a violator to see repeat offense info.");
            lblOffenseInfo.setForeground(UiKit.SLATE_500);
            return;
        }
        String sel = (String) cmbViolationType.getSelectedItem();
        if (sel == null || sel.isEmpty() || sel.equals("(load failed)")) {
            lblOffenseInfo.setText("Select a violation type to see repeat offense info.");
            lblOffenseInfo.setForeground(UiKit.SLATE_500);
            return;
        }

        int violationTypeId = parseViolationTypeId(sel);
        if (violationTypeId <= 0) {
            lblOffenseInfo.setText("Invalid violation type.");
            lblOffenseInfo.setForeground(UiKit.SLATE_500);
            return;
        }

        int priorCount;
        try {
            priorCount = dao.countPriorViolations(selectedViolatorId, violationTypeId);
        } catch (Exception ex) {
            lblOffenseInfo.setText("Could not load prior violations.");
            lblOffenseInfo.setForeground(UiKit.SLATE_500);
            return;
        }

        int offenseNumber = priorCount + 1;
        Double tierFine = dao.getApplicableFine(violationTypeId, offenseNumber);

        String offenseLabel;
        switch (offenseNumber) {
            case 1:  offenseLabel = "First offense"; break;
            case 2:  offenseLabel = "Second offense — REPEAT"; break;
            case 3:  offenseLabel = "Third offense — REPEAT"; break;
            default: offenseLabel = offenseNumber + "th offense — REPEAT"; break;
        }

        String fineText = tierFine != null
            ? String.format("₱ %.2f", tierFine)
            : "—";
        lblOffenseInfo.setText(offenseLabel + "   ·   Tiered fine: " + fineText);

        // Update sub-label with prior count context
        if (priorCount > 0) {
            lblOffenseSubRef.setText(priorCount + " prior violation(s) on record — escalated fine applies.");
            lblOffenseSubRef.setForeground(UiKit.LTO_RED);
            lblOffenseInfo.setForeground(UiKit.LTO_RED);
            lblOffenseBadgeRef.setText(String.valueOf(offenseNumber));
            lblOffenseBadgeRef.setForeground(UiKit.LTO_RED);
            offenseBanner.setBackground(new Color(254, 242, 242)); // light red bg
        } else {
            lblOffenseSubRef.setText("Clean record — standard first-offense fine applies.");
            lblOffenseSubRef.setForeground(UiKit.EMERALD_700);
            lblOffenseInfo.setForeground(UiKit.EMERALD_700);
            lblOffenseBadgeRef.setText(String.valueOf(offenseNumber));
            lblOffenseBadgeRef.setForeground(UiKit.EMERALD_700);
            offenseBanner.setBackground(UiKit.EMERALD_100); // light green bg
        }
        offenseBanner.repaint();

        // Auto-fill the fine amount field with the tiered fine
        if (tierFine != null) {
            txtFineAmount.setText(String.format("%.2f", tierFine));
        }
    }

    /* ===================== Actions ===================== */
    private void onSave() {
        if (selectedViolatorId == null || selectedVehicleId == null) {
            JOptionPane.showMessageDialog(this, "Please select both a violator and a vehicle.", "Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!validateForm()) return;

        try {
            int violatorId = selectedViolatorId;
            Integer vehicleId = selectedVehicleId;
            int personnelId = Session.getInstance().getUserId();
            int violationTypeId = parseViolationTypeId((String) cmbViolationType.getSelectedItem());
            Timestamp violationDate = parseDate(txtViolationDate.getText().trim());
            String location = txtViolationLocation.getText().trim();
            String description = txtDescription.getText().trim();
            double fineAmount = Double.parseDouble(txtFineAmount.getText().trim());

            boolean ok = dao.save(violatorId, vehicleId, personnelId, violationTypeId,
                    violationDate, location, description, fineAmount);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Violation saved successfully.", "Saved",
                        JOptionPane.INFORMATION_MESSAGE);
                clearViolationFields();
                loadTable();
                btnUpdate.setEnabled(false);
                btnDelete.setEnabled(false);
                editingId = null;
            } else {
                JOptionPane.showMessageDialog(this, "Failed to save violation.", "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid input: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onUpdate() {
        if (editingId == null) {
            JOptionPane.showMessageDialog(this, "Select a record from the table to update.", "Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!validateForm()) return;

        try {
            int violatorId = selectedViolatorId != null ? selectedViolatorId : 0;
            Integer vehicleId = selectedVehicleId;
            int personnelId = Session.getInstance().getUserId();
            int violationTypeId = parseViolationTypeId((String) cmbViolationType.getSelectedItem());
            Timestamp violationDate = parseDate(txtViolationDate.getText().trim());
            String location = txtViolationLocation.getText().trim();
            String description = txtDescription.getText().trim();
            double fineAmount = Double.parseDouble(txtFineAmount.getText().trim());

            boolean ok = dao.update(editingId, violatorId, vehicleId, personnelId,
                    violationTypeId, violationDate, location, description, fineAmount);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Violation updated successfully.", "Updated",
                        JOptionPane.INFORMATION_MESSAGE);
                clearForm();
                loadTable();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to update violation.", "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid input: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onDelete() {
        if (editingId == null) {
            JOptionPane.showMessageDialog(this, "Select a record from the table to delete.", "Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete violation #" + editingId + "? This cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                boolean ok = dao.delete(editingId);
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Violation deleted.", "Deleted",
                            JOptionPane.INFORMATION_MESSAGE);
                    clearForm();
                    loadTable();
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to delete violation.", "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Delete failed: " + ex.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadViolationForEdit(int id) {
        try {
            Violation v = dao.findById(id);
            if (v == null) return;
            editingId = id;
            selectedViolatorId = v.getViolatorId();
            selectedVehicleId = v.getVehicleId();

            cmbViolator.setSelectedItem(v.getViolatorId() + " — " + resolveViolatorName(v.getViolatorId()));
            if (v.getVehicleId() != null) {
                cmbVehicle.setSelectedItem(v.getVehicleId() + " — " + resolvePlate(v.getVehicleId()));
            }
            cmbViolationType.setSelectedItem(v.getViolationTypeId() + " — " + resolveTypeCode(v.getViolationTypeId()));
            txtFineAmount.setText(String.format("%.2f", v.getFineAmount()));
            txtViolationDate.setText(v.getViolationDate().toString().substring(0, 10));
            txtViolationLocation.setText(v.getViolationLocation());
            txtDescription.setText(v.getDescription());
            cmbPaymentStatus.setSelectedItem(v.getPaymentStatus());

            btnSave.setEnabled(false);
            btnUpdate.setEnabled(true);
            btnDelete.setEnabled(true);
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private void clearForm() {
        editingId = null;
        selectedViolatorId = null;
        selectedVehicleId = null;
        cmbViolator.setSelectedIndex(0);
        cmbVehicle.setSelectedIndex(0);
        cmbViolationType.setSelectedIndex(0);
        txtFineAmount.setText("");
        txtViolationDate.setText(LocalDateTime.now().toLocalDate().toString());
        txtViolationLocation.setText("");
        txtDescription.setText("");
        cmbPaymentStatus.setSelectedItem("UNPAID");
        table.clearSelection();
        btnSave.setEnabled(false);
        btnUpdate.setEnabled(false);
        btnDelete.setEnabled(false);
    }

    private void clearViolationFields() {
        cmbViolationType.setSelectedIndex(0);
        txtFineAmount.setText("");
        txtViolationDate.setText(LocalDateTime.now().toLocalDate().toString());
        txtViolationLocation.setText("");
        txtDescription.setText("");
        cmbPaymentStatus.setSelectedItem("UNPAID");
    }

    private void proceedToTop() {
        if (selectedViolatorId == null || selectedVehicleId == null) {
            JOptionPane.showMessageDialog(this, "Please select a violator and vehicle first.", "Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String typeSel = (String) cmbViolationType.getSelectedItem();
        String typeCode = typeSel != null ? typeSel.split(" — ")[1].split(" \\(")[0] : "N/A";
        String fine = txtFineAmount.getText();
        String loc = txtViolationLocation.getText();
        String desc = txtDescription.getText();

        StringBuilder msg = new StringBuilder();
        msg.append("Digital T.O.P. will be generated for:\n");
        msg.append("Violator #").append(selectedViolatorId).append("\n");
        msg.append("Vehicle #").append(selectedVehicleId).append("\n");
        msg.append("Violation: ").append(typeCode).append(" (Php ").append(fine).append(")\n");
        msg.append("Location: ").append(loc).append("\n");
        msg.append("Description: ").append(desc);

        JOptionPane.showMessageDialog(this,
                msg.toString(),
                "Proceed to Digital T.O.P.", JOptionPane.INFORMATION_MESSAGE);
    }

    /* ===================== Helpers ===================== */
    private boolean validateForm() {
        if (selectedViolatorId == null) {
            JOptionPane.showMessageDialog(this, "Please select a violator.", "Required",
                    JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (selectedVehicleId == null) {
            JOptionPane.showMessageDialog(this, "Please select a vehicle.", "Required",
                    JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (cmbViolationType.getSelectedItem() == null) {
            JOptionPane.showMessageDialog(this, "Please select a violation type.", "Required",
                    JOptionPane.WARNING_MESSAGE);
            return false;
        }
        try {
            Double.parseDouble(txtFineAmount.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid fine amount.", "Required",
                    JOptionPane.WARNING_MESSAGE);
            return false;
        }
        try {
            parseDate(txtViolationDate.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid date (use YYYY-MM-DD).", "Required",
                    JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    private Integer parseId(String item) {
        if (item == null || item.isEmpty()) return null;
        try {
            return Integer.parseInt(item.split(" — ")[0].trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private int parseViolationTypeId(String item) {
        return parseId(item);
    }

    private Timestamp parseDate(String s) {
        if (s == null || s.isEmpty()) {
            return Timestamp.valueOf(LocalDateTime.now().toLocalDate().atStartOfDay());
        }
        return Timestamp.valueOf(s + " 00:00:00");
    }

    private String resolveViolatorName(int id) {
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                if (v.getViolatorId() == id) return v.getFullName();
            }
        } catch (Exception ignored) {
        }
        return "#" + id;
    }

    private String resolvePlate(int vehicleId) {
        try {
            List<Vehicle> list = vhdao.findAll();
            for (Vehicle v : list) {
                if (v.getVehicleId() == vehicleId) return v.getPlateNumber();
            }
        } catch (Exception ignored) {
        }
        return "—";
    }

    private String resolveTypeCode(int typeId) {
        try {
            List<ViolationType> list = vtdao.findAll();
            for (ViolationType vt : list) {
                if (vt.getViolationTypeId() == typeId) return vt.getViolationCode();
            }
        } catch (Exception ignored) {
        }
        return "—";
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    /* ===================== Violator History Dialog ===================== */

    /**
     * Opens a dialog showing all past violations for the currently selected
     * violator, with offense numbers and tiered fines — useful for spotting
     * repeat offenders at a glance.
     */
    private void showViolatorHistory() {
        if (selectedHistoryViolatorId == null) return;

        // Resolve violator name for the dialog title
        String violatorName = resolveViolatorNameById(selectedHistoryViolatorId);
        String violatorLicense = resolveViolatorLicenseById(selectedHistoryViolatorId);

        JDialog d = new JDialog();
        d.setTitle("Violation History — " + violatorName + " (" + violatorLicense + ")");
        d.setSize(900, 500);
        d.setLocationRelativeTo(this);
        d.setModal(true);
        d.setLayout(new BorderLayout(12, 12));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        // Header info
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        JLabel hTitle = new JLabel("All Violations for " + violatorName);
        hTitle.setFont(UiKit.F_TITLE.deriveFont(Font.BOLD, 18f));
        hTitle.setForeground(UiKit.SLATE_900);
        JLabel hSub = new JLabel("License: " + violatorLicense + "   ·   Violator #" + selectedHistoryViolatorId);
        hSub.setFont(UiKit.F_PAGE_SUB);
        hSub.setForeground(UiKit.SLATE_500);
        header.add(hTitle, BorderLayout.NORTH);
        header.add(hSub, BorderLayout.SOUTH);
        d.add(header, BorderLayout.NORTH);

        // History table
        String[] cols = {"ID", "Violation Type", "Offense", "Fine", "Date", "Location", "Status"};
        DefaultTableModel hmodel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable htable = new JTable(hmodel);
        UiKit.styleTable(htable);
        htable.getColumnModel().getColumn(2).setPreferredWidth(70);
        htable.getColumnModel().getColumn(2).setCellRenderer(new OffenseNumberRenderer());
        htable.getColumnModel().getColumn(6).setCellRenderer(new StatusBadgeRenderer());

        int totalFines = 0;
        int unpaidCount = 0;
        try {
            List<Violation> all = dao.findAll();
            for (Violation v : all) {
                if (v.getViolatorId() != selectedHistoryViolatorId) continue;
                String typeCode = resolveTypeCode(v.getViolationTypeId());
                int offenseNumber = v.getOffenseNumber();
                String offenseLabel = offenseNumber == 1 ? "1st"
                    : offenseNumber == 2 ? "2nd"
                    : offenseNumber == 3 ? "3rd"
                    : offenseNumber + "th";
                double fine = v.getFineAmount();
                totalFines += (int) fine;
                if ("UNPAID".equalsIgnoreCase(v.getPaymentStatus())) unpaidCount++;
                hmodel.addRow(new Object[]{
                    v.getViolationId(), typeCode, offenseLabel,
                    String.format("₱ %.2f", fine),
                    v.getViolationDate().toString().substring(0, 10),
                    v.getViolationLocation(), v.getPaymentStatus()
                });
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }

        // Summary strip
        JPanel summary = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        summary.setOpaque(false);
        JLabel totalLabel = new JLabel("Total violations: " + hmodel.getRowCount());
        JLabel finesLabel = new JLabel("Total fines: ₱ " + String.format("%.2f", totalFines));
        JLabel unpaidLabel = new JLabel("Unpaid: " + unpaidCount);
        totalLabel.setFont(UiKit.F_TABLE.deriveFont(Font.BOLD, 12f));
        finesLabel.setFont(UiKit.F_TABLE.deriveFont(Font.BOLD, 12f));
        finesLabel.setForeground(UiKit.LTO_RED);
        unpaidLabel.setFont(UiKit.F_TABLE.deriveFont(Font.BOLD, 12f));
        unpaidLabel.setForeground(hmodel.getRowCount() > 0 && unpaidCount > 0 ? UiKit.LTO_RED : UiKit.EMERALD_700);
        summary.add(totalLabel);
        summary.add(finesLabel);
        summary.add(unpaidLabel);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(summary, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(htable);
        UiKit.styleScroll(scroll);
        content.add(scroll, BorderLayout.CENTER);
        d.add(content, BorderLayout.CENTER);

        // Close button
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnClose = UiKit.ghostButton("Close");
        btnClose.addActionListener(ev -> d.dispose());
        actions.add(btnClose);
        d.add(actions, BorderLayout.SOUTH);

        d.setVisible(true);
    }

    /**
     * Looks up a violator's ID by their full name.
     */
    private Integer resolveViolatorIdByName(String name) {
        if (name == null || name.isEmpty()) return null;
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                if (name.equals(v.getFullName())) return v.getViolatorId();
            }
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * Looks up a violator's full name by their ID.
     */
    private String resolveViolatorNameById(int id) {
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                if (v.getViolatorId() == id) return v.getFullName();
            }
        } catch (Exception ignored) {}
        return "#" + id;
    }

    /**
     * Looks up a violator's license number by their ID.
     */
    private String resolveViolatorLicenseById(int id) {
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                if (v.getViolatorId() == id) return v.getLicenseNumber();
            }
        } catch (Exception ignored) {}
        return "—";
    }

    /**
     * Table cell renderer that draws status values as pill badges.
     */
    private static class StatusBadgeRenderer extends javax.swing.table.DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            String s = value == null ? "" : value.toString().toUpperCase();
            JLabel badge = UiKit.statusBadge(s);
            badge.setHorizontalAlignment(SwingConstants.CENTER);
            badge.setOpaque(true);
            badge.setBorder(new EmptyBorder(3, 10, 3, 10));
            return badge;
        }
    }

    /**
     * Table cell renderer that draws offense numbers as bold pills —
     * repeat offenses (2nd, 3rd+) are highlighted in red.
     */
    private static class OffenseNumberRenderer extends javax.swing.table.DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(UiKit.F_TABLE.deriveFont(Font.BOLD, 12f));
            label.setBorder(new EmptyBorder(3, 10, 3, 10));
            String text = value == null ? "" : value.toString();
            if (text.startsWith("2") || text.startsWith("3")) {
                label.setForeground(UiKit.LTO_RED);
            } else {
                label.setForeground(UiKit.EMERALD_700);
            }
            if (selected) {
                label.setBackground(new Color(235, 245, 255));
            } else {
                label.setBackground(row % 2 == 0 ? UiKit.WHITE : UiKit.SLATE_50);
            }
            label.setOpaque(true);
            return label;
        }
    }
}

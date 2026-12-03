package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Payment;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.ViolationType;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.Violator;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.PaymentService;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.service.ViolatorService;

public class PaymentsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private JComboBox<String> cmbViolation;
    private JLabel lblFine, lblViolator, lblPlate, lblType, lblLocation;
    private javax.swing.JTextField txtAmount, txtMethod, txtReceipt;
    private JTable table;
    private DefaultTableModel model;
    private PaymentService pdao = ServiceFactory.getPaymentService();
    private ViolationService vdao = ServiceFactory.getViolationService();
    private ViolationTypeService vtdao = ServiceFactory.getViolationTypeService();
    private VehicleService vhdao = ServiceFactory.getVehicleService();
    private ViolatorService violDao = ServiceFactory.getViolatorService();

    // Stat cards
    private JPanel statTotalCard;
    private JPanel statPendingCard;
    private JPanel statPaidCard;
    private JPanel statCollectedCard;
    private JLabel statTotalVal;
    private JLabel statPendingVal;
    private JLabel statPaidVal;
    private JLabel statCollectedVal;

    public PaymentsPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Payments Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // Form card
        JPanel form = UiKit.card();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        cmbViolation = new JComboBox<>();
        loadUnpaidViolations();
        cmbViolation.addActionListener(e -> updateDetails());

        lblViolator = UiKit.label("Violator: -");
        lblPlate = UiKit.label("Plate: -");
        lblType = UiKit.label("Type: -");
        lblLocation = UiKit.label("Location: -");
        lblFine = UiKit.label("Fine: ₱0.00");
        lblFine.setFont(UiKit.F_TITLE);
        lblFine.setForeground(UiKit.GREEN_TEXT);

        txtAmount = UiKit.field("e.g. 1500.00");
        txtMethod = UiKit.field("e.g. Cash / GCash / Bank");
        txtReceipt = UiKit.field("auto-generated if blank");

        JButton btnPay = UiKit.primaryButton("Process Payment");
        JButton btnClear = UiKit.ghostButton("Clear");
        JButton btnPrint = UiKit.ghostButton("Print Receipt");

        // Row 0 — violation picker
        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; form.add(UiKit.label("Select Unpaid Violation:"), gc);
        gc.gridx = 1; gc.gridwidth = 3; gc.weightx = 1; form.add(cmbViolation, gc);

        // Rows 1-2 — read-only details of the selected violation
        gc.gridwidth = 2; gc.gridy = 1; gc.gridx = 0; gc.weightx = 1; form.add(lblViolator, gc);
        gc.gridx = 2; form.add(lblPlate, gc);
        gc.gridy = 2; gc.gridx = 0; form.add(lblType, gc);
        gc.gridx = 2; form.add(lblLocation, gc);

        // Row 3 — fine + amount
        gc.gridwidth = 1; gc.weightx = 0; gc.gridy = 3;
        gc.gridx = 0; form.add(UiKit.label("Fine:"), gc);
        gc.gridx = 1; form.add(lblFine, gc);
        gc.gridx = 2; form.add(UiKit.label("Amount Paid:"), gc);
        gc.gridx = 3; gc.weightx = 1; form.add(txtAmount, gc);

        // Row 4 — method + receipt
        gc.weightx = 0; gc.gridy = 4;
        gc.gridx = 0; form.add(UiKit.label("Method:"), gc);
        gc.gridx = 1; gc.weightx = 1; form.add(txtMethod, gc);
        gc.gridx = 2; gc.weightx = 0; form.add(UiKit.label("Receipt #:"), gc);
        gc.gridx = 3; gc.weightx = 1; form.add(txtReceipt, gc);

        // Row 5 — actions
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnPay);
        actions.add(btnPrint);
        actions.add(btnClear);
        gc.gridx = 0; gc.gridy = 5; gc.gridwidth = 4; gc.weightx = 1;
        gc.fill = GridBagConstraints.NONE; gc.anchor = GridBagConstraints.EAST;
        form.add(actions, gc);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(UiKit.GRAY_BG);

        // Title + stat cards row
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setBackground(UiKit.GRAY_BG);
        header.setBorder(new EmptyBorder(0, 0, 0, 0));
        header.add(title, BorderLayout.NORTH);
        header.add(buildStatCards(), BorderLayout.SOUTH);

        top.add(header, BorderLayout.NORTH);
        top.add(form, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        String[] cols = {"Payment ID", "Violation ID", "Amount Paid", "Method", "Receipt #", "Date"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        add(new JScrollPane(table), BorderLayout.CENTER);

        loadTable();
        loadStats();

        btnPay.addActionListener(e -> processPayment());
        btnClear.addActionListener(e -> clear());
        btnPrint.addActionListener(e -> showMsg("Receipt printing requires a connected printer.", false));
    }


    private void loadUnpaidViolations() {
        cmbViolation.removeAllItems();
        try {
            List<Violation> list = vdao.findUnpaid();
            for (Violation v : list) {
                cmbViolation.addItem(v.getViolationId() + " - " + v.getViolatorId());
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void updateDetails() {
        Object sel = cmbViolation.getSelectedItem();
        if (sel == null) return;
        try {
            int vid = Integer.parseInt(((String) sel).split(" - ")[0]);
            Violation v = vdao.findById(vid);
            if (v == null) return;
            String violator = "", plate = "", type = "";
            try {
                Violator vo = violDao.findById(v.getViolatorId());
                if (vo != null) violator = vo.getFullName();
                if (v.getVehicleId() != null) {
                    Vehicle ve = vhdao.findById(v.getVehicleId());
                    if (ve != null) plate = ve.getPlateNumber();
                }
                ViolationType vt = vtdao.findById(v.getViolationTypeId());
                if (vt != null) type = vt.getDescription();
            } catch (Exception e) {}
            lblViolator.setText("Violator: " + violator);
            lblPlate.setText("Plate: " + plate);
            lblType.setText("Type: " + type);
            lblLocation.setText("Location: " + (v.getViolationLocation() != null ? v.getViolationLocation() : "-"));
            lblFine.setText("Fine: ₱" + String.format("%.2f", v.getFineAmount()));
            txtAmount.setText(String.format("%.2f", v.getFineAmount()));
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Payment> list = pdao.findAll();
        for (Payment p : list) {
            model.addRow(new Object[] {
                p.getPaymentId(), p.getViolationId(),
                String.format("₱%.2f", p.getAmountPaid()),
                p.getPaymentMethod(), p.getReceiptNumber(),
                p.getPaymentDate() != null ? p.getPaymentDate().toString() : "-"
            });
        }
    }

    private void processPayment() {
        Object sel = cmbViolation.getSelectedItem();
        if (sel == null) {
            showMsg("Please select an unpaid violation.", false);
            return;
        }
        int violationId = Integer.parseInt(((String) sel).split(" - ")[0]);

        try {
            double amount = Double.parseDouble(txtAmount.getText().trim());
            String method = txtMethod.getText().trim();
            String receipt = txtReceipt.getText().trim();
            if (receipt.isEmpty()) {
                // Auto-generate receipt number
                receipt = "RCP-" + System.currentTimeMillis();
                txtReceipt.setText(receipt);
            }
            if (method.isEmpty()) method = "Cash";

            if (pdao.processPayment(violationId, amount, method, receipt)) {
                showMsg("Payment processed. Violation marked PAID. Receipt: " + receipt, true);
                clear();
                loadUnpaidViolations();
                loadTable();
                updateDetails();
                loadStats();
            } else {
                showMsg("This violation has already been paid.", false);
            }
        } catch (NumberFormatException e) {
            showMsg("Invalid amount.", false);
        }
    }

    private void clear() {
        txtAmount.setText("");
        txtMethod.setText("Cash");
        txtReceipt.setText("");
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    /* ---------- stat cards ---------- */
    private JPanel buildStatCards() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        row.setOpaque(false);
        Object[] c1 = statCardWithValue("Total Payments", "0", UiKit.NAVY);
        statTotalCard = (JPanel) c1[0];
        statTotalVal = (JLabel) c1[1];
        Object[] c2 = statCardWithValue("Pending", "0", UiKit.RED);
        statPendingCard = (JPanel) c2[0];
        statPendingVal = (JLabel) c2[1];
        Object[] c3 = statCardWithValue("Paid", "0", UiKit.GREEN);
        statPaidCard = (JPanel) c3[0];
        statPaidVal = (JLabel) c3[1];
        Object[] c4 = statCardWithValue("Total Collected (₱)", "0.00", UiKit.AMBER);
        statCollectedCard = (JPanel) c4[0];
        statCollectedVal = (JLabel) c4[1];
        row.add(statTotalCard);
        row.add(statPendingCard);
        row.add(statPaidCard);
        row.add(statCollectedCard);
        return row;
    }

    private JPanel statCard(String labelText, String value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(6, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel val = statValue(value, Color.BLACK);
        JLabel lab = new JLabel(labelText);
        lab.setFont(UiKit.F_LABEL);
        lab.setForeground(UiKit.TEXT_MUTED);

        JLabel accentStrip = new JLabel();
        accentStrip.setOpaque(true);
        accentStrip.setBackground(accent);
        accentStrip.setPreferredSize(new Dimension(4, 36));

        card.add(accentStrip, BorderLayout.WEST);
        card.add(val, BorderLayout.CENTER);
        card.add(lab, BorderLayout.SOUTH);
        return card;
    }

    private Object[] statCardWithValue(String labelText, String value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(6, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel val = statValue(value, Color.BLACK);
        JLabel lab = new JLabel(labelText);
        lab.setFont(UiKit.F_LABEL);
        lab.setForeground(UiKit.TEXT_MUTED);

        JLabel accentStrip = new JLabel();
        accentStrip.setOpaque(true);
        accentStrip.setBackground(accent);
        accentStrip.setPreferredSize(new Dimension(4, 36));

        card.add(accentStrip, BorderLayout.WEST);
        card.add(val, BorderLayout.CENTER);
        card.add(lab, BorderLayout.SOUTH);
        return new Object[]{card, val};
    }

    private JLabel statValue(String value, Color fg) {
        JLabel l = new JLabel(value, SwingConstants.CENTER);
        l.setFont(UiKit.F_TITLE);
        l.setForeground(fg);
        return l;
    }

    private void loadStats() {
        try {
            List<Payment> all = pdao.findAll();
            int total = all.size();
            int paid = pdao.paidCount();
            int pending = pdao.unpaidCount();
            double collected = pdao.totalCollected();

            statTotalVal.setText(String.valueOf(total));
            statPaidVal.setText(String.valueOf(paid));
            statPendingVal.setText(String.valueOf(pending));
            statCollectedVal.setText(String.format("₱ %.2f", collected));
        } catch (Exception e) {
            statTotalVal.setText("—");
            statPaidVal.setText("—");
            statPendingVal.setText("—");
            statCollectedVal.setText("—");
        }
    }
}

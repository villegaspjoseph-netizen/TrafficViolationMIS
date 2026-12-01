package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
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
    private static final Color NAVY = new Color(14, 42, 71);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color GREEN = new Color(16, 185, 129);
    private static final Color WHITE = Color.WHITE;
    private static final Color OFFICIAL_PAPER = Color.WHITE;
    private static final Color GRAY_BG = new Color(240, 243, 248);
    private static final Color GRAY_LINE = new Color(222, 226, 232);
    private static final Color TEXT_DARK = new Color(31, 41, 55);
    private static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);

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

    public PaymentsPanel() {
        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Payments Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // Form card
        JPanel form = card();
        form.setLayout(new GridLayout(4, 4, 8, 8));

        cmbViolation = new JComboBox<>();
        loadUnpaidViolations();
        cmbViolation.addActionListener(e -> updateDetails());

        lblViolator = new JLabel("Violator: -");
        lblViolator.setFont(FONT_BASE);
        lblPlate = new JLabel("Plate: -");
        lblPlate.setFont(FONT_BASE);
        lblType = new JLabel("Type: -");
        lblType.setFont(FONT_BASE);
        lblLocation = new JLabel("Location: -");
        lblLocation.setFont(FONT_BASE);
        lblFine = new JLabel("Fine: ₱0.00");
        lblFine.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblFine.setForeground(new Color(16, 185, 129));

        txtAmount = new JTextField();
        txtAmount.setFont(FONT_BASE);
        txtMethod = new JTextField("Cash");
        txtMethod.setFont(FONT_BASE);
        txtReceipt = new JTextField();
        txtReceipt.setFont(FONT_BASE);

        JButton btnPay = primaryButton("Process Payment");
        JButton btnClear = ghostButton("Clear");
        JButton btnPrint = ghostButton("Print Receipt");

        form.add(new JLabel("Select Unpaid Violation:"));
        form.add(cmbViolation);
        form.add(lblViolator);
        form.add(lblPlate);
        form.add(lblType);
        form.add(lblLocation);
        form.add(lblFine);
        form.add(new JLabel("Amount Paid:"));
        form.add(txtAmount);
        form.add(new JLabel("Method:"));
        form.add(txtMethod);
        form.add(new JLabel("Receipt #:"));
        form.add(txtReceipt);
        form.add(btnPay);
        form.add(btnClear);
        form.add(btnPrint);
        form.add(new JLabel()); form.add(new JLabel());

        add(form, BorderLayout.NORTH);

        String[] cols = {"Payment ID", "Violation ID", "Amount Paid", "Method", "Receipt #", "Date"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        styleTable(table);
        add(new JScrollPane(table), BorderLayout.SOUTH);

        loadTable();

        btnPay.addActionListener(e -> processPayment());
        btnClear.addActionListener(e -> clear());
        btnPrint.addActionListener(e -> showMsg("Receipt printing requires a connected printer.", false));
    }

    private JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(OFFICIAL_PAPER);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GRAY_LINE, 1), new EmptyBorder(14, 14, 14, 14)));
        return p;
    }

    private JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(ROYAL);
        b.setForeground(WHITE);
        b.setFont(FONT_BOLD);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new java.awt.Insets(6, 16, 6, 16));
        return b;
    }

    private JButton ghostButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(WHITE);
        b.setForeground(TEXT_DARK);
        b.setFont(FONT_BASE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(GRAY_LINE, 1));
        b.setMargin(new java.awt.Insets(6, 16, 6, 16));
        return b;
    }

    private void styleTable(JTable table) {
        table.setFont(FONT_BASE);
        table.setRowHeight(30);
        table.getTableHeader().setBackground(NAVY);
        table.getTableHeader().setForeground(WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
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
}

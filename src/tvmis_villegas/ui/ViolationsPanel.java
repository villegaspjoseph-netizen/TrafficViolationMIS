package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.ViolationType;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.service.ViolatorService;

public class ViolationsPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(14, 42, 71);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color WHITE = Color.WHITE;
    private static final Color OFFICIAL_PAPER = Color.WHITE;
    private static final Color GRAY_BG = new Color(240, 243, 248);
    private static final Color GRAY_LINE = new Color(222, 226, 232);
    private static final Color TEXT_DARK = new Color(31, 41, 55);
    private static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);

    private JComboBox<String> cmbViolator, cmbVehicle, cmbViolationType;
    private JTextField txtFine, txtLocation;
    private JTextArea txtDescription;
    private JTable table;
    private DefaultTableModel model;
    private ViolationService dao = ServiceFactory.getViolationService();
    private ViolationTypeService vtdao = ServiceFactory.getViolationTypeService();
    private VehicleService vdao = ServiceFactory.getVehicleService();
    private ViolatorService violDao = ServiceFactory.getViolatorService();
    private int editingId = -1;

    public ViolationsPanel() {
        setBackground(GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Violations Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // Form card
        JPanel form = card();
        form.setLayout(new GridLayout(4, 4, 8, 8));

        cmbViolator = new JComboBox<>();
        loadViolators();
        cmbViolator.addActionListener(e -> loadVehiclesForViolator());

        cmbVehicle = new JComboBox<>();
        cmbViolationType = new JComboBox<>();
        loadViolationTypes();
        cmbViolationType.addActionListener(e -> updateFine());

        txtFine = new JTextField();
        txtFine.setEditable(false);
        txtFine.setFont(FONT_BASE);

        txtLocation = new JTextField();
        txtLocation.setFont(FONT_BASE);

        txtDescription = new JTextArea(3, 30);
        txtDescription.setFont(FONT_BASE);

        JButton btnSave = primaryButton("Record Violation");
        JButton btnClear = ghostButton("Clear");
        JButton btnDel = dangerButton("Void Record");

        form.add(new JLabel("Violator:"));
        form.add(cmbViolator);
        form.add(new JLabel("Vehicle:"));
        form.add(cmbVehicle);
        form.add(new JLabel("Violation Type:"));
        form.add(cmbViolationType);
        form.add(new JLabel("Fine Amount:"));
        form.add(txtFine);
        form.add(new JLabel("Location:"));
        form.add(txtLocation);
        form.add(new JLabel("Description:"));
        form.add(txtDescription);
        form.add(btnSave);
        form.add(btnClear);
        form.add(btnDel);
        form.add(new JLabel()); form.add(new JLabel()); form.add(new JLabel());

        add(form, BorderLayout.NORTH);

        String[] cols = {"ID", "Violator", "Plate", "Type", "Fine", "Location", "Date", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        styleTable(table);
        add(new JScrollPane(table), BorderLayout.SOUTH);

        loadTable();

        btnSave.addActionListener(e -> save());
        btnClear.addActionListener(e -> clear());
        btnDel.addActionListener(e -> voidRecord());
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

    private JButton dangerButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(new Color(239, 68, 68));
        b.setForeground(WHITE);
        b.setFont(FONT_BASE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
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

    private void loadViolators() {
        cmbViolator.removeAllItems();
        try {
            List<Violator> list = violDao.findAll();
            for (Violator v : list) {
                if (v.isActive()) cmbViolator.addItem(v.getViolatorId() + " - " + v.getFullName());
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadVehiclesForViolator() {
        cmbVehicle.removeAllItems();
        cmbVehicle.addItem("None");
        try {
            Object sel = cmbViolator.getSelectedItem();
            if (sel == null) return;
            int vid = Integer.parseInt(((String) sel).split(" - ")[0]);
            List<Vehicle> list = vdao.findAll().stream()
                .filter(v -> v.getViolatorId() == vid && v.isActive())
                .collect(java.util.stream.Collectors.toList());
            for (Vehicle v : list) {
                if (v.isActive()) cmbVehicle.addItem(v.getVehicleId() + " - " + v.getPlateNumber());
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadViolationTypes() {
        cmbViolationType.removeAllItems();
        try {
            List<ViolationType> list = vtdao.findActive();
            for (ViolationType vt : list) {
                cmbViolationType.addItem(vt.getViolationTypeId() + " - " + vt.getDescription() + " (₱" + String.format("%.2f", vt.getFineAmount()) + ")");
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void updateFine() {
        Object sel = cmbViolationType.getSelectedItem();
        if (sel == null) return;
        try {
            int id = Integer.parseInt(((String) sel).split(" - ")[0]);
            double fine = vtdao.getFineAmount(id);
            txtFine.setText(String.format("₱%.2f", fine));
        } catch (Exception e) { txtFine.setText("₱0.00"); }
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Violation> list = dao.findAll();
        for (Violation v : list) {
            String violator = "", plate = "", type = "";
            try {
                Violator vo = violDao.findById(v.getViolatorId());
                if (vo != null) violator = vo.getFullName();
                if (v.getVehicleId() != null) {
                    Vehicle ve = vdao.findById(v.getVehicleId());
                    if (ve != null) plate = ve.getPlateNumber();
                }
                ViolationType vt = vtdao.findById(v.getViolationTypeId());
                if (vt != null) type = vt.getDescription();
            } catch (Exception e) {}
            model.addRow(new Object[] {
                v.getViolationId(), violator, plate, type,
                String.format("₱%.2f", v.getFineAmount()),
                v.getViolationLocation(), v.getViolationDate() != null ? v.getViolationDate().toString() : "-",
                v.getPaymentStatus()
            });
        }
    }

    private void save() {
        Object vSel = cmbViolator.getSelectedItem();
        Object vtSel = cmbViolationType.getSelectedItem();
        if (vSel == null || vtSel == null) {
            showMsg("Please select violator and violation type.", false);
            return;
        }

        int violatorId = Integer.parseInt(((String) vSel).split(" - ")[0]);
        Integer vehicleId = null;
        Object vSel2 = cmbVehicle.getSelectedItem();
        if (vSel2 != null && !((String) vSel2).equals("None")) {
            vehicleId = Integer.parseInt(((String) vSel2).split(" - ")[0]);
        }
        int vtId = Integer.parseInt(((String) vtSel).split(" - ")[0]);
        double fine = vtdao.getFineAmount(vtId);
        String location = txtLocation.getText().trim();
        String desc = txtDescription.getText().trim();

        Violation v = new Violation();
        v.setViolatorId(violatorId);
        v.setVehicleId(vehicleId);
        v.setPersonnelId(tvmis_villegas.model.Session.getInstance().getPersonnelId());
        v.setViolationTypeId(vtId);
        v.setViolationDate(Timestamp.valueOf(LocalDateTime.now()));
        v.setViolationLocation(location);
        v.setDescription(desc);
        v.setFineAmount(fine);
        v.setPaymentStatus("UNPAID");

        int personnelId = tvmis_villegas.model.Session.getInstance().getPersonnelId();
        if (editingId >= 0) {
            boolean ok = dao.update(editingId, violatorId, vehicleId, personnelId, vtId,
                v.getViolationDate(), location, desc, fine);
            if (ok) { showMsg("Violation updated.", true); editingId = -1; clear(); loadTable(); }
            else { showMsg("Update failed.", false); }
        } else {
            boolean ok = dao.save(violatorId, vehicleId, personnelId, vtId,
                Timestamp.valueOf(LocalDateTime.now()), location, desc, fine);
            if (ok) { showMsg("Violation recorded (UNPAID).", true); clear(); loadTable(); }
            else { showMsg("Record failed.", false); }
        }
    }

    private void clear() {
        txtLocation.setText("");
        txtDescription.setText("");
        txtFine.setText("₱0.00");
        editingId = -1;
    }

    private void voidRecord() {
        int row = table.getSelectedRow();
        if (row < 0) { showMsg("Select a violation to void.", false); return; }
        int id = (Integer) model.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this, "Void this violation record?") == JOptionPane.YES_OPTION) {
            try {
                java.sql.Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection();
                java.sql.PreparedStatement ps = conn.prepareStatement("DELETE FROM violations WHERE violation_id = ?");
                ps.setInt(1, id);
                if (ps.executeUpdate() > 0) { showMsg("Violation voided.", true); loadTable(); }
            } catch (Exception e) { e.printStackTrace(); showMsg("Delete failed.", false); }
        }
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}

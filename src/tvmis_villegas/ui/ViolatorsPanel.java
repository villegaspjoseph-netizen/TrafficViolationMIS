package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ViolatorService;

/**
 * Violators Management panel — professionally aligned with ViolationsPanel
 * using the shared UiKit toolkit. Equal card heights, matching spacing,
 * consistent button sizes, and a clean navy/white/gray palette.
 */
public class ViolatorsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private ViolatorService dao = ServiceFactory.getViolatorService();

    // Form fields
    private PlaceholderTextField txtViolatorId;
    private PlaceholderTextField txtName;
    private PlaceholderTextField txtLicense;
    private PlaceholderTextField txtAddress;

    // Buttons
    private JButton btnAdd;
    private JButton btnUpdate;
    private JButton btnDelete;
    private JButton btnClear;

    // Table
    private JTable table;
    private DefaultTableModel model;

    private int editingId = -1;

    public ViolatorsPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ============ TITLE ============
        JLabel title = new JLabel("Violators Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.TEXT_DARK);
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // ============ FORM SECTION ============
        JPanel formSection = UiKit.sectionPanel("Violator Information");
        JPanel form = new JPanel(new GridLayout(2, 5, 10, 10));
        form.setBackground(UiKit.OFF_PAPER);

        txtViolatorId = new PlaceholderTextField("Violator ID (auto)");
        txtViolatorId.setEditable(false);
        txtName = new PlaceholderTextField("Full Name");
        txtLicense = new PlaceholderTextField("Driver's License Number");
        txtAddress = new PlaceholderTextField("Address");

        btnAdd = UiKit.primaryButton("Add");
        btnUpdate = UiKit.primaryButton("Update");
        btnUpdate.setEnabled(false);
        btnDelete = UiKit.dangerButton("Delete");
        btnDelete.setEnabled(false);
        btnClear = UiKit.ghostButton("Clear");

        form.add(txtViolatorId);
        form.add(txtName);
        form.add(txtLicense);
        form.add(txtAddress);
        form.add(btnAdd);
        form.add(btnUpdate);
        form.add(btnDelete);
        form.add(btnClear);
        form.add(new JLabel()); // spacer for grid alignment

        formSection.add(form, BorderLayout.CENTER);
        add(formSection, BorderLayout.NORTH);

        // ============ TABLE SECTION ============
        JPanel tableSection = UiKit.sectionPanel("Violator Records");
        tableSection.setLayout(new BorderLayout(0, 0));

        String[] cols = {"ID", "Full Name", "License No.", "Address", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        UiKit.styleScroll(new JScrollPane(table));
        tableSection.add(new JScrollPane(table), BorderLayout.CENTER);

        add(tableSection, BorderLayout.CENTER);

        loadTable();

        // ============ EVENTS ============
        btnAdd.addActionListener(e -> save());
        btnUpdate.addActionListener(e -> update());
        btnDelete.addActionListener(e -> deactivate());
        btnClear.addActionListener(e -> clear());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();
            if (row < 0) return;
            editingId = (Integer) model.getValueAt(row, 0);
            txtViolatorId.setText(String.valueOf(editingId));
            txtName.setText(String.valueOf(model.getValueAt(row, 1)));
            txtLicense.setText(String.valueOf(model.getValueAt(row, 2)));
            txtAddress.setText(String.valueOf(model.getValueAt(row, 3)));
            btnAdd.setEnabled(false);
            btnUpdate.setEnabled(true);
            btnDelete.setEnabled(true);
        });
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Violator> list = dao.findAll();
        for (Violator v : list) {
            model.addRow(new Object[] {
                v.getViolatorId(), v.getFullName(), v.getLicenseNumber(),
                v.getAddress(), v.isActive() ? "Active" : "Inactive"
            });
        }
    }

    private void save() {
        String name = txtName.getText().trim();
        String license = txtLicense.getText().trim();
        String address = txtAddress.getText().trim();

        if (name.isEmpty() || license.isEmpty()) {
            showMsg("Full Name and Driver's License Number are required.", false);
            return;
        }

        if (dao.licenseExists(license, 0)) {
            showMsg("License number already exists.", false);
            return;
        }

        if (dao.save(name, license, address, "")) {
            showMsg("Violator added.", true);
            clear();
            loadTable();
        } else {
            showMsg("Add failed.", false);
        }
    }

    private void update() {
        if (editingId < 0) {
            showMsg("Select a violator from the table to update.", false);
            return;
        }
        String name = txtName.getText().trim();
        String license = txtLicense.getText().trim();
        String address = txtAddress.getText().trim();

        if (name.isEmpty() || license.isEmpty()) {
            showMsg("Full Name and Driver's License Number are required.", false);
            return;
        }

        if (dao.licenseExists(license, editingId)) {
            showMsg("License number already exists.", false);
            return;
        }

        if (dao.update(editingId, name, license, address, "", true)) {
            showMsg("Violator updated.", true);
            editingId = -1;
            clear();
            loadTable();
        } else {
            showMsg("Update failed.", false);
        }
    }

    private void deactivate() {
        if (editingId < 0) {
            showMsg("Select a violator to deactivate.", false);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Deactivate this violator?") == JOptionPane.YES_OPTION) {
            if (dao.deactivate(editingId)) {
                showMsg("Violator deactivated.", true);
                editingId = -1;
                clear();
                loadTable();
            } else {
                showMsg("Deactivate failed.", false);
            }
        }
    }

    private void clear() {
        txtViolatorId.setText("");
        txtName.setText("");
        txtLicense.setText("");
        txtAddress.setText("");
        editingId = -1;
        btnAdd.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnDelete.setEnabled(false);
        table.clearSelection();
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}

package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.util.ErrorReporter;

/**
 * Panel 1 — Violator Information. Register, search, select, and manage
 * violators. Saving a violator notifies the container so the dependent combos
 * in the Vehicle and Violation panels are refreshed automatically.
 */
public class ViolatorInformationPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ViolatorService dao = ServiceFactory.getViolatorService();
    private final ApprehensionManagementPanel container;

    private PlaceholderTextField txtViolatorId, txtViolatorName, txtLicenseNo, txtViolatorAddress;
    private JComboBox<String> cmbSearchViolator;
    private JTable tblViolators;
    private JButton btnViolatorAdd, btnViolatorUpdate, btnViolatorDelete, btnViolatorClear;
    private int editingViolatorId = -1;

    public ViolatorInformationPanel(ApprehensionManagementPanel container) {
        this.container = container;
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(0, 0, 0, 0));
        buildUI();
        wireEvents();
        loadData();
    }

    private void buildUI() {
        // Outer scrollable wrapper so the panel fits different window sizes
        JPanel wrapper = new JPanel(new BorderLayout(0, 0));
        wrapper.setBackground(UiKit.SLATE_100);

        // ---- Section A card ----
        JPanel card = UiKit.sectionPanel("A. Violator Information", Icons.get(Icons.Kind.ID_CARD, 16, UiKit.LTO_BLUE));
        JPanel body = UiKit.sectionBodyOf(card);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // ---- Search row ----
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchRow.setOpaque(false);
        searchRow.setBorder(new EmptyBorder(0, 0, 10, 0));
        JLabel searchLabel = new JLabel("Search violator:");
        searchLabel.setFont(UiKit.F_LABEL);
        searchLabel.setForeground(UiKit.SLATE_700);
        cmbSearchViolator = new JComboBox<>();
        cmbSearchViolator.setPreferredSize(new Dimension(340, 36));
        UiKit.setFieldHeight(cmbSearchViolator);
        cmbSearchViolator.addActionListener(e -> onSearchViolatorSelected());
        JButton btnRefreshSearch = UiKit.ghostButton("Refresh");
        btnRefreshSearch.addActionListener(e -> loadSearchCombos());
        searchRow.add(searchLabel);
        searchRow.add(cmbSearchViolator);
        searchRow.add(btnRefreshSearch);
        searchRow.add(Box.createHorizontalGlue());
        body.add(searchRow);

        // ---- Form fields grid ----
        txtViolatorId = UiKit.displayField("Auto-generated");
        txtViolatorName = new PlaceholderTextField("e.g. Juan Dela Cruz");
        txtLicenseNo = new PlaceholderTextField("e.g. NCR-1234567890");
        txtViolatorAddress = new PlaceholderTextField("e.g. 123 Main St, Brgy. Central, Quezon City");
        UiKit.setFieldHeight(txtViolatorName);
        UiKit.setFieldHeight(txtLicenseNo);
        UiKit.setFieldHeight(txtViolatorAddress);

        body.add(fieldRow(
            UiKit.labeled("Violator ID *", txtViolatorId, true),
            UiKit.labeled("Full Name *", txtViolatorName, true),
            UiKit.labeled("Driver's License Number *", txtLicenseNo, true),
            UiKit.labeled("Complete Address *", txtViolatorAddress, true)
        ));

        // ---- Prominent action bar ----
        JPanel actionBar = new JPanel(new BorderLayout(0, 0));
        actionBar.setOpaque(false);
        actionBar.setBorder(new EmptyBorder(14, 0, 10, 0));

        JPanel saveRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        saveRow.setOpaque(false);
        btnViolatorAdd = UiKit.primaryButton("SAVE VIOLATOR", Icons.get(Icons.Kind.SAVE, 16, UiKit.WHITE));
        btnViolatorAdd.setFont(UiKit.F_BTN.deriveFont(Font.BOLD, 14f));
        btnViolatorAdd.setPreferredSize(new Dimension(200, 44));
        btnViolatorUpdate = UiKit.ghostButton("Update Violator", Icons.get(Icons.Kind.EDIT, 16, UiKit.TEXT_DARK));
        btnViolatorDelete = UiKit.dangerButton("Delete Violator", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnViolatorClear = UiKit.ghostButton("Clear Form", Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));
        saveRow.add(btnViolatorAdd);
        saveRow.add(btnViolatorUpdate);
        saveRow.add(btnViolatorDelete);
        saveRow.add(btnViolatorClear);
        saveRow.add(Box.createHorizontalGlue());

        actionBar.add(saveRow, BorderLayout.NORTH);
        btnViolatorUpdate.setEnabled(false);
        btnViolatorDelete.setEnabled(Session.getInstance().isAdministrator());
        body.add(actionBar);

        // ---- Violators table ----
        JLabel tableLabel = new JLabel("Registered Violators");
        tableLabel.setFont(UiKit.F_SECTION);
        tableLabel.setForeground(UiKit.SLATE_900);
        tableLabel.setBorder(new EmptyBorder(12, 0, 6, 0));
        body.add(tableLabel);

        String[] cols = {"ID", "Full Name", "License Number", "Address", "Status"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblViolators = new JTable(model);
        UiKit.styleTable(tblViolators);
        tblViolators.getSelectionModel().addListSelectionListener(e -> onTableRowSelected());
        JScrollPane scroll = new JScrollPane(tblViolators);
        UiKit.styleScroll(scroll);
        scroll.setPreferredSize(new Dimension(0, 200));
        body.add(scroll);

        wrapper.add(card, BorderLayout.NORTH);
        add(wrapper, BorderLayout.CENTER);
    }

    private JPanel fieldRow(JComponent... cells) {
        JPanel row = new JPanel(new GridLayout(1, cells.length, 12, 0));
        row.setOpaque(false);
        for (JComponent c : cells) row.add(c);
        return row;
    }

    private void wireEvents() {
        btnViolatorAdd.addActionListener(e -> saveViolator());
        btnViolatorUpdate.addActionListener(e -> updateViolator());
        btnViolatorDelete.addActionListener(e -> deactivateViolator());
        btnViolatorClear.addActionListener(e -> clearViolator());
    }

    /* ===================== Data ===================== */

    private void loadData() {
        loadSearchCombos();
        loadTable();
    }

    private void loadSearchCombos() {
        cmbSearchViolator.removeAllItems();
        cmbSearchViolator.addItem("Select a violator…");
        try {
            List<Violator> list = dao.findAll();
            for (Violator v : list) {
                cmbSearchViolator.addItem(v.getViolatorId() + " | " + v.getFullName()
                        + " | " + v.getLicenseNumber());
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
    }

    private void loadTable() {
        DefaultTableModel model = (DefaultTableModel) tblViolators.getModel();
        model.setRowCount(0);
        try {
            List<Violator> list = dao.findAll();
            for (Violator v : list) {
                model.addRow(new Object[]{
                    v.getViolatorId(),
                    v.getFullName(),
                    v.getLicenseNumber(),
                    v.getAddress(),
                    v.isActive() ? "Active" : "Inactive"
                });
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
    }

    /* ===================== Events ===================== */

    private void onSearchViolatorSelected() {
        Object sel = cmbSearchViolator.getSelectedItem();
        if (sel == null || sel.toString().startsWith("Select")) {
            return;
        }
        try {
            int id = Integer.parseInt(sel.toString().split("\\|")[0].trim());
            Violator v = dao.findById(id);
            if (v != null) {
                editingViolatorId = v.getViolatorId();
                txtViolatorId.setText(String.valueOf(v.getViolatorId()));
                txtViolatorName.setText(v.getFullName());
                txtLicenseNo.setText(v.getLicenseNumber());
                txtViolatorAddress.setText(v.getAddress());
                btnViolatorAdd.setEnabled(false);
                btnViolatorUpdate.setEnabled(true);
                btnViolatorDelete.setEnabled(Session.getInstance().isAdministrator());
            }
        } catch (NumberFormatException ex) { /* ignore */ }
    }

    private void onTableRowSelected() {
        int row = tblViolators.getSelectedRow();
        if (row < 0) return;
        int id;
        try {
            id = Integer.parseInt(String.valueOf(tblViolators.getValueAt(row, 0)));
        } catch (NumberFormatException ex) {
            showMsg("Invalid violator record.", false);
            return;
        }
        try {
            Violator v = dao.findById(id);
            if (v != null) {
                editingViolatorId = v.getViolatorId();
                txtViolatorId.setText(String.valueOf(v.getViolatorId()));
                txtViolatorName.setText(v.getFullName());
                txtLicenseNo.setText(v.getLicenseNumber());
                txtViolatorAddress.setText(v.getAddress());
                btnViolatorAdd.setEnabled(false);
                btnViolatorUpdate.setEnabled(true);
                btnViolatorDelete.setEnabled(Session.getInstance().isAdministrator());
                cmbSearchViolator.setSelectedItem(v.getViolatorId() + " | " + v.getFullName()
                        + " | " + v.getLicenseNumber());
            }
        } catch (Exception ex) { ErrorReporter.unexpected("UI", ex); }
    }

    /* ===================== Operations ===================== */

    private void saveViolator() {
        String name = txtViolatorName.getText().trim();
        String license = txtLicenseNo.getText().trim();
        String address = txtViolatorAddress.getText().trim();

        if (name.isEmpty() || license.isEmpty()) {
            showMsg("Full Name and Driver's License Number are required.", false);
            return;
        }
        if (dao.licenseExists(license, editingViolatorId)) {
            showMsg("License number already exists.", false);
            return;
        }
        if (dao.save(name, license, address, "")) {
            showMsg("Violator saved.", true);
            // Refresh table and search combo, then notify container to refresh dependent combos
            loadData();
            if (container != null) {
                container.refreshViolatorCombos();
            }
            Violator saved = dao.findByLicense(license);
            if (saved != null) {
                editingViolatorId = saved.getViolatorId();
                txtViolatorId.setText(String.valueOf(saved.getViolatorId()));
                selectInSearchCombo(saved.getViolatorId());
                btnViolatorAdd.setEnabled(false);
                btnViolatorUpdate.setEnabled(true);
                btnViolatorDelete.setEnabled(Session.getInstance().isAdministrator());
            }
        } else {
            showMsg("Save failed.", false);
        }
    }

    private void selectInSearchCombo(int id) {
        for (int i = 0; i < cmbSearchViolator.getItemCount(); i++) {
            String item = cmbSearchViolator.getItemAt(i);
            try {
                if (Integer.parseInt(item.split("\\|")[0].trim()) == id) {
                    cmbSearchViolator.setSelectedIndex(i);
                    break;
                }
            } catch (Exception ignored) {}
        }
    }

    private void updateViolator() {
        if (editingViolatorId < 0) {
            showMsg("No violator selected for update.", false);
            return;
        }
        String name = txtViolatorName.getText().trim();
        String license = txtLicenseNo.getText().trim();
        String address = txtViolatorAddress.getText().trim();
        if (name.isEmpty() || license.isEmpty()) {
            showMsg("Full Name and Driver's License Number are required.", false);
            return;
        }
        if (dao.licenseExists(license, editingViolatorId)) {
            showMsg("License number already exists.", false);
            return;
        }
        if (dao.update(editingViolatorId, name, license, address, "", true)) {
            showMsg("Violator updated.", true);
            loadData();
            if (container != null) {
                container.refreshViolatorCombos();
            }
            clearViolator();
        } else {
            showMsg("Update failed.", false);
        }
    }

    private void deactivateViolator() {
        if (editingViolatorId < 0) {
            showMsg("No violator selected to delete.", false);
            return;
        }
        if (!Session.getInstance().isAdministrator()) {
            showMsg("Delete is restricted to Administrator.", false);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Deactivate this violator?") == JOptionPane.YES_OPTION) {
            if (dao.deactivate(editingViolatorId)) {
                showMsg("Violator deactivated.", true);
                loadData();
                if (container != null) {
                    container.refreshViolatorCombos();
                }
                clearViolator();
            } else {
                showMsg("Deactivate failed.", false);
            }
        }
    }

    private void clearViolator() {
        txtViolatorId.setText("");
        txtViolatorName.setText("");
        txtLicenseNo.setText("");
        txtViolatorAddress.setText("");
        editingViolatorId = -1;
        cmbSearchViolator.setSelectedIndex(0);
        tblViolators.clearSelection();
        btnViolatorAdd.setEnabled(true);
        btnViolatorUpdate.setEnabled(false);
        btnViolatorDelete.setEnabled(Session.getInstance().isAdministrator());
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}

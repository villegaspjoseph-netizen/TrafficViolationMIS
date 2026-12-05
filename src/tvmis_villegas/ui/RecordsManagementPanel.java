package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ItemEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.AutoTableLoader;
import tvmis_villegas.util.ErrorReporter;

/**
 * Records Management — Admin-only centralized viewing panel with two tabs:
 * Violator Records and Vehicle Records. Only the selected table is visible at
 * a time. Each tab has its own search bar, refresh, view/update/delete/archive,
 * and empty-state message. Loads real records from MySQL.
 *
 * <p>Agents cannot access this panel (enforced in MainApp.isAllowed()).</p>
 */
public class RecordsManagementPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ViolatorService violDao = ServiceFactory.getViolatorService();
    private final VehicleService vehDao = ServiceFactory.getVehicleService();

    private final boolean isAdmin = Session.getInstance().isAdministrator();

    private JTable table;
    private DefaultTableModel model;
    private JTextField txtSearch;
    private String currentTab = "violator";
    private boolean showArchived = false;

    private AutoTableLoader tableLoader;

    public RecordsManagementPanel() {
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Header with role badge
        JPanel titleBar = new JPanel(new BorderLayout(0, 0));
        titleBar.setOpaque(false);
        titleBar.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel title = new JLabel("RECORDS MANAGEMENT");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.NAVY);
        titleBar.add(title, BorderLayout.WEST);
        JLabel adminBadge = UiKit.infoChip("ADMINISTRATOR ONLY", UiKit.NAVY);
        titleBar.add(adminBadge, BorderLayout.EAST);
        add(titleBar, BorderLayout.NORTH);

        // Tab bar — Violator Records and Vehicle Records only (no Violation Records)
        String[] tabs = {"Violator Records", "Vehicle Records"};
        JComboBox<String> tabSwitcher = new JComboBox<>(tabs);
        tabSwitcher.setFont(UiKit.F_FIELD);
        UiKit.setFieldHeight(tabSwitcher);
        tabSwitcher.addActionListener(e -> {
            currentTab = (tabSwitcher.getSelectedIndex() == 1) ? "vehicle" : "violator";
            showArchived = false;
            chkShowArchived.setSelected(false);
            tableLoader.refresh();
        });

        JPanel tabBar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        tabBar.setBackground(UiKit.GRAY_BG);
        tabBar.setBorder(new EmptyBorder(0, 0, 6, 0));
        tabBar.add(UiKit.label("View:"));
        tabBar.add(tabSwitcher);

        // Archived toggle
        JCheckBox chkShowArchived = new JCheckBox("Show Archived");
        chkShowArchived.setFont(UiKit.F_FIELD);
        chkShowArchived.setBackground(UiKit.GRAY_BG);
        chkShowArchived.addItemListener(e -> {
            showArchived = (e.getStateChange() == ItemEvent.SELECTED);
            tableLoader.refresh();
        });
        tabBar.add(chkShowArchived);
        this.chkShowArchived = chkShowArchived;

        // Search bar
        txtSearch = UiKit.field("Search records...");
        txtSearch.setColumns(28);
        JButton btnSearch = UiKit.primaryButton("Search");
        JButton btnRefresh = UiKit.ghostButton("Refresh");
        btnRefresh.addActionListener(e -> tableLoader.refresh());

        JPanel searchBar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        searchBar.setBackground(UiKit.GRAY_BG);
        searchBar.setBorder(new EmptyBorder(6, 0, 8, 0));
        searchBar.add(UiKit.label("Search:"));
        searchBar.add(txtSearch);
        searchBar.add(btnSearch);
        searchBar.add(btnRefresh);

        btnSearch.addActionListener(e -> searchTable());

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setBackground(UiKit.GRAY_BG);
        top.add(tabBar, BorderLayout.NORTH);
        top.add(searchBar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        String[] cols = violatorCols();
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        add(scroll, BorderLayout.CENTER);

        // ================= AUTO TABLE LOADER =================
        tableLoader = new AutoTableLoader(this, this, table, scroll);
        tableLoader.emptyIcon(Icons.get(Icons.Kind.DOCUMENT, 48, UiKit.SLATE_500))
                .emptyTitle("No records found")
                .emptySubtitle("Add violator or vehicle records to build the registry.")
                .load(() -> {
                    refreshTable();
                    return null;
                })
                .refresh();

        // Bottom action bar
        JButton btnView = UiKit.primaryButton("View Record");
        JButton btnUpdate = UiKit.primaryButton("Update Record");
        btnUpdate.setEnabled(isAdmin);
        JButton btnDelete = UiKit.dangerButton("Delete Record");
        btnDelete.setEnabled(isAdmin);
        JButton btnArchive = UiKit.dangerButton("Archive Record");
        btnArchive.setEnabled(isAdmin);

        table.getSelectionModel().addListSelectionListener(e -> {
            boolean sel = table.getSelectedRow() >= 0 && isAdmin;
            btnUpdate.setEnabled(sel);
            btnDelete.setEnabled(sel);
            btnArchive.setEnabled(sel);
        });

        btnView.addActionListener(e -> viewRecord());
        btnUpdate.addActionListener(e -> updateRecord());
        btnDelete.addActionListener(e -> deleteRecord());
        btnArchive.addActionListener(e -> archiveRecord());

        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actions.setBackground(UiKit.GRAY_BG);
        actions.setBorder(new EmptyBorder(6, 0, 4, 0));
        actions.add(btnView);
        actions.add(btnUpdate);
        actions.add(btnDelete);
        actions.add(btnArchive);
        add(actions, BorderLayout.SOUTH);

        // Table load is handled by tableLoader.refresh() above.
    }

    /* ---------------- table model helpers ---------------- */

    private String[] violatorCols() {
        return new String[]{"Violator ID", "Full Name", "License Number", "Address", "Contact Number", "Status"};
    }

    private String[] vehicleCols() {
        return new String[]{"Vehicle ID", "Plate Number", "Vehicle Type", "Brand / Model", "Color", "Registered Owner", "Related Violator ID", "Status"};
    }

    private void refreshTable() {
        model.setRowCount(0);
        switch (currentTab) {
            case "vehicle" -> loadVehicleRows();
            default -> loadViolatorRows();
        }
        updateColumnHeaders();
    }

    private void searchTable() {
        String kw = txtSearch.getText().trim();
        model.setRowCount(0);
        switch (currentTab) {
            case "vehicle" -> {
                List<Vehicle> list = vehDao.search(kw);
                for (Vehicle v : list) {
                    if (!showArchived && !v.isActive()) continue;
                    model.addRow(vehicleRow(v));
                }
            }
            default -> {
                List<Violator> list = violDao.search(kw);
                for (Violator v : list) {
                    if (!showArchived && !v.isActive()) continue;
                    model.addRow(violatorRow(v));
                }
            }
        }
        if (model.getRowCount() == 0) {
            model.addRow(emptyRow(currentTab));
        }
    }

    private void loadViolatorRows() {
        List<Violator> list = violDao.findAll();
        for (Violator v : list) {
            if (!showArchived && !v.isActive()) continue;
            model.addRow(violatorRow(v));
        }
        if (model.getRowCount() == 0) {
            model.addRow(emptyRow("violator"));
        }
    }

    private void loadVehicleRows() {
        List<Vehicle> list = vehDao.findAll();
        for (Vehicle v : list) {
            if (!showArchived && !v.isActive()) continue;
            model.addRow(vehicleRow(v));
        }
        if (model.getRowCount() == 0) {
            model.addRow(emptyRow("vehicle"));
        }
    }

    private Object[] emptyRow(String tab) {
        int cols = ("vehicle".equals(tab)) ? 8 : 6;
        String[] row = new String[cols];
        row[0] = "No records found";
        return row;
    }

    private Object[] violatorRow(Violator v) {
        return new Object[]{
            v.getViolatorId(), v.getFullName(), v.getLicenseNumber(),
            v.getAddress(), v.getContactNumber(), v.isActive() ? "Active" : "Archived"
        };
    }

    private Object[] vehicleRow(Vehicle v) {
        String owner = "-";
        try {
            Violator vo = violDao.findById(v.getViolatorId());
            if (vo != null) owner = vo.getFullName();
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        return new Object[]{
            v.getVehicleId(), v.getPlateNumber(), v.getVehicleType(),
            v.getBrand() + " / " + v.getModel(), v.getColor(), owner,
            v.getViolatorId(), v.isActive() ? "Active" : "Archived"
        };
    }

    private void updateColumnHeaders() {
        String[] cols = ("vehicle".equals(currentTab)) ? vehicleCols() : violatorCols();
        model.setColumnIdentifiers(cols);
    }

    /* ---------------- record actions ---------------- */

    private int selectedId() {
        int row = table.getSelectedRow();
        if (row < 0) return -1;
        Object id = model.getValueAt(row, 0);
        if (id instanceof String && ((String) id).startsWith("No records")) return -1;
        try { return Integer.parseInt(String.valueOf(id)); } catch (Exception e) { return -1; }
    }

    private void viewRecord() {
        int id = selectedId();
        if (id < 0) { showMsg("Select a record to view.", false); return; }
        StringBuilder detail = new StringBuilder();
        switch (currentTab) {
            case "vehicle" -> {
                Vehicle v = vehDao.findById(id);
                if (v == null) { showMsg("Record not found.", false); return; }
                detail.append("Vehicle ID: ").append(v.getVehicleId()).append("\n")
                    .append("Plate Number: ").append(v.getPlateNumber()).append("\n")
                    .append("Vehicle Type: ").append(v.getVehicleType()).append("\n")
                    .append("Brand: ").append(v.getBrand()).append("\n")
                    .append("Model: ").append(v.getModel()).append("\n")
                    .append("Color: ").append(v.getColor()).append("\n")
                    .append("Body Type: ").append(v.getBodyType()).append("\n")
                    .append("Year Model: ").append(v.getYearModel()).append("\n")
                    .append("Engine No.: ").append(v.getEngineNo()).append("\n")
                    .append("Chassis No.: ").append(v.getChassisNo()).append("\n")
                    .append("MV File No.: ").append(v.getMvFileNo()).append("\n")
                    .append("Fuel Type: ").append(v.getFuelType()).append("\n")
                    .append("Classification: ").append(v.getClassification()).append("\n")
                    .append("Status: ").append(v.isActive() ? "Active" : "Archived");
            }
            default -> {
                Violator v = violDao.findById(id);
                if (v == null) { showMsg("Record not found.", false); return; }
                detail.append("Violator ID: ").append(v.getViolatorId()).append("\n")
                    .append("Full Name: ").append(v.getFullName()).append("\n")
                    .append("License Number: ").append(v.getLicenseNumber()).append("\n")
                    .append("Address: ").append(v.getAddress()).append("\n")
                    .append("Contact Number: ").append(v.getContactNumber()).append("\n")
                    .append("Status: ").append(v.isActive() ? "Active" : "Archived");
            }
        }
        JDialog dlg = new JDialog();
        dlg.setTitle("View Record");
        dlg.setModal(true);
        dlg.setSize(420, 380);
        dlg.setLocationRelativeTo(this);
        JPanel pane = new JPanel(new BorderLayout(8, 8));
        pane.setBorder(new EmptyBorder(14, 14, 14, 14));
        pane.add(new JLabel(detail.toString()), BorderLayout.CENTER);
        JButton ok = UiKit.primaryButton("OK");
        ok.addActionListener(ae -> dlg.dispose());
        JPanel btnBar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));
        btnBar.add(ok);
        pane.add(btnBar, BorderLayout.SOUTH);
        dlg.setContentPane(pane);
        dlg.setVisible(true);
    }

    private void updateRecord() {
        if (!isAdmin) { showMsg("Update is restricted to Administrator.", false); return; }
        int id = selectedId();
        if (id < 0) { showMsg("Select a record to update.", false); return; }
        showMsg("Update is performed via Traffic Apprehension Management.", true);
    }

    private void deleteRecord() {
        if (!isAdmin) { showMsg("Delete is restricted to Administrator.", false); return; }
        int id = selectedId();
        if (id < 0) { showMsg("Select a record to delete.", false); return; }
        int confirm = JOptionPane.showConfirmDialog(this, "Archive this record?", "Confirm Archive", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        boolean ok;
        switch (currentTab) {
            case "vehicle" -> ok = vehDao.deactivate(id);
            default -> ok = violDao.deactivate(id);
        }
        if (ok) { showMsg("Record archived.", true); refreshTable(); }
        else showMsg("Archive failed.", false);
    }

    private void archiveRecord() {
        deleteRecord(); // archive = soft deactivate via same flag
    }

    private void showMsg(String msg, boolean success) {
        JOptionPane.showMessageDialog(this, msg, success ? "Success" : "Error",
            success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    // Field holding reference to the Show Archived checkbox (assigned in constructor)
    private JCheckBox chkShowArchived;
}

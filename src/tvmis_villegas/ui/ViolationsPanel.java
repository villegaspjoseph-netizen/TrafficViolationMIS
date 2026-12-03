package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ItemEvent;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.RowFilter;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
        setBackground(UiKit.GRAY_BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // Header: title + stat cards
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setBackground(UiKit.GRAY_BG);

        JLabel title = new JLabel("Traffic Apprehension Management");
        title.setFont(UiKit.F_TITLE);
        title.setForeground(UiKit.TEXT_DARK);
        header.add(title, BorderLayout.NORTH);
        header.add(buildStatCards(), BorderLayout.SOUTH);

        add(header, BorderLayout.NORTH);

        // Scrollable content
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UiKit.GRAY_BG);

        content.add(buildViolatorVehicleSection());
        content.add(Box.createVerticalStrut(12));
        content.add(buildViolationSection());
        content.add(Box.createVerticalStrut(12));
        content.add(buildActionsSection());
        content.add(Box.createVerticalStrut(12));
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

    /* ===================== Section 1: Violator & Vehicle ===================== */
    private JPanel buildViolatorVehicleSection() {
        JPanel card = UiKit.card();
        card.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 10, 8, 10);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel section = new JLabel("1. Violator & Vehicle");
        section.setFont(UiKit.F_SECTION);
        section.setForeground(UiKit.NAVY);
        g.gridx = 0; g.gridy = 0; g.gridwidth = 4; g.weightx = 1;
        card.add(section, g);

        // Violator
        g.gridwidth = 1; g.weightx = 0;
        g.gridx = 0; g.gridy = 1;
        card.add(UiKit.label("Violator:"), g);
        g.gridx = 1; g.weightx = 1;
        cmbViolator = new JComboBox<>();
        cmbViolator.setPreferredSize(new Dimension(300, 36));
        card.add(cmbViolator, g);

        // Vehicle
        g.gridx = 2; g.weightx = 0;
        card.add(UiKit.label("Vehicle:"), g);
        g.gridx = 3; g.weightx = 1;
        cmbVehicle = new JComboBox<>();
        cmbVehicle.setPreferredSize(new Dimension(300, 36));
        card.add(cmbVehicle, g);

        // Selection status
        g.gridx = 0; g.gridy = 2; g.gridwidth = 4; g.weightx = 1;
        g.anchor = GridBagConstraints.WEST;
        JLabel selStatus = new JLabel("Select a violator to begin.");
        selStatus.setFont(UiKit.F_LABEL);
        selStatus.setForeground(UiKit.TEXT_MUTED);
        selStatus.setName("selStatus");
        card.add(selStatus, g);

        cmbViolator.addItemListener((ItemEvent ie) -> {
            if (ie.getStateChange() != ItemEvent.SELECTED) return;
            String item = (String) cmbViolator.getSelectedItem();
            if (item == null || item.isEmpty() || item.equals("(load failed)")) return;
            selectedViolatorId = parseId(item);
            selStatus.setText("Violator #" + selectedViolatorId + " selected — now choose a vehicle.");
            btnSave.setEnabled(false);
            btnUpdate.setEnabled(false);
            btnDelete.setEnabled(false);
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

        return card;
    }

    /* ===================== Section 2: Violation Details ===================== */
    private JPanel buildViolationSection() {
        JPanel card = UiKit.card();
        card.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 10, 8, 10);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel section = new JLabel("2. Violation Details");
        section.setFont(UiKit.F_SECTION);
        section.setForeground(UiKit.NAVY);
        g.gridx = 0; g.gridy = 0; g.gridwidth = 4; g.weightx = 1;
        card.add(section, g);

        String[] statuses = {"UNPAID", "PAID"};

        // Violation Type
        g.gridwidth = 1; g.weightx = 0;
        g.gridx = 0; g.gridy = 1;
        card.add(UiKit.label("Violation Type:"), g);
        g.gridx = 1; g.weightx = 1;
        cmbViolationType = new JComboBox<>();
        cmbViolationType.setPreferredSize(new Dimension(340, 36));
        card.add(cmbViolationType, g);
        g.gridx = 2; g.weightx = 0;
        card.add(UiKit.label("Fine Amount (₱):"), g);
        g.gridx = 3; g.weightx = 1;
        txtFineAmount = UiKit.field("0.00");
        card.add(txtFineAmount, g);

        // Location
        g.gridx = 0; g.gridy = 2; g.weightx = 0;
        card.add(UiKit.label("Location:"), g);
        g.gridx = 1; g.gridwidth = 3; g.weightx = 1;
        txtViolationLocation = UiKit.field("e.g. Quimpo Blvd., Davao City");
        card.add(txtViolationLocation, g);

        // Date
        g.gridwidth = 1; g.gridx = 0; g.gridy = 3; g.weightx = 0;
        card.add(UiKit.label("Date (YYYY-MM-DD):"), g);
        g.gridx = 1; g.weightx = 1;
        txtViolationDate = UiKit.field(LocalDateTime.now().toLocalDate().toString());
        card.add(txtViolationDate, g);
        g.gridx = 2; g.weightx = 0;
        card.add(UiKit.label("Payment Status:"), g);
        g.gridx = 3; g.weightx = 1;
        cmbPaymentStatus = new JComboBox<>(statuses);
        cmbPaymentStatus.setPreferredSize(new Dimension(140, 36));
        cmbPaymentStatus.setSelectedItem("UNPAID");
        card.add(cmbPaymentStatus, g);

        // Description
        g.gridx = 0; g.gridy = 4; g.weightx = 0;
        card.add(UiKit.label("Description:"), g);
        g.gridx = 1; g.gridwidth = 3; g.weightx = 1;
        txtDescription = new JTextArea(3, 30);
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setFont(UiKit.F_FIELD);
        txtDescription.setBorder(BorderFactory.createCompoundBorder(
                new javax.swing.border.LineBorder(UiKit.GRAY_LINE, 1),
                new EmptyBorder(6, 8, 6, 8)));
        JScrollPane descScroll = new JScrollPane(txtDescription);
        descScroll.setPreferredSize(new Dimension(0, 80));
        card.add(descScroll, g);

        // Auto-fill fine when type changes
        cmbViolationType.addItemListener((ItemEvent ie) -> {
            if (ie.getStateChange() != ItemEvent.SELECTED) return;
            String sel = (String) cmbViolationType.getSelectedItem();
            if (sel != null && !sel.equals("(load failed)")) {
                int id = parseViolationTypeId(sel);
                double fine = vtdao.getFineAmount(id);
                txtFineAmount.setText(String.format("%.2f", fine));
            }
        });

        return card;
    }

    /* ===================== Section 3: Actions ===================== */
    private JPanel buildActionsSection() {
        JPanel card = UiKit.card();
        card.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(10, 10, 10, 10);
        g.anchor = GridBagConstraints.EAST;
        g.fill = GridBagConstraints.NONE;

        JLabel section = new JLabel("3. Actions");
        section.setFont(UiKit.F_SECTION);
        section.setForeground(UiKit.NAVY);
        g.gridx = 0; g.gridy = 0; g.gridwidth = 6; g.weightx = 1;
        g.anchor = GridBagConstraints.WEST;
        card.add(section, g);

        g.gridy = 1; g.gridwidth = 1; g.anchor = GridBagConstraints.EAST;
        btnSave = UiKit.primaryButton("Save Violation");
        btnSave.setEnabled(false);
        card.add(btnSave, g);
        g.gridx = 1;
        btnUpdate = UiKit.ghostButton("Update Violation");
        btnUpdate.setEnabled(false);
        card.add(btnUpdate, g);
        g.gridx = 2;
        btnDelete = UiKit.dangerButton("Delete Violation");
        btnDelete.setEnabled(false);
        card.add(btnDelete, g);
        g.gridx = 3;
        btnClear = UiKit.ghostButton("Clear Form");
        card.add(btnClear, g);
        g.gridx = 4;
        btnProceedTop = UiKit.primaryButton("Proceed to Digital T.O.P.");
        card.add(btnProceedTop, g);

        btnSave.addActionListener(e -> onSave());
        btnUpdate.addActionListener(e -> onUpdate());
        btnDelete.addActionListener(e -> onDelete());
        btnClear.addActionListener(e -> clearForm());
        btnProceedTop.addActionListener(e -> proceedToTop());

        return card;
    }

    /* ===================== Section 4: Records Table ===================== */
    private JPanel buildRecordsSection() {
        JPanel card = UiKit.card();
        card.setLayout(new BorderLayout(0, 8));

        // Header row: section title + search
        JPanel headerRow = new JPanel(new BorderLayout(0, 0));
        headerRow.setBackground(UiKit.GRAY_BG);
        JLabel section = new JLabel("4. Violation Records");
        section.setFont(UiKit.F_SECTION);
        section.setForeground(UiKit.NAVY);
        headerRow.add(section, BorderLayout.WEST);

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        searchRow.setBackground(UiKit.GRAY_BG);
        searchRow.add(UiKit.label("Search:"));
        txtSearch = UiKit.field("search violator, plate, type…");
        txtSearch.setPreferredSize(new Dimension(260, 32));
        searchRow.add(txtSearch);
        headerRow.add(searchRow, BorderLayout.EAST);
        card.add(headerRow, BorderLayout.NORTH);

        String[] cols = {"ID", "Violator", "Vehicle", "Type", "Fine", "Date", "Location", "Status"};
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
        card.add(new JScrollPane(table), BorderLayout.CENTER);

        // Row selection -> populate edit form
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();
            if (row < 0) return;
            int id = Integer.parseInt(model.getValueAt(row, 0).toString());
            loadViolationForEdit(id);
        });

        // Search filter
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterTable(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterTable(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterTable(); }
        });

        return card;
    }

    /* ===================== Stat Cards ===================== */
    private JPanel buildStatCards() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        row.setOpaque(false);

        Object[] c1 = statCardWithValue("Total Violations", "0", UiKit.NAVY);
        statTotalVal = (JLabel) c1[1];
        row.add((JPanel) c1[0]);

        Object[] c2 = statCardWithValue("Unpaid", "0", UiKit.RED);
        statPendingVal = (JLabel) c2[1];
        row.add((JPanel) c2[0]);

        Object[] c3 = statCardWithValue("Paid", "0", UiKit.GREEN);
        statPaidVal = (JLabel) c3[1];
        row.add((JPanel) c3[0]);

        Object[] c4 = statCardWithValue("Total Fines (₱)", "0.00", UiKit.AMBER);
        statCollectedVal = (JLabel) c4[1];
        row.add((JPanel) c4[0]);

        return row;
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
            List<Violation> list = dao.findAll();
            for (Violation v : list) {
                String violatorName = resolveViolatorName(v.getViolatorId());
                String plate = resolvePlate(v.getVehicleId() != null ? v.getVehicleId() : 0);
                String typeCode = resolveTypeCode(v.getViolationTypeId());
                model.addRow(new Object[]{
                        v.getViolationId(), violatorName, plate, typeCode,
                        String.format("₱ %.2f", v.getFineAmount()), v.getViolationDate().toString().substring(0, 10),
                        v.getViolationLocation(), v.getPaymentStatus()
                });
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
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
            List<Violation> all = dao.findAll();
            int total = all.size();
            int unpaid = 0, paid = 0;
            double collected = 0.0;
            for (Violation v : all) {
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
                // Keep violator/vehicle selected, clear only violation fields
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
            ex.printStackTrace();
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
}

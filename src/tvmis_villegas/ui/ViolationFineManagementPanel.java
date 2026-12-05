package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ItemEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JRadioButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.ViolationType;
import tvmis_villegas.region.SettlementMigration;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.ui.Icons;
import tvmis_villegas.util.ErrorReporter;

/**
 * Violation & Fine Management — Administrator-only panel for maintaining
 * the violation schedule with offense-level fine support and database-driven
 * statistics.
 *
 * <p>Each violation can have either:</p>
 * <ul>
 *   <li><b>Fixed fine</b> — a single fine amount regardless of offense count.</li>
 *   <li><b>Offense-level fines</b> — separate amounts for First, Second, and Third offense.</li>
 * </ul>
 *
 * <p>Features:</p>
 * <ul>
 *   <li>Stat cards: Total Violation Types, Active, Inactive, Total Fine Categories</li>
 *   <li>Toolbar: Search, Status Filter, Add Violation, Edit, Delete, Refresh</li>
 *   <li>Table: All violation columns with peso-formatted fines</li>
 *   <li>Add/Edit dialog with fine type selection, effective date, status</li>
 *   <li>All operations update MySQL</li>
 * </ul>
 *
 * <p>Agents cannot access this panel (enforced in MainApp.isAllowed()).</p>
 */
import tvmis_villegas.util.AutoTableLoader;
import tvmis_villegas.util.ErrorReporter;
public class ViolationFineManagementPanel extends JPanel {

    private AutoTableLoader tableLoader;

    private static final long serialVersionUID = 1L;

    private final ViolationTypeService vtypeDao = ServiceFactory.getViolationTypeService();

    private final boolean isAdmin = Session.getInstance().isAdministrator();

    private JTable table;
    private DefaultTableModel model;
    private JTextField txtSearch;
    private JButton btnRefresh;

    // Stat card value labels
    private JLabel statTotalVal;
    private JLabel statActiveVal;
    private JLabel statInactiveVal;
    private JLabel statCategoriesVal;

    private final String[] COLUMNS = {
        "Violation ID", "Violation Code", "Description", "Fine Type",
        "First Offense", "Second Offense", "Third Offense", "Fixed Fine",
        "Effective Date", "Status"
    };

    public ViolationFineManagementPanel() {
        setBackground(UiKit.SLATE_100);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ================= HEADER =================
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        header.add(UiKit.sectionHeader("Violation Types & Fine Management",
            "Manage violation categories, offense classifications, and authorized fine schedules."), BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        // ================= STAT CARDS =================
        JPanel stats = new JPanel(new java.awt.GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.setBorder(new EmptyBorder(0, 0, 10, 0));

        Object[] c1 = UiKit.statCardWithValue("Total Violation Types", "0", UiKit.NAVY);
        statTotalVal = (JLabel) c1[1];
        Object[] c2 = UiKit.statCardWithValue("Active Violations", "0", UiKit.EMERALD_700);
        statActiveVal = (JLabel) c2[1];
        Object[] c3 = UiKit.statCardWithValue("Inactive Violations", "0", UiKit.SLATE_500);
        statInactiveVal = (JLabel) c3[1];
        Object[] c4 = UiKit.statCardWithValue("Total Fine Categories", "0", UiKit.LTO_GOLD);
        statCategoriesVal = (JLabel) c4[1];

        stats.add((JPanel) c1[0]);
        stats.add((JPanel) c2[0]);
        stats.add((JPanel) c3[0]);
        stats.add((JPanel) c4[0]);
        add(stats, BorderLayout.NORTH);

        // ================= TOOLBAR =================
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        txtSearch = new PlaceholderTextField("Search by code or description...");
        txtSearch.setPreferredSize(new Dimension(300, 36));
        UiKit.setFieldHeight(txtSearch);

        JButton btnAdd = UiKit.primaryButton("Add Violation",
            Icons.get(Icons.Kind.ADD, 16, UiKit.WHITE));
        JButton btnUpdate = UiKit.primaryButton("Update Violation",
            Icons.get(Icons.Kind.EDIT, 16, UiKit.WHITE));
        JButton btnActivate = UiKit.successButton("Activate",
            Icons.get(Icons.Kind.SUCCESS, 16, UiKit.WHITE));
        JButton btnDeactivate = UiKit.dangerButton("Deactivate",
            Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        btnRefresh = UiKit.ghostButton("Refresh",
            Icons.get(Icons.Kind.REFRESH, 16, UiKit.TEXT_DARK));

        toolbar.add(txtSearch);
        toolbar.add(btnAdd);
        toolbar.add(btnUpdate);
        toolbar.add(btnActivate);
        toolbar.add(btnDeactivate);
        toolbar.add(btnRefresh);

        if (!isAdmin) {
            btnAdd.setVisible(false);
            btnUpdate.setVisible(false);
            btnActivate.setVisible(false);
            btnDeactivate.setVisible(false);
        }

        add(toolbar, BorderLayout.NORTH);

        // ================= TABLE =================
        model = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        UiKit.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        add(scroll, BorderLayout.CENTER);

        // ================= AUTO TABLE LOADER =================
        tableLoader = new AutoTableLoader(this, this, table, scroll);
        tableLoader.emptyIcon(Icons.get(Icons.Kind.DOCUMENT, 48, UiKit.SLATE_500))
                .emptyTitle("No violation types found")
                .emptySubtitle("Add violation types to build the fine schedule.")
                .load(() -> {
                    loadTable();
                    return null;
                })
                .refresh();

        btnAdd.addActionListener(e -> openViolationDialog(-1));
        btnUpdate.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a violation first.", "No Selection",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int id = (Integer) model.getValueAt(row, 0);
            openViolationDialog(id);
        });
        btnActivate.addActionListener(e -> toggleStatus(true));
        btnDeactivate.addActionListener(e -> toggleStatus(false));
        btnRefresh.addActionListener(e -> { loadStatistics(); tableLoader.refresh(); });
        txtSearch.addActionListener(e -> tableLoader.refresh());
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { tableLoader.refresh(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { tableLoader.refresh(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { tableLoader.refresh(); }
        });

        loadStatistics();
        // Table load is handled by tableLoader.refresh() above.
    }

    /* ================= Statistics ================= */

    private void loadStatistics() {
        try (Connection conn = tvmis_villegas.db.DatabaseConnection.getConnection()) {
            statTotalVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM violation_types")));
            statActiveVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM violation_types WHERE is_active = 1")));
            statInactiveVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(*) FROM violation_types WHERE is_active = 0")));
            statCategoriesVal.setText(String.valueOf(count(conn,
                "SELECT COUNT(DISTINCT violation_type_id) FROM violation_fines")));
        } catch (SQLException ex) {
            statTotalVal.setText("—");
            statActiveVal.setText("—");
            statInactiveVal.setText("—");
            statCategoriesVal.setText("—");
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private static int count(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }

    /* ================= Table Loading ================= */

    private void loadTable() {
        model.setRowCount(0);
        try {
            List<ViolationType> list = vtypeDao.findAll();
            String raw = txtSearch.getText().trim().toLowerCase();
            String keyword = raw.equals(((PlaceholderTextField) txtSearch).getPlaceholder()) ? "" : raw;

            for (ViolationType vt : list) {
                String code = vt.getViolationCode();
                String desc = vt.getDescription();
                if (!keyword.isEmpty()
                    && !code.toLowerCase().contains(keyword)
                    && !desc.toLowerCase().contains(keyword)) {
                    continue;
                }

                Object[] fineInfo = getFineInfo(vt.getViolationTypeId());

                model.addRow(new Object[]{
                    vt.getViolationTypeId(),
                    code,
                    desc,
                    fineInfo[0], // fine type label
                    fineInfo[1], // first offense
                    fineInfo[2], // second offense
                    fineInfo[3], // third offense
                    fineInfo[4], // fixed fine
                    fineInfo[5], // effective date
                    vt.isActive() ? "ACTIVE" : "INACTIVE"
                });
            }
        } catch (Exception ex) {
            ErrorReporter.unexpected("UI", ex);
        }
    }

    /** Returns [fineTypeLabel, first, second, third, fixed, effectiveDate]. */
    private Object[] getFineInfo(int violationTypeId) {
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT first_offense_fine, second_offense_fine, " +
                 "third_offense_fine, fixed_fine, effective_date " +
                 "FROM violation_fines WHERE violation_type_id = ?")) {
            ps.setInt(1, violationTypeId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                double first = rs.getDouble("first_offense_fine");
                double second = rs.getDouble("second_offense_fine");
                double third = rs.getDouble("third_offense_fine");
                double fixed = rs.getDouble("fixed_fine");
                java.sql.Date effDate = rs.getDate("effective_date");

                String label;
                if (fixed > 0 && (first == 0 || rs.wasNull())) {
                    label = "Fixed";
                } else {
                    label = "Offense Level";
                }

                return new Object[]{
                    label,
                    first > 0 ? String.format("₱%.2f", first) : "—",
                    second > 0 ? String.format("₱%.2f", second) : "—",
                    third > 0 ? String.format("₱%.2f", third) : "—",
                    fixed > 0 ? String.format("₱%.2f", fixed) : "—",
                    effDate != null ? effDate.toString() : "—"
                };
            }
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        return new Object[]{"—", "—", "—", "—", "—", "—"};
    }

    /* ================= Dialog ================= */

    private void openViolationDialog(int violationTypeId) {
        JDialog d = new JDialog();
        d.setTitle(violationTypeId < 0 ? "Add Violation Type" : "Update Violation Type");
        d.setSize(700, 560);
        d.setLocationRelativeTo(this);
        d.setModal(true);
        d.setLayout(new BorderLayout(12, 12));
        d.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel();
        form.setLayout(new java.awt.GridBagLayout());
        form.setOpaque(false);
        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gbc.insets = new java.awt.Insets(6, 6, 6, 6);
        gbc.weightx = 1.0;

        int row = 0;

        PlaceholderTextField txtCode = new PlaceholderTextField("Violation Code (e.g., LTO-01)");
        PlaceholderTextField txtDesc = new PlaceholderTextField("Description");
        PlaceholderTextField txtFirst = new PlaceholderTextField("First Offense Fine (₱)");
        PlaceholderTextField txtSecond = new PlaceholderTextField("Second Offense Fine (₱)");
        PlaceholderTextField txtThird = new PlaceholderTextField("Third Offense Fine (₱)");
        PlaceholderTextField txtFixed = new PlaceholderTextField("Fixed Fine (₱)");
        PlaceholderTextField txtEffDate = new PlaceholderTextField("Effective Date (YYYY-MM-DD)");
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"Active", "Inactive"});
        UiKit.setFieldHeight(cmbStatus);

        UiKit.setFieldHeight(txtCode);
        UiKit.setFieldHeight(txtDesc);
        UiKit.setFieldHeight(txtFirst);
        UiKit.setFieldHeight(txtSecond);
        UiKit.setFieldHeight(txtThird);
        UiKit.setFieldHeight(txtFixed);
        UiKit.setFieldHeight(txtEffDate);

        JRadioButton rbOffense = new JRadioButton("Offense Level Fines (1st/2nd/3rd)");
        JRadioButton rbFixed = new JRadioButton("Fixed Fine (single amount)");
        ButtonGroup fineTypeGroup = new ButtonGroup();
        fineTypeGroup.add(rbOffense);
        fineTypeGroup.add(rbFixed);
        rbOffense.setSelected(true);
        rbOffense.setOpaque(false);
        rbFixed.setOpaque(false);

        JPanel fineTypePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        fineTypePanel.setOpaque(false);
        fineTypePanel.add(rbOffense);
        fineTypePanel.add(rbFixed);

        addFormRow(form, gbc, row++, "Violation Code:", txtCode);
        addFormRow(form, gbc, row++, "Description:", txtDesc);
        addFormRow(form, gbc, row++, "Fine Type:", fineTypePanel);
        addFormRow(form, gbc, row++, "First Offense:", txtFirst);
        addFormRow(form, gbc, row++, "Second Offense:", txtSecond);
        addFormRow(form, gbc, row++, "Third Offense:", txtThird);
        addFormRow(form, gbc, row++, "Fixed Fine:", txtFixed);
        addFormRow(form, gbc, row++, "Effective Date:", txtEffDate);
        addFormRow(form, gbc, row++, "Status:", cmbStatus);

        rbOffense.addItemListener(e -> {
            boolean offense = e.getStateChange() == ItemEvent.SELECTED;
            txtFirst.setEnabled(offense);
            txtSecond.setEnabled(offense);
            txtThird.setEnabled(offense);
            txtFixed.setEnabled(!offense);
        });
        rbFixed.addItemListener(e -> {
            boolean fixed = e.getStateChange() == ItemEvent.SELECTED;
            txtFixed.setEnabled(fixed);
            txtFirst.setEnabled(!fixed);
            txtSecond.setEnabled(!fixed);
            txtThird.setEnabled(!fixed);
        });

        if (violationTypeId >= 0) {
            try {
                ViolationType vt = vtypeDao.findById(violationTypeId);
                if (vt != null) {
                    txtCode.setText(vt.getViolationCode());
                    txtDesc.setText(vt.getDescription());
                    Object[] fineInfo = getFineInfo(violationTypeId);
                    String firstStr = String.valueOf(fineInfo[1]);
                    String secondStr = String.valueOf(fineInfo[2]);
                    String thirdStr = String.valueOf(fineInfo[3]);
                    String fixedStr = String.valueOf(fineInfo[4]);

                    if (!"—".equals(fixedStr) && !fixedStr.isEmpty()) {
                        rbFixed.setSelected(true);
                        txtFixed.setText(fixedStr.replace("₱ ", ""));
                    } else {
                        rbOffense.setSelected(true);
                        if (!"—".equals(firstStr)) txtFirst.setText(firstStr.replace("₱ ", ""));
                        if (!"—".equals(secondStr)) txtSecond.setText(secondStr.replace("₱ ", ""));
                        if (!"—".equals(thirdStr)) txtThird.setText(thirdStr.replace("₱ ", ""));
                    }
                    txtEffDate.setText(String.valueOf(fineInfo[5]));
                    cmbStatus.setSelectedItem(vt.isActive() ? "Active" : "Inactive");
                }
            } catch (Exception ex) {
                ErrorReporter.unexpected("UI", ex);
            }
        }

        d.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnSave = UiKit.primaryButton(violationTypeId < 0 ? "Add Violation" : "Update Violation");
        JButton btnCancel = UiKit.ghostButton("Cancel");
        actions.add(btnCancel);
        actions.add(btnSave);

        btnCancel.addActionListener(e -> d.dispose());
        btnSave.addActionListener(e -> {
            String code = txtCode.getText().trim().toUpperCase();
            String desc = txtDesc.getText().trim();

            if (code.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Violation Code is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (desc.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Description is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            boolean isOffense = rbOffense.isSelected();
            Double first = parseMoney(txtFirst.getText());
            Double second = parseMoney(txtSecond.getText());
            Double third = parseMoney(txtThird.getText());
            Double fixed = parseMoney(txtFixed.getText());
            String effDate = txtEffDate.getText().trim();
            boolean active = "Active".equals(cmbStatus.getSelectedItem());

            if (isOffense) {
                if (first == null || first <= 0) {
                    JOptionPane.showMessageDialog(d, "First Offense Fine is required for offense-level violations.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (fixed != null) {
                    JOptionPane.showMessageDialog(d, "Fixed Fine should be empty for offense-level violations.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } else {
                if (fixed == null || fixed <= 0) {
                    JOptionPane.showMessageDialog(d, "Fixed Fine is required for fixed-penalty violations.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                first = null; second = null; third = null;
            }

            if (effDate.isEmpty()) {
                JOptionPane.showMessageDialog(d, "Effective Date is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                boolean ok;
                if (violationTypeId < 0) {
                    ok = vtypeDao.save(code, desc, fixed != null ? fixed : first);
                    if (!ok) {
                        JOptionPane.showMessageDialog(d, "Failed to add violation type. Code may already exist.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    int newId = getViolationTypeIdByCode(code);
                    if (newId > 0) {
                        saveFineRecord(newId, isOffense, first, second, third, fixed, effDate, active);
                    }
                    JOptionPane.showMessageDialog(d, "Violation type added successfully.", "Added", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    ok = vtypeDao.update(violationTypeId, code, desc, fixed != null ? fixed : first, active);
                    if (!ok) {
                        JOptionPane.showMessageDialog(d, "Failed to update violation type.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    saveFineRecord(violationTypeId, isOffense, first, second, third, fixed, effDate, active);
                    JOptionPane.showMessageDialog(d, "Violation type updated successfully.", "Updated", JOptionPane.INFORMATION_MESSAGE);
                }
                loadStatistics();
                loadTable();
                d.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(d, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                ErrorReporter.unexpected("UI", ex);
            }
        });

        d.add(actions, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    /* ================= Helpers ================= */

    private void addFormRow(JPanel form, java.awt.GridBagConstraints gbc, int row,
                            String labelText, java.awt.Component field) {
        JLabel label = new JLabel(labelText);
        label.setFont(UiKit.F_LABEL);
        label.setForeground(UiKit.TEXT_DARK);
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.3;
        form.add(label, gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.7;
        form.add(field, gbc);
    }

    private Double parseMoney(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        String cleaned = text.trim().replace("₱", "").replace(",", "").trim();
        if (cleaned.isEmpty()) return null;
        try {
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int getViolationTypeIdByCode(String code) {
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT violation_type_id FROM violation_types WHERE violation_code = ?")) {
            ps.setString(1, code);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("violation_type_id");
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }
        return -1;
    }

    private void saveFineRecord(int violationTypeId, boolean isOffense,
                                Double first, Double second, Double third, Double fixed, String effDate, boolean active) {
        try (Connection c = tvmis_villegas.db.DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO violation_fines (violation_type_id, first_offense_fine, " +
                 "second_offense_fine, third_offense_fine, fixed_fine, effective_date, is_active) " +
                 "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                 "ON DUPLICATE KEY UPDATE first_offense_fine=VALUES(first_offense_fine), " +
                 "second_offense_fine=VALUES(second_offense_fine), " +
                 "third_offense_fine=VALUES(third_offense_fine), " +
                 "fixed_fine=VALUES(fixed_fine), effective_date=VALUES(effective_date), is_active=VALUES(is_active)")) {
            ps.setInt(1, violationTypeId);
            ps.setDouble(2, first != null ? first : 0);
            ps.setDouble(3, second != null ? second : 0);
            ps.setDouble(4, third != null ? third : 0);
            ps.setDouble(5, fixed != null ? fixed : 0);
            ps.setString(6, effDate);
            ps.setBoolean(7, active);
            ps.executeUpdate();
        } catch (SQLException ex) {
            ErrorReporter.unexpected("UI", ex);
        }
    }

    private void toggleStatus(boolean activate) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a violation first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = (Integer) model.getValueAt(row, 0);
        String code = String.valueOf(model.getValueAt(row, 1));
        String action = activate ? "activate" : "deactivate";

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to " + action + " violation \"" + code + "\"?",
            "Confirm " + action, JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            boolean ok = vtypeDao.update(id, String.valueOf(model.getValueAt(row, 1)),
                String.valueOf(model.getValueAt(row, 2)), 0, activate);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Violation " + action + "d successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadStatistics();
                loadTable();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to " + action + " violation.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Component;
import java.awt.event.ActionListener;
import java.util.List;
import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.TableRowSorter;
import tvmis_villegas.model.PersonnelRegistration;

/**
 * Main view for the Personnel Approval module.
 * Implements {@link PersonnelApprovalController.PersonnelApprovalView}
 * and follows the MVC pattern: the controller handles all logic,
 * this class only handles UI display and user input forwarding.
 *
 * <p>Page layout (three sections):</p>
 * <ul>
 *   <li>A. Page Header and Summary Cards</li>
 *   <li>B. Personnel Registration Requesters Table</li>
 *   <li>C. Selected Registration Details and Actions</li>
 * </ul>
 */
public class PersonnelApprovalFrame extends JPanel implements PersonnelApprovalView {

    private static final long serialVersionUID = 1L;

    private static final Color NAVY = new Color(11, 31, 51);
    private static final Color PRIMARY = new Color(21, 84, 165);
    private static final Color LIGHT_BG = new Color(243, 246, 250);
    private static final Color GREEN = new Color(22, 134, 83);
    private static final Color YELLOW = new Color(217, 154, 25);
    private static final Color RED = new Color(214, 69, 69);
    private static final Color BORDER = new Color(226, 232, 240);

    private final PersonnelApprovalController controller;

    // Summary cards
    private JLabel lblPendingCount;
    private JLabel lblApprovedCount;
    private JLabel lblRejectedCount;
    private JLabel lblTotalCount;

    // Toolbar
    private PlaceholderTextField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private JComboBox<String> cmbPositionFilter;
    private JComboBox<String> cmbOfficeFilter;

    // Table
    private JTable table;
    private PersonnelTableModel tableModel;

    // Details panel
    private PersonnelDetailsPanel detailsPanel;

    // Action buttons
    private JButton btnApprove;
    private JButton btnReject;
    private JButton btnDeactivate;
    private JButton btnReactivate;
    private JButton btnDelete;
    private JButton btnViewRejectionReason;
    private JButton btnViewFullProfile;
    private JButton btnRefresh;

    // Pagination
    private JButton btnPrevPage;
    private JButton btnNextPage;
    private JLabel lblPageInfo;

    public PersonnelApprovalFrame() {
        this.controller = new PersonnelApprovalController(this);
        initUI();
        controller.initialize();
    }

    /* ================= UI Construction ================= */

    private void initUI() {
        setBackground(LIGHT_BG);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // ================= A. HEADER =================
        JPanel header = new JPanel(new BorderLayout(0, 2));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel title = new JLabel("Personnel Approval — LTO Region XI");
        title.setFont(UiKit.lato(Font.BOLD, 18f));
        title.setForeground(NAVY);
        JLabel subtitle = new JLabel("Review and approve or reject new personnel registration requests "
            + "before they can sign in to TVMIS.");
        subtitle.setFont(UiKit.lato(Font.PLAIN, 12f));
        subtitle.setForeground(UiKit.SLATE_500);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        // ================= SUMMARY CARDS =================
        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.setBorder(new EmptyBorder(0, 0, 12, 0));

        Object[] pendingCard = statCard("Pending Requests", "0", YELLOW);
        lblPendingCount = (JLabel) pendingCard[1];

        Object[] approvedCard = statCard("Approved Accounts", "0", GREEN);
        lblApprovedCount = (JLabel) approvedCard[1];

        Object[] rejectedCard = statCard("Rejected Requests", "0", RED);
        lblRejectedCount = (JLabel) rejectedCard[1];

        Object[] totalCard = statCard("Total Registered Personnel", "0", PRIMARY);
        lblTotalCount = (JLabel) totalCard[1];

        stats.add((JPanel) pendingCard[0]);
        stats.add((JPanel) approvedCard[0]);
        stats.add((JPanel) rejectedCard[0]);
        stats.add((JPanel) totalCard[0]);

        // ================= TOOLBAR =================
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 8, 0));

        txtSearch = new PlaceholderTextField("Search by employee ID, name, or username...");
        txtSearch.setPreferredSize(new Dimension(280, 36));
        UiKit.setFieldHeight(txtSearch);

        cmbStatusFilter = new JComboBox<>(new String[]{"All Requests", "Pending", "Approved", "Rejected", "Deactivated"});
        cmbStatusFilter.setPreferredSize(new Dimension(140, 36));
        UiKit.setFieldHeight(cmbStatusFilter);

        cmbPositionFilter = new JComboBox<>(new String[]{"All Positions"});
        cmbPositionFilter.setPreferredSize(new Dimension(150, 36));
        UiKit.setFieldHeight(cmbPositionFilter);

        cmbOfficeFilter = new JComboBox<>(new String[]{"All Offices"});
        cmbOfficeFilter.setPreferredSize(new Dimension(150, 36));
        UiKit.setFieldHeight(cmbOfficeFilter);

        btnRefresh = UiKit.ghostButton("Refresh", Icons.get(Icons.Kind.REFRESH, 16, UiKit.SLATE_700));
        JButton btnResetFilters = UiKit.ghostButton("Reset Filters", Icons.get(Icons.Kind.FILTER, 16, UiKit.SLATE_700));

        toolbar.add(txtSearch);
        toolbar.add(cmbStatusFilter);
        toolbar.add(cmbPositionFilter);
        toolbar.add(cmbOfficeFilter);
        toolbar.add(btnRefresh);
        toolbar.add(btnResetFilters);
        JButton btnExport = UiKit.ghostButton("Export", Icons.get(Icons.Kind.DOCUMENT, 16, UiKit.SLATE_700));
        toolbar.add(btnExport);

        // North wrapper: header + stats + toolbar stacked vertically
        JPanel north = new JPanel();
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setOpaque(false);
        north.add(header);
        north.add(Box.createRigidArea(new Dimension(0, 10)));
        north.add(stats);
        north.add(Box.createRigidArea(new Dimension(0, 10)));
        north.add(toolbar);
        add(north, BorderLayout.NORTH);

        // ================= REQUESTER TABLE =================
        tableModel = new PersonnelTableModel();
        table = new JTable(tableModel);
        UiKit.styleTable(table);
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(80);
        table.getColumnModel().getColumn(2).setPreferredWidth(150);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(130);
        table.getColumnModel().getColumn(5).setPreferredWidth(150);
        table.getColumnModel().getColumn(6).setPreferredWidth(120);
        table.getColumnModel().getColumn(7).setPreferredWidth(100);
        table.getColumnModel().getColumn(8).setPreferredWidth(130);
        table.getColumnModel().getColumn(9).setPreferredWidth(100);

        // Default sort by Registration Date descending
        TableRowSorter<PersonnelTableModel> sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);
        List<RowSorter.SortKey> sortKeys = List.of(
            new RowSorter.SortKey(8, SortOrder.DESCENDING));
        sorter.setSortKeys(sortKeys);

        // Status cell renderer
        table.getColumnModel().getColumn(9).setCellRenderer(new StatusBadgeRenderer());

        // Row selection listener
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int viewRow = table.getSelectedRow();
                if (viewRow >= 0) {
                    int modelRow = table.convertRowIndexToModel(viewRow);
                    PersonnelRegistration reg = tableModel.getRow(modelRow);
                    controller.onRequesterSelected(reg);
                } else {
                    controller.clearSelection();
                }
            }
        });

        // Table scroll pane — capped height so BorderLayout.SOUTH stays visible
        JScrollPane scroll = new JScrollPane(table);
        UiKit.styleScroll(scroll);
        scroll.setPreferredSize(new Dimension(0, 260));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));
        add(scroll, BorderLayout.CENTER);

        // ================= PAGINATION =================
        JPanel paginationPanel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 8, 4));
        paginationPanel.setOpaque(false);
        paginationPanel.setBorder(new EmptyBorder(4, 0, 4, 0));

        btnPrevPage = UiKit.ghostButton("Previous", Icons.get(Icons.Kind.CHEVRON_DOWN, 14, UiKit.SLATE_700));
        btnNextPage = UiKit.ghostButton("Next", Icons.get(Icons.Kind.CHEVRON_DOWN, 14, UiKit.SLATE_700));
        JComboBox<Integer> cmbPageSize = new JComboBox<>(new Integer[]{10, 25, 50, 100});
        cmbPageSize.setSelectedItem(10);
        UiKit.setFieldHeight(cmbPageSize);
        lblPageInfo = new JLabel("Page 1 of 1");
        lblPageInfo.setFont(UiKit.lato(Font.PLAIN, 11f));
        lblPageInfo.setForeground(UiKit.SLATE_700);

        paginationPanel.add(btnPrevPage);
        paginationPanel.add(btnNextPage);
        paginationPanel.add(new JLabel("Rows per page:"));
        paginationPanel.add(cmbPageSize);
        paginationPanel.add(lblPageInfo);

        // ================= DETAILS + ACTIONS =================
        JPanel bottom = new JPanel(new BorderLayout(12, 12));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(8, 0, 0, 0));
        bottom.setPreferredSize(new Dimension(0, 110));
        bottom.setMinimumSize(new Dimension(0, 90));

        detailsPanel = new PersonnelDetailsPanel();
        bottom.add(detailsPanel, BorderLayout.CENTER);

        // Action buttons (right side)
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(0, 0, 4, 0));
        actions.setMinimumSize(new Dimension(0, 40));
        actions.setPreferredSize(new Dimension(0, 40));

        btnApprove = UiKit.successButton("Approve", Icons.get(Icons.Kind.SUCCESS, 16, UiKit.WHITE));
        btnReject = new JButton("Reject", Icons.get(Icons.Kind.WARNING, 16, UiKit.WHITE));
        styleDangerButton(btnReject);
        btnDeactivate = new JButton("Deactivate", Icons.get(Icons.Kind.WARNING, 16, UiKit.WHITE));
        styleWarningButton(btnDeactivate);
        btnReactivate = UiKit.successButton("Reactivate", Icons.get(Icons.Kind.SUCCESS, 16, UiKit.WHITE));
        btnDelete = new JButton("Delete Request", Icons.get(Icons.Kind.DELETE, 16, UiKit.WHITE));
        styleDangerButton(btnDelete);
        btnViewRejectionReason = new JButton("View Rejection Reason", Icons.get(Icons.Kind.INFO, 16, UiKit.WHITE));
        btnViewRejectionReason.setBackground(new Color(235, 245, 255));
        btnViewRejectionReason.setForeground(PRIMARY);
        btnViewRejectionReason.setFont(UiKit.F_BTN);
        btnViewRejectionReason.setBorder(new javax.swing.border.LineBorder(BORDER, 1));
        btnViewRejectionReason.setFocusPainted(false);

        actions.add(btnApprove);
        actions.add(btnReject);
        actions.add(btnDeactivate);
        actions.add(btnReactivate);
        actions.add(btnDelete);
        actions.add(btnViewRejectionReason);
        btnViewFullProfile = UiKit.ghostButton("View Full Profile", Icons.get(Icons.Kind.ID_CARD, 16, UiKit.SLATE_700));
        actions.add(btnViewFullProfile);

        bottom.add(actions, BorderLayout.SOUTH);

        // South wrapper: pagination above details/actions
        JPanel southWrapper = new JPanel(new BorderLayout(0, 0));
        southWrapper.setOpaque(false);
        southWrapper.add(paginationPanel, BorderLayout.NORTH);
        southWrapper.add(bottom, BorderLayout.CENTER);

        add(southWrapper, BorderLayout.SOUTH);

        // ================= BUTTON ACTIONS =================
        btnRefresh.addActionListener(e -> controller.refresh());
        btnResetFilters.addActionListener(e -> {
            txtSearch.setText("");
            cmbStatusFilter.setSelectedIndex(0);
            cmbPositionFilter.setSelectedIndex(0);
            cmbOfficeFilter.setSelectedIndex(0);
            controller.loadTable();
        });
        btnExport.addActionListener(e -> {
            javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
            chooser.setDialogTitle("Export Personnel Approval Records to CSV");
            chooser.setSelectedFile(new java.io.File("personnel_approval_records.csv"));
            int result = chooser.showSaveDialog(this);
            if (result == javax.swing.JFileChooser.APPROVE_OPTION) {
                java.io.File file = chooser.getSelectedFile();
                controller.exportToCsv(file);
            }
        });

        btnPrevPage.addActionListener(e -> controller.previousPage());
        btnNextPage.addActionListener(e -> controller.nextPage());
        cmbPageSize.addActionListener(e -> {
            Integer size = (Integer) cmbPageSize.getSelectedItem();
            if (size != null) controller.setPageSize(size);
        });

        txtSearch.addActionListener(e -> controller.loadTable());
        cmbStatusFilter.addActionListener(e -> controller.loadTable());
        cmbPositionFilter.addActionListener(e -> controller.loadTable());
        cmbOfficeFilter.addActionListener(e -> controller.loadTable());

        btnApprove.addActionListener(e -> controller.approveSelected());
        btnReject.addActionListener(e -> controller.rejectSelected());
        btnDeactivate.addActionListener(e -> controller.deactivateSelected());
        btnReactivate.addActionListener(e -> controller.reactivateSelected());
        btnDelete.addActionListener(e -> controller.deleteSelected());
        btnViewRejectionReason.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(this,
                    "Select a rejected requester from the table first.", "No Selection",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int modelRow = table.convertRowIndexToModel(viewRow);
            PersonnelRegistration reg = tableModel.getRow(modelRow);
            String reason = reg.getRejectionReason();
            if (reason == null || reason.isEmpty()) {
                reason = "(no reason recorded)";
            }
            JOptionPane.showMessageDialog(this,
                "Rejection Reason for " + reg.getFullName() + ":\n\n" + reason,
                "Rejection Reason", JOptionPane.INFORMATION_MESSAGE);
        });

        btnViewFullProfile.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(this,
                    "Select a requester from the table first.", "No Selection",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            int modelRow = table.convertRowIndexToModel(viewRow);
            PersonnelRegistration reg = tableModel.getRow(modelRow);
            new FullProfileDialog(reg).setVisible(true);
        });

        // Initially disable all action buttons
        updateActionButtons("");
    }

    /* ================= Stat card ================= */

    private Object[] statCard(String labelText, String value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            new javax.swing.border.MatteBorder(1, 1, 1, 1, BORDER),
            new EmptyBorder(16, 18, 16, 18)));

        JPanel strip = new JPanel();
        strip.setBackground(accent);
        strip.setPreferredSize(new Dimension(4, 0));

        JPanel top = new JPanel(new BorderLayout(0, 0));
        top.setBackground(Color.WHITE);
        JLabel lab = new JLabel(labelText.toUpperCase());
        lab.setFont(UiKit.lato(Font.BOLD, 10f));
        lab.setForeground(UiKit.SLATE_500);
        top.add(lab, BorderLayout.WEST);

        JLabel val = new JLabel(value);
        val.setFont(UiKit.lato(Font.BOLD, 26f));
        val.setForeground(NAVY);
        val.setBorder(new EmptyBorder(2, 0, 0, 0));

        card.add(strip, BorderLayout.WEST);
        card.add(top, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);
        return new Object[]{card, val};
    }

    /* ================= View interface implementation ================= */

    @Override
    public void setPendingCount(int count) {
        lblPendingCount.setText(String.valueOf(count));
    }

    @Override
    public void setApprovedCount(int count) {
        lblApprovedCount.setText(String.valueOf(count));
    }

    @Override
    public void setRejectedCount(int count) {
        lblRejectedCount.setText(String.valueOf(count));
    }

    @Override
    public void setTotalCount(int count) {
        lblTotalCount.setText(String.valueOf(count));
    }

    @Override
    public void setPositionFilterItems(List<String> positions) {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        model.addElement("All Positions");
        for (String p : positions) {
            model.addElement(p);
        }
        cmbPositionFilter.setModel(model);
    }

    @Override
    public void setOfficeFilterItems(List<String> offices) {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        model.addElement("All Offices");
        for (String o : offices) {
            model.addElement(o);
        }
        cmbOfficeFilter.setModel(model);
    }

    @Override
    public String getSearchKeyword() {
        String t = txtSearch.getText();
        String placeholder = txtSearch.getPlaceholder();
        if (t != null && placeholder != null && !t.equals(placeholder)) {
            return t.trim();
        }
        return "";
    }

    @Override
    public String getStatusFilter() {
        return (String) cmbStatusFilter.getSelectedItem();
    }

    @Override
    public String getPositionFilter() {
        return (String) cmbPositionFilter.getSelectedItem();
    }

    @Override
    public String getOfficeFilter() {
        return (String) cmbOfficeFilter.getSelectedItem();
    }

    @Override
    public void setTableData(List<PersonnelRegistration> data) {
        tableModel.setData(data);
    }

    @Override
    public List<PersonnelRegistration> getTableData() {
        return tableModel.getAllRows();
    }

    @Override
    public void setPaginationInfo(int currentPage, int totalPages, int showingFrom, int showingTo, int totalRecords) {
        lblPageInfo.setText(String.format("Page %d of %d   |   Showing %d–%d of %d records",
                currentPage, totalPages, showingFrom, showingTo, totalRecords));
        btnPrevPage.setEnabled(currentPage > 1);
        btnNextPage.setEnabled(currentPage < totalPages);
    }

    @Override
    public void showEmptyState(boolean empty) {
        // The details panel handles its own empty state
        detailsPanel.setVisible(!empty || table.getSelectedRow() >= 0);
    }

    @Override
    public void showDetails(PersonnelRegistration registration) {
        detailsPanel.showDetails(registration);
    }

    @Override
    public void showEmptyDetails() {
        detailsPanel.clear();
    }

    @Override
    public void updateActionButtons(String status) {
        boolean pending = "PENDING".equalsIgnoreCase(status);
        boolean approved = "APPROVED".equalsIgnoreCase(status);
        boolean rejected = "REJECTED".equalsIgnoreCase(status);
        boolean deactivated = "SUSPENDED".equalsIgnoreCase(status);
        boolean hasSelection = !status.isEmpty();

        // Approve and Reject are always visible when a requester is selected;
        // the controller validates PENDING status and shows a helpful message.
        btnApprove.setEnabled(hasSelection);
        btnReject.setEnabled(hasSelection);
        btnDeactivate.setEnabled(approved && hasSelection);
        btnReactivate.setEnabled(deactivated && hasSelection);
        btnDelete.setEnabled(rejected && hasSelection);
        btnViewRejectionReason.setEnabled(rejected && hasSelection);
    }

    @Override
    public void showMessage(String message, String title, int messageType) {
        JOptionPane.showMessageDialog(this, message, title, messageType);
    }

    /* ================= Button styling ================= */

    private void styleDangerButton(JButton b) {
        b.setBackground(new Color(254, 226, 226));
        b.setForeground(RED);
        b.setFont(UiKit.F_BTN);
        b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        b.setBorder(new javax.swing.border.LineBorder(BORDER, 1));
        b.setMargin(new java.awt.Insets(10, 20, 10, 20));
        b.setPreferredSize(new Dimension(0, UiKit.BTN_HEIGHT));
        b.setMinimumSize(new Dimension(90, UiKit.BTN_HEIGHT));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, UiKit.BTN_HEIGHT));
        b.setFocusPainted(false);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(RED); b.setForeground(Color.WHITE); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(new Color(254, 226, 226)); b.setForeground(RED); }
        });
    }

    private void styleWarningButton(JButton b) {
        b.setBackground(new Color(254, 243, 199));
        b.setForeground(new Color(180, 83, 9));
        b.setFont(UiKit.F_BTN);
        b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        b.setBorder(new javax.swing.border.LineBorder(BORDER, 1));
        b.setMargin(new java.awt.Insets(10, 20, 10, 20));
        b.setPreferredSize(new Dimension(0, UiKit.BTN_HEIGHT));
        b.setMinimumSize(new Dimension(90, UiKit.BTN_HEIGHT));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, UiKit.BTN_HEIGHT));
        b.setFocusPainted(false);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(new Color(217, 154, 25)); b.setForeground(Color.WHITE); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(new Color(254, 243, 199)); b.setForeground(new Color(180, 83, 9)); }
        });
    }

    /* ================= Status badge renderer ================= */

    private static class StatusBadgeRenderer extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(javax.swing.JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);
            String status = value == null ? "" : String.valueOf(value);
            l.setHorizontalAlignment(JLabel.CENTER);
            l.setFont(UiKit.lato(Font.BOLD, 11f));
            l.setOpaque(true);
            if (isSelected) {
                l.setBackground(new Color(235, 245, 255));
            } else {
                switch (status.toUpperCase()) {
                    case "PENDING":  l.setBackground(new Color(254, 243, 199)); l.setForeground(new Color(180, 83, 9)); break;
                    case "APPROVED": l.setBackground(new Color(209, 250, 229)); l.setForeground(new Color(4, 120, 87)); break;
                    case "REJECTED": l.setBackground(new Color(254, 226, 226)); l.setForeground(new Color(185, 28, 28)); break;
                    case "SUSPENDED": l.setBackground(UiKit.SLATE_50); l.setForeground(UiKit.SLATE_500); break;
                    default: l.setBackground(UiKit.SLATE_50); l.setForeground(UiKit.SLATE_500); break;
                }
            }
            l.setBorder(new EmptyBorder(2, 8, 2, 8));
            return l;
        }
    }

    /* ================= Full Profile Dialog ================= */

    private class FullProfileDialog extends javax.swing.JDialog {
        private static final long serialVersionUID = 1L;

        FullProfileDialog(PersonnelRegistration reg) {
            super((java.awt.Frame) javax.swing.SwingUtilities.getWindowAncestor(PersonnelApprovalFrame.this),
                "Full Profile — " + (reg.getFullName() == null ? "Personnel" : reg.getFullName()), true);
            setSize(600, 500);
            setLocationRelativeTo(PersonnelApprovalFrame.this);
            setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

            JPanel root = new JPanel(new BorderLayout(0, 0));
            root.setOpaque(false);
            root.setBorder(new EmptyBorder(12, 12, 12, 12));

            JLabel title = new JLabel("Personnel Registration — Full Profile");
            title.setFont(UiKit.lato(Font.BOLD, 16f));
            title.setForeground(NAVY);
            root.add(title, BorderLayout.NORTH);

            JPanel fields = new JPanel(new GridLayout(0, 2, 12, 8));
            fields.setOpaque(false);

            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm");

            addField(fields, "Request ID", String.valueOf(reg.getRequestId()));
            addField(fields, "Employee ID", String.valueOf(reg.getEmployeeId()));
            addField(fields, "Full Name", reg.getFullName() == null ? "—" : reg.getFullName());
            addField(fields, "Position", reg.getPosition() == null ? "—" : reg.getPosition());
            addField(fields, "LTO Office", reg.getLtoOffice() == null ? "—" : reg.getLtoOffice());
            addField(fields, "Office Address", reg.getOfficeAddress() == null ? "—" : reg.getOfficeAddress());
            addField(fields, "Official Email", reg.getOfficialEmail() == null ? "—" : reg.getOfficialEmail());
            addField(fields, "Contact Number", reg.getContactNumber() == null ? "—" : reg.getContactNumber());
            addField(fields, "Username", reg.getUsername() == null ? "—" : reg.getUsername());
            addField(fields, "Account Status", reg.getAccountStatus() == null ? "—" : reg.getAccountStatus());
            addField(fields, "Registration Date",
                reg.getRegistrationDate() == null ? "—" : sdf.format(reg.getRegistrationDate()));
            addField(fields, "Approval Date",
                reg.getApprovalDate() == null ? "—" : sdf.format(reg.getApprovalDate()));
            addField(fields, "Approved By", reg.getApprovedBy() == null ? "—" : reg.getApprovedBy());
            addField(fields, "Registration Type", "New Personnel Registration");
            addField(fields, "Rejection Reason",
                reg.getRejectionReason() == null || reg.getRejectionReason().isEmpty()
                    ? "(no reason recorded)" : reg.getRejectionReason());

            JScrollPane scroll = new JScrollPane(fields);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            root.add(scroll, BorderLayout.CENTER);

            JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            btnBar.setOpaque(false);
            JButton btnClose = UiKit.ghostButton("Close");
            btnClose.addActionListener(ae -> dispose());
            btnBar.add(btnClose);
            root.add(btnBar, BorderLayout.SOUTH);

            setContentPane(root);
        }

        private void addField(JPanel panel, String label, String value) {
            JLabel lab = new JLabel(label);
            lab.setFont(UiKit.lato(Font.BOLD, 11f));
            lab.setForeground(UiKit.SLATE_700);
            JLabel val = new JLabel(value);
            val.setFont(UiKit.F_MONO);
            val.setForeground(UiKit.SLATE_900);
            val.setBorder(new EmptyBorder(2, 4, 2, 4));
            panel.add(lab);
            panel.add(val);
        }
    }
}

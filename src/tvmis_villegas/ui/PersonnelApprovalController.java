package tvmis_villegas.ui;

import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import tvmis_villegas.model.PersonnelRegistration;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.service.PersonnelApprovalService;
import tvmis_villegas.service.PersonnelApprovalServiceImpl;
import tvmis_villegas.model.Session;

/**
 * Controller for the Personnel Approval module.
 * Coordinates user actions from the view with the service layer.
 * Keeps all SQL and business logic out of the JFrame event handlers.
 */
public class PersonnelApprovalController {

    private final PersonnelApprovalService service;
    private final PersonnelApprovalView view;

    private int selectedRequestId = -1;
    private String selectedStatus = "";

    // Pagination state
    private int currentPage = 1;
    private int pageSize = 10;
    private int totalRecords = 0;

    public PersonnelApprovalController(PersonnelApprovalView view) {
        this.view = view;
        this.service = new PersonnelApprovalServiceImpl();
    }

    public PersonnelApprovalController(PersonnelApprovalView view, PersonnelApprovalService service) {
        this.view = view;
        this.service = service;
    }

    /* ================= Initialization ================= */

    public void initialize() {
        loadStats();
        loadTable();
    }

    /* ================= Data loading ================= */

    public void loadStats() {
        view.setPendingCount(service.countPending());
        view.setApprovedCount(service.countApproved());
        view.setRejectedCount(service.countRejected());
        view.setTotalCount(service.countTotal());

        view.setPositionFilterItems(service.findAllPositions());
        view.setOfficeFilterItems(service.findAllOffices());
    }

    public void loadTable() {
        String keyword = view.getSearchKeyword().trim();
        String statusFilter = view.getStatusFilter();
        String positionFilter = view.getPositionFilter();
        String officeFilter = view.getOfficeFilter();

        List<PersonnelRegistration> list;
        if (!keyword.isEmpty() && statusFilter != null && !"All Requests".equals(statusFilter)) {
            list = service.findRegistrationsByStatusAndSearch(statusFilter, keyword);
        } else if (!keyword.isEmpty()) {
            list = service.searchRegistrations(keyword);
        } else if (statusFilter != null && !"All Requests".equals(statusFilter)) {
            list = service.findRegistrationsByStatus(statusFilter);
        } else {
            list = service.findAllRegistrations();
        }

        // Apply position and office filters in-memory (DAO returns all for the status)
        list = list.stream()
            .filter(r -> positionFilter == null || "All Positions".equals(positionFilter)
                || (r.getPosition() != null && r.getPosition().equalsIgnoreCase(positionFilter)))
            .filter(r -> officeFilter == null || "All Offices".equals(officeFilter)
                || (r.getLtoOffice() != null && r.getLtoOffice().equalsIgnoreCase(officeFilter)))
            .toList();

        totalRecords = list.size();

        // Reset to page 1 when filters change (called by view on filter change)
        if (currentPage > 1 && totalRecords > 0) {
            int totalPages = (int) Math.ceil((double) totalRecords / pageSize);
            if (currentPage > totalPages) {
                currentPage = totalPages;
            }
        }

        // Compute sublist for current page
        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalRecords);
        List<PersonnelRegistration> pageList;
        if (totalRecords == 0) {
            pageList = java.util.Collections.emptyList();
        } else {
            pageList = list.subList(fromIndex, toIndex);
        }

        view.setTableData(pageList);
        view.showEmptyState(pageList.isEmpty());

        int totalPages = Math.max(1, (int) Math.ceil((double) totalRecords / pageSize));
        int showingFrom = totalRecords == 0 ? 0 : fromIndex + 1;
        int showingTo = toIndex;
        view.setPaginationInfo(currentPage, totalPages, showingFrom, showingTo, totalRecords);
    }

    /* ================= Selection ================= */

    public void onRequesterSelected(PersonnelRegistration registration) {
        if (registration == null) {
            clearSelection();
            return;
        }
        this.selectedRequestId = registration.getRequestId();
        this.selectedStatus = registration.getAccountStatus();
        view.showDetails(registration);
        view.updateActionButtons(selectedStatus);
    }

    public void clearSelection() {
        this.selectedRequestId = -1;
        this.selectedStatus = "";
        view.showEmptyDetails();
        view.updateActionButtons("");
    }

    public int getSelectedRequestId() {
        return selectedRequestId;
    }

    public String getSelectedStatus() {
        return selectedStatus;
    }

    /* ================= Actions ================= */

    public void approveSelected() {
        if (selectedRequestId < 0) {
            view.showMessage("Select a requester from the table first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"PENDING".equalsIgnoreCase(selectedStatus)) {
            view.showMessage("Only pending registrations can be approved.", "Invalid Action", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PersonnelRegistration reg = service.findRegistrationByRequestId(selectedRequestId);
        String name = reg != null ? reg.getFullName() : "this personnel";

        int confirm = JOptionPane.showConfirmDialog(
            (java.awt.Component) view,
            "Are you sure you want to approve this personnel registration?\n\n"
            + "Name: " + name + "\n"
            + "The account will be activated and the personnel can sign in to TVMIS.",
            "Confirm Approve", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = service.approveRegistration(selectedRequestId, adminId);
        if (result.isSuccess()) {
            view.showMessage("Personnel account successfully approved.", "Approved", JOptionPane.INFORMATION_MESSAGE);
            refresh();
            clearSelection();
        } else {
            view.showMessage(result.getMessage(), "Approval Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void rejectSelected() {
        if (selectedRequestId < 0) {
            view.showMessage("Select a requester from the table first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"PENDING".equalsIgnoreCase(selectedStatus)) {
            view.showMessage("Only pending registrations can be rejected.", "Invalid Action", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PersonnelRegistration reg = service.findRegistrationByRequestId(selectedRequestId);
        String name = reg != null ? reg.getFullName() : "this personnel";

        // Rejection dialog with required reason
        RejectionDialog dialog = new RejectionDialog(
            (java.awt.Frame) SwingUtilities.getWindowAncestor((java.awt.Component) view), name);
        dialog.setVisible(true);
        if (!dialog.isConfirmed()) return;

        String reason = dialog.getReason();
        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = service.rejectRegistration(selectedRequestId, adminId, reason);
        if (result.isSuccess()) {
            view.showMessage("Personnel registration request has been rejected.", "Rejected", JOptionPane.INFORMATION_MESSAGE);
            refresh();
            clearSelection();
        } else {
            view.showMessage(result.getMessage(), "Rejection Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void deactivateSelected() {
        if (selectedRequestId < 0) {
            view.showMessage("Select an account from the table first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"APPROVED".equalsIgnoreCase(selectedStatus)) {
            view.showMessage("Only approved accounts can be deactivated.", "Invalid Action", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PersonnelRegistration reg = service.findRegistrationByRequestId(selectedRequestId);
        String name = reg != null ? reg.getFullName() : "this personnel";

        int confirm = JOptionPane.showConfirmDialog(
            (java.awt.Component) view,
            "Are you sure you want to deactivate this account?\n\n"
            + "Name: " + name + "\n"
            + "The personnel will no longer be able to sign in.",
            "Confirm Deactivate", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = service.deactivateAccount(selectedRequestId, adminId);
        if (result.isSuccess()) {
            view.showMessage("Account has been deactivated.", "Deactivated", JOptionPane.INFORMATION_MESSAGE);
            refresh();
            clearSelection();
        } else {
            view.showMessage(result.getMessage(), "Deactivation Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void reactivateSelected() {
        if (selectedRequestId < 0) {
            view.showMessage("Select an account from the table first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"SUSPENDED".equalsIgnoreCase(selectedStatus)) {
            view.showMessage("Only deactivated accounts can be reactivated.", "Invalid Action", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PersonnelRegistration reg = service.findRegistrationByRequestId(selectedRequestId);
        String name = reg != null ? reg.getFullName() : "this personnel";

        int confirm = JOptionPane.showConfirmDialog(
            (java.awt.Component) view,
            "Are you sure you want to reactivate this account?\n\n"
            + "Name: " + name + "\n"
            + "The personnel will be able to sign in again.",
            "Confirm Reactivate", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = service.reactivateAccount(selectedRequestId, adminId);
        if (result.isSuccess()) {
            view.showMessage("Account has been reactivated.", "Reactivated", JOptionPane.INFORMATION_MESSAGE);
            refresh();
            clearSelection();
        } else {
            view.showMessage(result.getMessage(), "Reactivate Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void deleteSelected() {
        if (selectedRequestId < 0) {
            view.showMessage("Select a rejected request from the table first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!"REJECTED".equalsIgnoreCase(selectedStatus)) {
            view.showMessage("Only rejected requests can be deleted.", "Invalid Action", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PersonnelRegistration reg = service.findRegistrationByRequestId(selectedRequestId);
        String name = reg != null ? reg.getFullName() : "this personnel";

        int confirm = JOptionPane.showConfirmDialog(
            (java.awt.Component) view,
            "Are you sure you want to delete this rejected request?\n\n"
            + "Name: " + name + "\n"
            + "This action cannot be undone.",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        int adminId = Session.getInstance().getPersonnelId();
        RegistrationResult result = service.deleteRejectedRegistration(selectedRequestId, adminId);
        if (result.isSuccess()) {
            view.showMessage("Rejected request has been deleted.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
            refresh();
            clearSelection();
        } else {
            view.showMessage(result.getMessage(), "Delete Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void refresh() {
        loadStats();
        loadTable();
    }

    /* ================= Pagination ================= */

    public int getCurrentPage() {
        return currentPage;
    }

    public int getTotalPages() {
        return Math.max(1, (int) Math.ceil((double) totalRecords / pageSize));
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = Math.max(1, pageSize);
        this.currentPage = 1;
        loadTable();
    }

    public void previousPage() {
        if (currentPage > 1) {
            currentPage--;
            loadTable();
        }
    }

    public void nextPage() {
        int totalPages = getTotalPages();
        if (currentPage < totalPages) {
            currentPage++;
            loadTable();
        }
    }

    /** Exports the currently displayed table rows to a CSV file. */
    public void exportToCsv(java.io.File file) {
        List<PersonnelRegistration> rows = view.getTableData();
        if (rows == null || rows.isEmpty()) {
            view.showMessage("No records to export.", "Export", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try (java.io.PrintWriter writer = new java.io.PrintWriter(
                new java.io.OutputStreamWriter(new java.io.FileOutputStream(file), java.nio.charset.StandardCharsets.UTF_8))) {
            // Header
            writer.println("Request ID,Employee ID,Full Name,Position,LTO Office,Official Email,Contact Number,Username,Registration Date,Account Status");
            // Rows
            for (PersonnelRegistration r : rows) {
                writer.println(escapeCsv(String.valueOf(r.getRequestId())) + ","
                    + escapeCsv(String.valueOf(r.getEmployeeId())) + ","
                    + escapeCsv(r.getFullName() == null ? "" : r.getFullName()) + ","
                    + escapeCsv(r.getPosition() == null ? "" : r.getPosition()) + ","
                    + escapeCsv(r.getLtoOffice() == null ? "" : r.getLtoOffice()) + ","
                    + escapeCsv(r.getOfficialEmail() == null ? "" : r.getOfficialEmail()) + ","
                    + escapeCsv(r.getContactNumber() == null ? "" : r.getContactNumber()) + ","
                    + escapeCsv(r.getUsername() == null ? "" : r.getUsername()) + ","
                    + escapeCsv(r.getRegistrationDate() == null ? "" : r.getRegistrationDate().toString()) + ","
                    + escapeCsv(r.getAccountStatus() == null ? "" : r.getAccountStatus()));
            }
            view.showMessage("Exported " + rows.size() + " record(s) to " + file.getName(), "Export", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            view.showMessage("Export failed: " + e.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalController.exportToCsv", e);
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /* ================= Rejection dialog (nested for controller use) ================= */

    public static class RejectionDialog extends javax.swing.JDialog {
        private static final long serialVersionUID = 1L;
        private boolean confirmed = false;
        private String reason = "";

        public RejectionDialog(java.awt.Frame owner, String personnelName) {
            super(owner, "Reject Registration", true);
            setSize(480, 340);
            setLocationRelativeTo(owner);
            getContentPane().setBackground(java.awt.Color.WHITE);

            javax.swing.JPanel root = new javax.swing.JPanel(new java.awt.BorderLayout(0, 0));
            root.setBackground(java.awt.Color.WHITE);
            root.setBorder(new javax.swing.border.EmptyBorder(0, 0, 0, 0));

            // Header
            javax.swing.JPanel header = new javax.swing.JPanel(new java.awt.BorderLayout(0, 0));
            header.setBackground(tvmis_villegas.ui.UiKit.LTO_RED);
            header.setBorder(new javax.swing.border.EmptyBorder(16, 20, 16, 20));
            javax.swing.JLabel hTitle = new javax.swing.JLabel("Reject Registration");
            hTitle.setFont(tvmis_villegas.ui.UiKit.lato(java.awt.Font.BOLD, 14f));
            hTitle.setForeground(java.awt.Color.WHITE);
            javax.swing.JLabel hSub = new javax.swing.JLabel("Personnel: " + personnelName);
            hSub.setFont(tvmis_villegas.ui.UiKit.lato(java.awt.Font.PLAIN, 11f));
            hSub.setForeground(new java.awt.Color(254, 226, 226));
            javax.swing.JPanel left = new javax.swing.JPanel();
            left.setLayout(new javax.swing.BoxLayout(left, javax.swing.BoxLayout.Y_AXIS));
            left.setOpaque(false);
            left.add(hTitle);
            left.add(javax.swing.Box.createRigidArea(new java.awt.Dimension(0, 2)));
            left.add(hSub);
            header.add(left, java.awt.BorderLayout.WEST);
            root.add(header, java.awt.BorderLayout.NORTH);

            // Body
            javax.swing.JPanel body = new javax.swing.JPanel(new java.awt.BorderLayout(0, 0));
            body.setBackground(java.awt.Color.WHITE);
            body.setBorder(new javax.swing.border.EmptyBorder(20, 20, 20, 20));
            javax.swing.JLabel prompt = new javax.swing.JLabel("Enter a rejection reason:");
            prompt.setFont(tvmis_villegas.ui.UiKit.lato(java.awt.Font.BOLD, 12f));
            prompt.setForeground(tvmis_villegas.ui.UiKit.NAVY == null ? java.awt.Color.DARK_GRAY : tvmis_villegas.ui.UiKit.NAVY);
            body.add(prompt, java.awt.BorderLayout.NORTH);
            javax.swing.JTextArea reasonArea = new javax.swing.JTextArea(5, 30);
            reasonArea.setFont(tvmis_villegas.ui.UiKit.F_FIELD);
            reasonArea.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                new javax.swing.border.LineBorder(tvmis_villegas.ui.UiKit.SLATE_200, 1),
                new javax.swing.border.EmptyBorder(8, 12, 8, 12)));
            javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(reasonArea);
            scroll.setBorder(new javax.swing.border.EmptyBorder(0, 0, 0, 0));
            body.add(scroll, java.awt.BorderLayout.CENTER);
            root.add(body, java.awt.BorderLayout.CENTER);

            // Footer
            javax.swing.JPanel foot = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
            foot.setBackground(new java.awt.Color(248, 250, 252));
            foot.setBorder(new javax.swing.border.EmptyBorder(12, 20, 12, 20));
            javax.swing.JButton btnCancel = UiKit.ghostButton("Cancel");
            btnCancel.addActionListener(e -> dispose());
            javax.swing.JButton btnConfirm = new javax.swing.JButton("Reject");
            styleDangerButton(btnConfirm);
            btnConfirm.addActionListener(e -> {
                String r = reasonArea.getText().trim();
                if (r.isEmpty()) {
                    JOptionPane.showMessageDialog(RejectionDialog.this,
                        "A rejection reason is required.", "Validation Error",
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
                confirmed = true;
                reason = r;
                dispose();
            });
            foot.add(btnCancel);
            foot.add(btnConfirm);
            root.add(foot, java.awt.BorderLayout.SOUTH);

            setContentPane(root);
        }

        private static final java.awt.Color NAVY = new java.awt.Color(11, 31, 51);
        private static final java.awt.Color RED = new java.awt.Color(214, 69, 69);

        private void styleDangerButton(javax.swing.JButton b) {
            b.setBackground(new java.awt.Color(254, 226, 226));
            b.setForeground(RED);
            b.setFont(tvmis_villegas.ui.UiKit.F_BTN);
            b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            b.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(226, 232, 240), 1));
            b.setMargin(new java.awt.Insets(10, 20, 10, 20));
            b.setPreferredSize(new java.awt.Dimension(0, tvmis_villegas.ui.UiKit.BTN_HEIGHT));
            b.setMinimumSize(new java.awt.Dimension(90, tvmis_villegas.ui.UiKit.BTN_HEIGHT));
            b.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, tvmis_villegas.ui.UiKit.BTN_HEIGHT));
            b.setFocusPainted(false);
            b.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(RED); b.setForeground(java.awt.Color.WHITE); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(new java.awt.Color(254, 226, 226)); b.setForeground(RED); }
            });
        }

        public boolean isConfirmed() { return confirmed; }
        public String getReason() { return reason; }
    }
}

/**
 * View interface that the controller talks to. Implemented by PersonnelApprovalFrame.
 */
interface PersonnelApprovalView {
    void setPendingCount(int count);
    void setApprovedCount(int count);
    void setRejectedCount(int count);
    void setTotalCount(int count);
    void setPositionFilterItems(List<String> positions);
    void setOfficeFilterItems(List<String> offices);
    String getSearchKeyword();
    String getStatusFilter();
    String getPositionFilter();
    String getOfficeFilter();
    void setTableData(List<PersonnelRegistration> data);
    List<PersonnelRegistration> getTableData();
    void setPaginationInfo(int currentPage, int totalPages, int showingFrom, int showingTo, int totalRecords);
    void showEmptyState(boolean empty);
    void showDetails(PersonnelRegistration registration);
    void showEmptyDetails();
    void updateActionButtons(String status);
    void showMessage(String message, String title, int messageType);
}

package tvmis_villegas.fx.views;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.model.PersonnelRegistration;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.LtoOffice;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;
import tvmis_villegas.service.PersonnelApprovalService;
import tvmis_villegas.service.PersonnelApprovalServiceImpl;
import tvmis_villegas.service.PersonnelService;
import tvmis_villegas.service.ServiceFactory;

/**
 * Personnel Administration module with three modern segmented tabs:
 * 1. Registration Requests (approve, reject, suspend, reactivate, delete)
 * 2. Staff Records (add, edit, delete personnel accounts)
 * 3. Personnel Directory (searchable full Region XI directory with address)
 */
public class PersonnelAdminView extends VBox implements MainShellView.Refreshable {

    private final MainShellView shell;
    private final PersonnelApprovalService approvalService = new PersonnelApprovalServiceImpl();
    private final PersonnelService personnelService = ServiceFactory.getPersonnelService();
    private final SimpleDateFormat dtFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private final StackPane tabContent = new StackPane();
    private Button tabReqBtn, tabStaffBtn, tabDirBtn;
    private int activeTab = 0;

    // Tab 1: Registration Requests
    private TableView<PersonnelRegistration> tblRequests;
    private FilteredList<PersonnelRegistration> reqFiltered;
    private final javafx.collections.ObservableList<PersonnelRegistration> reqMaster =
            FXCollections.observableArrayList();
    private FxComponents.SearchBar reqSearch;
    private String reqStatusFilter = "ALL";
    private final List<Button> reqFilterPills = new ArrayList<>();
    private Button btnApprove, btnReject, btnSuspend, btnReactivate, btnDeleteReq;

    // Tab 2: Staff Records
    private TableView<Personnel> tblStaff;
    private FilteredList<Personnel> staffFiltered;
    private final javafx.collections.ObservableList<Personnel> staffMaster =
            FXCollections.observableArrayList();
    private FxComponents.SearchBar staffSearch;
    private Button btnEditStaff, btnDeleteStaff;

    // Tab 3: Directory
    private TableView<Personnel> tblDirectory;
    private FilteredList<Personnel> dirFiltered;
    private FxComponents.SearchBar dirSearch;

    public PersonnelAdminView(MainShellView shell) {
        this.shell = shell;
        setSpacing(14);
        buildUi();
    }

    private void buildUi() {
        HBox tabBarWrap = new HBox();
        tabBarWrap.setAlignment(Pos.CENTER_LEFT);

        HBox segBar = new HBox(4);
        segBar.getStyleClass().add("segmented-bar");
        tabReqBtn = new Button("Registration Requests");
        tabStaffBtn = new Button("Staff Records");
        tabDirBtn = new Button("Personnel Directory");
        tabReqBtn.setOnAction(e -> switchTab(0));
        tabStaffBtn.setOnAction(e -> switchTab(1));
        tabDirBtn.setOnAction(e -> switchTab(2));
        segBar.getChildren().addAll(tabReqBtn, tabStaffBtn, tabDirBtn);
        tabBarWrap.getChildren().add(segBar);

        VBox.setVgrow(tabContent, Priority.ALWAYS);
        getChildren().addAll(tabBarWrap, tabContent);

        Node p1 = buildRequestsPane();
        Node p2 = buildStaffPane();
        Node p3 = buildDirectoryPane();
        tabContent.getChildren().addAll(p1, p2, p3);

        switchTab(0);
    }

    private void switchTab(int idx) {
        activeTab = idx;
        Button[] btns = {tabReqBtn, tabStaffBtn, tabDirBtn};
        for (int i = 0; i < btns.length; i++) {
            btns[i].getStyleClass().removeAll("segmented-tab", "segmented-tab-active");
            btns[i].getStyleClass().add(i == idx ? "segmented-tab-active" : "segmented-tab");
            Node n = tabContent.getChildren().get(i);
            n.setVisible(i == idx);
            n.setManaged(i == idx);
        }
    }

    /* ==================== TAB 1: REGISTRATION REQUESTS ==================== */

    @SuppressWarnings("unchecked")
    private Node buildRequestsPane() {
        VBox card = FxComponents.card(18);
        VBox.setVgrow(card, Priority.ALWAYS);

        HBox filterRow = new HBox(8);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        reqSearch = new FxComponents.SearchBar("Search name, employee #, office, or username...");
        reqSearch.setPrefWidth(320);
        reqSearch.getField().textProperty().addListener((o, a, b) -> applyReqFilter());

        String[][] pills = {
            {"All", "ALL"}, {"Pending", "PENDING"}, {"Approved", "ACTIVE"},
            {"Rejected", "REJECTED"}, {"Suspended", "SUSPENDED"}
        };
        for (String[] p : pills) {
            Button pill = new Button(p[0]);
            pill.setUserData(p[1]);
            pill.getStyleClass().add("ALL".equals(p[1]) ? "filter-pill-active" : "filter-pill");
            pill.setOnAction(e -> {
                reqStatusFilter = (String) pill.getUserData();
                for (Button b : reqFilterPills) {
                    b.getStyleClass().removeAll("filter-pill", "filter-pill-active");
                    b.getStyleClass().add(b == pill ? "filter-pill-active" : "filter-pill");
                }
                applyReqFilter();
            });
            reqFilterPills.add(pill);
            filterRow.getChildren().add(pill);
        }

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        HBox toolbar = new HBox(10, reqSearch, sp, filterRow);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        tblRequests = new TableView<>();
        tblRequests.getStyleClass().add("modern-table");
        tblRequests.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(tblRequests, Priority.ALWAYS);
        tblRequests.setPlaceholder(FxComponents.emptyState(
                FxIcons.Kind.USERS, "No registration requests",
                "Matching personnel registration requests will appear here.", null));

        TableColumn<PersonnelRegistration, String> cName = new TableColumn<>("FULL NAME");
        cName.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getFullName())));

        TableColumn<PersonnelRegistration, String> cPos = new TableColumn<>("POSITION");
        cPos.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getPosition())));

        TableColumn<PersonnelRegistration, String> cOffice = new TableColumn<>("LTO OFFICE");
        cOffice.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getLtoOffice())));

        TableColumn<PersonnelRegistration, String> cUser = new TableColumn<>("USERNAME");
        cUser.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getUsername())));
        FxComponents.applyMonoCellFactory(cUser, false);

        TableColumn<PersonnelRegistration, String> cEmail = new TableColumn<>("EMAIL");
        cEmail.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getOfficialEmail())));

        TableColumn<PersonnelRegistration, String> cDate = new TableColumn<>("REGISTERED");
        cDate.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getRegistrationDate() != null ? dtFmt.format(d.getValue().getRegistrationDate()) : "—"));
        FxComponents.applyMonoCellFactory(cDate, false);

        TableColumn<PersonnelRegistration, String> cStatus = new TableColumn<>("STATUS");
        cStatus.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getAccountStatus())));
        cStatus.setMaxWidth(130);
        FxComponents.applyStatusCellFactory(cStatus);

        tblRequests.getColumns().addAll(cName, cPos, cOffice, cUser, cEmail, cDate, cStatus);

        reqFiltered = new FilteredList<>(reqMaster, r -> true);
        tblRequests.setItems(reqFiltered);

        // Action row
        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);

        btnApprove = FxComponents.successButton("Approve", FxIcons.Kind.CHECK);
        btnReject = FxComponents.dangerButton("Reject", FxIcons.Kind.CLOSE);
        btnSuspend = FxComponents.secondaryButton("Suspend", FxIcons.Kind.LOCK);
        btnReactivate = FxComponents.primaryButton("Reactivate", FxIcons.Kind.REFRESH);
        btnDeleteReq = FxComponents.dangerButton("Delete Rejected", FxIcons.Kind.TRASH);

        btnApprove.setOnAction(e -> handleApprovalAction("APPROVE"));
        btnReject.setOnAction(e -> handleApprovalAction("REJECT"));
        btnSuspend.setOnAction(e -> handleApprovalAction("SUSPEND"));
        btnReactivate.setOnAction(e -> handleApprovalAction("REACTIVATE"));
        btnDeleteReq.setOnAction(e -> handleApprovalAction("DELETE"));

        tblRequests.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> updateReqButtons(nv));
        updateReqButtons(null);

        actions.getChildren().addAll(btnApprove, btnReject, btnSuspend, btnReactivate, btnDeleteReq);

        card.getChildren().addAll(toolbar, tblRequests, actions);
        return card;
    }

    private void updateReqButtons(PersonnelRegistration sel) {
        if (sel == null) {
            btnApprove.setDisable(true);
            btnReject.setDisable(true);
            btnSuspend.setDisable(true);
            btnReactivate.setDisable(true);
            btnDeleteReq.setDisable(true);
            return;
        }
        String st = sel.getAccountStatus() == null ? "" : sel.getAccountStatus().toUpperCase(Locale.ROOT);
        boolean pending = "PENDING".equals(st);
        boolean active = "ACTIVE".equals(st) || "APPROVED".equals(st);
        boolean suspended = "SUSPENDED".equals(st);
        boolean rejected = "REJECTED".equals(st);

        btnApprove.setDisable(!pending);
        btnReject.setDisable(!pending);
        btnSuspend.setDisable(!active);
        btnReactivate.setDisable(!suspended);
        btnDeleteReq.setDisable(!rejected);
    }

    private void applyReqFilter() {
        String q = reqSearch.getText().toLowerCase(Locale.ROOT);
        reqFiltered.setPredicate(r -> {
            String st = r.getAccountStatus() == null ? "" : r.getAccountStatus().toUpperCase(Locale.ROOT);
            if (!"ALL".equals(reqStatusFilter)) {
                if ("ACTIVE".equals(reqStatusFilter)) {
                    if (!"ACTIVE".equals(st) && !"APPROVED".equals(st)) return false;
                } else if (!reqStatusFilter.equals(st)) {
                    return false;
                }
            }
            if (q.isEmpty()) return true;
            return contains(r.getFullName(), q)
                    || contains(r.getLtoOffice(), q)
                    || contains(r.getUsername(), q)
                    || contains(r.getPosition(), q)
                    || contains(r.getOfficialEmail(), q);
        });
    }

    private void handleApprovalAction(String action) {
        PersonnelRegistration sel = tblRequests.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        int adminId = Session.getInstance().getPersonnelId();
        var stage = shell.getApp().getPrimaryStage();

        String reason = null;
        if ("REJECT".equals(action)) {
            Optional<String> opt = FxComponents.inputDialog(stage,
                    "Reject Registration",
                    "Provide a reason for rejecting " + sel.getFullName() + "'s registration.",
                    "Reason for rejection...", "Reject Request", true);
            if (opt.isEmpty()) return;
            reason = opt.get();
        } else if ("DELETE".equals(action)) {
            if (!FxComponents.confirmDialog(stage, "Delete Rejected Registration",
                    "Permanently delete rejected request for " + sel.getFullName() + "?",
                    "Delete", true)) {
                return;
            }
        } else if ("SUSPEND".equals(action)) {
            if (!FxComponents.confirmDialog(stage, "Suspend Account",
                    "Suspend account access for " + sel.getFullName() + "?",
                    "Suspend", true)) {
                return;
            }
        }

        final String rejReason = reason;
        Task<RegistrationResult> task = new Task<>() {
            @Override
            protected RegistrationResult call() {
                return switch (action) {
                    case "APPROVE" -> approvalService.approveRegistration(sel.getRequestId(), adminId);
                    case "REJECT" -> approvalService.rejectRegistration(sel.getRequestId(), adminId, rejReason);
                    case "SUSPEND" -> approvalService.deactivateAccount(sel.getRequestId(), adminId);
                    case "REACTIVATE" -> approvalService.reactivateAccount(sel.getRequestId(), adminId);
                    case "DELETE" -> approvalService.deleteRejectedRegistration(sel.getRequestId(), adminId);
                    default -> RegistrationResult.fail("Unknown action");
                };
            }
        };

        task.setOnSucceeded(e -> {
            RegistrationResult res = task.getValue();
            if (res.isSuccess()) {
                shell.getApp().getToast().success("Success", res.getMessage());
                refresh();
                shell.refreshPendingBadge();
            } else {
                shell.getApp().getToast().error("Action Failed", res.getMessage());
            }
        });
        Thread t = new Thread(task, "tvims-approval-action");
        t.setDaemon(true);
        t.start();
    }

    /* ==================== TAB 2: STAFF RECORDS ==================== */

    @SuppressWarnings("unchecked")
    private Node buildStaffPane() {
        VBox card = FxComponents.card(18);
        VBox.setVgrow(card, Priority.ALWAYS);

        staffSearch = new FxComponents.SearchBar("Search staff by name, employee ID, position, or office...");
        staffSearch.setPrefWidth(360);
        staffSearch.getField().textProperty().addListener((o, a, b) -> applyStaffFilter());

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button btnAdd = FxComponents.primaryButton("Add Staff", FxIcons.Kind.USER_PLUS);
        btnAdd.setOnAction(e -> openStaffModal(null));

        HBox toolbar = new HBox(10, staffSearch, sp, btnAdd);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        tblStaff = new TableView<>();
        tblStaff.getStyleClass().add("modern-table");
        tblStaff.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(tblStaff, Priority.ALWAYS);
        tblStaff.setPlaceholder(FxComponents.emptyState(
                FxIcons.Kind.USERS, "No staff records",
                "Add LTO Region XI staff accounts to manage them here.", null));

        TableColumn<Personnel, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(d -> new SimpleStringProperty("#" + d.getValue().getPersonnelId()));
        cId.setMaxWidth(70);
        FxComponents.applyMonoCellFactory(cId, false);

        TableColumn<Personnel, String> cEmp = new TableColumn<>("EMPLOYEE #");
        cEmp.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getEmployeeNumber())));
        FxComponents.applyMonoCellFactory(cEmp, false);

        TableColumn<Personnel, String> cName = new TableColumn<>("FULL NAME");
        cName.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getFullName())));

        TableColumn<Personnel, String> cPos = new TableColumn<>("POSITION");
        cPos.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getPosition())));

        TableColumn<Personnel, String> cOffice = new TableColumn<>("OFFICE");
        cOffice.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getOfficeName())));

        TableColumn<Personnel, String> cRole = new TableColumn<>("ROLE");
        cRole.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getRoleName())));

        TableColumn<Personnel, String> cStatus = new TableColumn<>("STATUS");
        cStatus.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getAccountStatus())));
        cStatus.setMaxWidth(130);
        FxComponents.applyStatusCellFactory(cStatus);

        tblStaff.getColumns().addAll(cId, cEmp, cName, cPos, cOffice, cRole, cStatus);
        staffFiltered = new FilteredList<>(staffMaster, p -> true);
        tblStaff.setItems(staffFiltered);

        btnEditStaff = FxComponents.secondaryButton("Edit Details", FxIcons.Kind.EDIT);
        btnDeleteStaff = FxComponents.dangerButton("Delete Personnel", FxIcons.Kind.TRASH);
        btnEditStaff.setDisable(true);
        btnDeleteStaff.setDisable(true);

        tblStaff.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> {
            btnEditStaff.setDisable(nv == null);
            btnDeleteStaff.setDisable(nv == null);
        });

        btnEditStaff.setOnAction(e -> {
            Personnel sel = tblStaff.getSelectionModel().getSelectedItem();
            if (sel != null) openStaffModal(sel);
        });
        btnDeleteStaff.setOnAction(e -> deleteStaff());

        HBox actions = new HBox(10, btnEditStaff, btnDeleteStaff);
        actions.setAlignment(Pos.CENTER_RIGHT);

        card.getChildren().addAll(toolbar, tblStaff, actions);
        return card;
    }

    private void applyStaffFilter() {
        String q = staffSearch.getText().toLowerCase(Locale.ROOT);
        staffFiltered.setPredicate(p -> {
            if (q.isEmpty()) return true;
            return contains(p.getFullName(), q)
                    || contains(p.getEmployeeNumber(), q)
                    || contains(p.getPosition(), q)
                    || contains(p.getOfficeName(), q)
                    || contains(p.getRoleName(), q);
        });
    }

    private void deleteStaff() {
        Personnel sel = tblStaff.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (sel.getPersonnelId() == Session.getInstance().getPersonnelId()) {
            shell.getApp().getToast().warn("Protected Account", "You cannot delete your own active session account.");
            return;
        }
        boolean ok = FxComponents.confirmDialog(shell.getApp().getPrimaryStage(),
                "Delete Personnel Record",
                "Permanently delete " + sel.getFullName() + "? Accounts linked to recorded violations cannot be deleted.",
                "Delete", true);
        if (!ok) return;

        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() {
                boolean deleted = personnelService.hardDelete(sel.getPersonnelId());
                if (deleted) {
                    ServiceFactory.getActivityLogService().log(
                            Session.getInstance().getPersonnelId(), "DELETE_PERSONNEL",
                            "personnel", sel.getPersonnelId(), sel.getFullName(), "Deleted personnel record");
                }
                return deleted;
            }
        };
        task.setOnSucceeded(e -> {
            if (Boolean.TRUE.equals(task.getValue())) {
                shell.getApp().getToast().success("Personnel Deleted", sel.getFullName() + " was removed.");
                refresh();
            } else {
                shell.getApp().getToast().error("Cannot Delete",
                        "This personnel has related violation records or cannot be removed.");
            }
        });
        Thread t = new Thread(task, "tvims-delete-staff");
        t.setDaemon(true);
        t.start();
    }

    private void openStaffModal(Personnel existing) {
        boolean isEdit = existing != null;
        Stage dialog = new Stage();
        dialog.initOwner(shell.getApp().getPrimaryStage());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle(isEdit ? "Edit Staff Details" : "Register New Staff");

        VBox root = new VBox(14);
        root.setPadding(new Insets(22));
        root.setStyle("-fx-background-color: #FFFFFF;");
        root.setPrefWidth(540);

        Label title = new Label(isEdit ? "Update Staff Member" : "Add New LTO Region XI Staff");
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        Label err = new Label();
        err.getStyleClass().add("banner-error");
        err.setVisible(false);
        err.setManaged(false);
        err.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);

        TextField tfName = new TextField(isEdit ? existing.getFullName() : "");
        TextField tfEmp = new TextField(isEdit ? existing.getEmployeeNumber() : "");
        TextField tfPos = new TextField(isEdit ? existing.getPosition() : "");
        ComboBox<LtoOffice> cbOffice = new ComboBox<>();
        cbOffice.setMaxWidth(Double.MAX_VALUE);
        TextField tfEmail = new TextField(isEdit ? existing.getEmail() : "");
        TextField tfContact = new TextField(isEdit ? existing.getContactNumber() : "");
        TextField tfUser = new TextField(isEdit ? existing.getUsername() : "");
        PasswordField pfPass = new PasswordField();
        PasswordField pfConf = new PasswordField();

        try {
            List<LtoOffice> offices = RegionXiService.listOffices();
            cbOffice.getItems().setAll(offices);
            if (isEdit) {
                for (LtoOffice o : offices) {
                    if (o.getOfficeName().equalsIgnoreCase(existing.getOfficeName())) {
                        cbOffice.setValue(o);
                        break;
                    }
                }
            } else if (!offices.isEmpty()) {
                cbOffice.setValue(offices.get(0));
            }
        } catch (SQLException ignored) {
        }

        grid.add(FxComponents.formField("Full Name", tfName, true), 0, 0, 2, 1);
        grid.add(FxComponents.formField("Employee Number", tfEmp, true), 0, 1);
        grid.add(FxComponents.formField("Position / Designation", tfPos, true), 1, 1);
        grid.add(FxComponents.formField("LTO Office", cbOffice, true), 0, 2, 2, 1);
        grid.add(FxComponents.formField("Email", tfEmail, true), 0, 3);
        grid.add(FxComponents.formField("Contact Number", tfContact, true), 1, 3);

        if (!isEdit) {
            grid.add(FxComponents.formField("Username", tfUser, true), 0, 4, 2, 1);
            grid.add(FxComponents.formField("Password", pfPass, true), 0, 5);
            grid.add(FxComponents.formField("Confirm Password", pfConf, true), 1, 5);
        }

        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancel = FxComponents.secondaryButton("Cancel", null);
        Button save = FxComponents.primaryButton(isEdit ? "Save Changes" : "Register Staff", FxIcons.Kind.CHECK);
        cancel.setOnAction(e -> dialog.close());
        save.setOnAction(e -> {
            LtoOffice office = cbOffice.getValue();
            if (office == null) {
                err.setText("Please select an authorized LTO Region XI office.");
                err.setVisible(true);
                err.setManaged(true);
                return;
            }
            if (!isEdit) {
                RegistrationResult res = RegionXiService.register(
                        tfName.getText().trim(), tfEmp.getText().trim(), tfPos.getText().trim(),
                        office.getOfficeId(), tfEmail.getText().trim(), tfContact.getText().trim(),
                        tfUser.getText().trim(), pfPass.getText(), pfConf.getText(), 0, 0, 0, "");
                if (res.isSuccess()) {
                    ServiceFactory.getActivityLogService().log(
                            Session.getInstance().getPersonnelId(), "ADD_PERSONNEL",
                            "personnel", 0, null, "Registered staff: " + tfName.getText().trim());
                    shell.getApp().getToast().success("Staff Registered", "Account queued for approval.");
                    dialog.close();
                    refresh();
                    shell.refreshPendingBadge();
                } else {
                    err.setText(res.getMessage());
                    err.setVisible(true);
                    err.setManaged(true);
                }
            } else {
                Personnel upd = new Personnel();
                upd.setPersonnelId(existing.getPersonnelId());
                upd.setFullName(tfName.getText().trim());
                upd.setEmployeeNumber(tfEmp.getText().trim());
                upd.setPosition(tfPos.getText().trim());
                upd.setOfficeName(office.getOfficeName());
                upd.setEmail(tfEmail.getText().trim());
                upd.setContactNumber(tfContact.getText().trim());
                upd.setAddress(office.getRegionName() + ", " + office.getCityMunicipality());
                if (personnelService.update(upd)) {
                    try (Connection conn = DatabaseConnection.getConnection();
                         PreparedStatement ps = conn.prepareStatement(
                                 "UPDATE employees SET employee_number=?, full_name=?, position=?, office_id=?, email=?, contact_number=? WHERE personnel_id=?")) {
                        ps.setString(1, upd.getEmployeeNumber());
                        ps.setString(2, upd.getFullName());
                        ps.setString(3, upd.getPosition());
                        ps.setInt(4, office.getOfficeId());
                        ps.setString(5, upd.getEmail());
                        ps.setString(6, upd.getContactNumber());
                        ps.setInt(7, existing.getPersonnelId());
                        ps.executeUpdate();
                    } catch (SQLException ignored) {
                    }
                    ServiceFactory.getActivityLogService().log(
                            Session.getInstance().getPersonnelId(), "EDIT_PERSONNEL",
                            "personnel", existing.getPersonnelId(), existing.getFullName(), upd.getFullName());
                    shell.getApp().getToast().success("Staff Updated", upd.getFullName() + " updated.");
                    dialog.close();
                    refresh();
                } else {
                    err.setText("Failed to update personnel record.");
                    err.setVisible(true);
                    err.setManaged(true);
                }
            }
        });
        footer.getChildren().addAll(cancel, save);

        root.getChildren().addAll(title, err, grid, footer);
        Scene sc = new Scene(root);
        FxComponents.applyStylesheet(sc);
        dialog.setScene(sc);
        dialog.showAndWait();
    }

    /* ==================== TAB 3: PERSONNEL DIRECTORY ==================== */

    @SuppressWarnings("unchecked")
    private Node buildDirectoryPane() {
        VBox card = FxComponents.card(18);
        VBox.setVgrow(card, Priority.ALWAYS);

        dirSearch = new FxComponents.SearchBar("Search directory by name, office, province, city, or barangay...");
        dirSearch.setPrefWidth(400);
        dirSearch.getField().textProperty().addListener((o, a, b) -> applyDirFilter());

        HBox toolbar = new HBox(10, dirSearch);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        tblDirectory = new TableView<>();
        tblDirectory.getStyleClass().add("modern-table");
        tblDirectory.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(tblDirectory, Priority.ALWAYS);

        TableColumn<Personnel, String> cName = new TableColumn<>("FULL NAME");
        cName.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getFullName())));
        TableColumn<Personnel, String> cEmp = new TableColumn<>("EMP. NO.");
        cEmp.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getEmployeeNumber())));
        FxComponents.applyMonoCellFactory(cEmp, false);
        TableColumn<Personnel, String> cPos = new TableColumn<>("POSITION");
        cPos.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getPosition())));
        TableColumn<Personnel, String> cOff = new TableColumn<>("OFFICE");
        cOff.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getOfficeName())));
        TableColumn<Personnel, String> cProv = new TableColumn<>("PROVINCE");
        cProv.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getProvince())));
        TableColumn<Personnel, String> cCity = new TableColumn<>("CITY / MUNI");
        cCity.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getMunicipality())));
        TableColumn<Personnel, String> cBrgy = new TableColumn<>("BARANGAY");
        cBrgy.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getBarangay())));
        TableColumn<Personnel, String> cZip = new TableColumn<>("ZIP");
        cZip.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getZipCode())));
        cZip.setMaxWidth(75);
        FxComponents.applyMonoCellFactory(cZip, false);
        TableColumn<Personnel, String> cSt = new TableColumn<>("STATUS");
        cSt.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getAccountStatus())));
        cSt.setMaxWidth(120);
        FxComponents.applyStatusCellFactory(cSt);

        tblDirectory.getColumns().addAll(cName, cEmp, cPos, cOff, cProv, cCity, cBrgy, cZip, cSt);
        dirFiltered = new FilteredList<>(staffMaster, p -> true);
        tblDirectory.setItems(dirFiltered);

        card.getChildren().addAll(toolbar, tblDirectory);
        return card;
    }

    private void applyDirFilter() {
        String q = dirSearch.getText().toLowerCase(Locale.ROOT);
        dirFiltered.setPredicate(p -> {
            if (q.isEmpty()) return true;
            return contains(p.getFullName(), q)
                    || contains(p.getEmployeeNumber(), q)
                    || contains(p.getOfficeName(), q)
                    || contains(p.getProvince(), q)
                    || contains(p.getMunicipality(), q)
                    || contains(p.getBarangay(), q);
        });
    }

    @Override
    public void refresh() {
        Task<Void> task = new Task<>() {
            List<PersonnelRegistration> regs = List.of();
            List<Personnel> staff = List.of();

            @Override
            protected Void call() {
                regs = approvalService.findAllRegistrations();
                staff = personnelService.findAll();
                return null;
            }

            @Override
            protected void succeeded() {
                reqMaster.setAll(regs);
                staffMaster.setAll(staff);
                applyReqFilter();
                applyStaffFilter();
                applyDirFilter();
            }
        };
        Thread t = new Thread(task, "tvims-personnel-refresh");
        t.setDaemon(true);
        t.start();
    }

    private static String ns(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }

    private static boolean contains(String val, String q) {
        return val != null && val.toLowerCase(Locale.ROOT).contains(q);
    }
}

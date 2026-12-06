package tvmis_villegas.fx.views;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ViolationService;

/**
 * Searchable, filterable Violation Records view with payment status actions,
 * detail modal, and direct handoff to Digital T.O.P. generation.
 */
public class ViolationRecordsView extends VBox implements MainShellView.Refreshable {

    private final MainShellView shell;
    private final ViolationService violationService = ServiceFactory.getViolationService();
    private final SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");

    private final ObservableList<ViolationSummary> master = FXCollections.observableArrayList();
    private FilteredList<ViolationSummary> filtered;
    private TableView<ViolationSummary> table;

    private FxComponents.SearchBar searchBar;
    private CheckBox chkMyIssued;
    private String statusFilter = "ALL";
    private final List<Button> filterPills = new ArrayList<>();

    private Button btnMarkPaid, btnIssueTop, btnViewDetails, btnArchive;

    public ViolationRecordsView(MainShellView shell) {
        this.shell = shell;
        setSpacing(14);
        buildUi();
    }

    @SuppressWarnings("unchecked")
    private void buildUi() {
        VBox card = FxComponents.card(18);
        VBox.setVgrow(card, Priority.ALWAYS);

        searchBar = new FxComponents.SearchBar("Search by violator, license, plate, or violation type...");
        searchBar.setPrefWidth(340);
        searchBar.getField().textProperty().addListener((o, a, b) -> applyFilter());

        boolean defaultMine = Session.getInstance().isEnforcer() || Session.getInstance().isFieldOfficer();
        chkMyIssued = new CheckBox("My issued only");
        chkMyIssued.setSelected(defaultMine);
        chkMyIssued.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #334155;");
        chkMyIssued.selectedProperty().addListener((o, a, b) -> applyFilter());

        HBox pills = new HBox(6);
        pills.setAlignment(Pos.CENTER_RIGHT);
        String[][] defs = {{"All", "ALL"}, {"Unpaid", "UNPAID"}, {"Paid", "PAID"}, {"Archived", "ARCHIVED"}};
        for (String[] d : defs) {
            Button pill = new Button(d[0]);
            pill.setUserData(d[1]);
            pill.getStyleClass().add("ALL".equals(d[1]) ? "filter-pill-active" : "filter-pill");
            pill.setOnAction(e -> {
                statusFilter = (String) pill.getUserData();
                for (Button p : filterPills) {
                    p.getStyleClass().removeAll("filter-pill", "filter-pill-active");
                    p.getStyleClass().add(p == pill ? "filter-pill-active" : "filter-pill");
                }
                applyFilter();
            });
            filterPills.add(pill);
            pills.getChildren().add(pill);
        }

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        HBox toolbar = new HBox(12, searchBar, chkMyIssued, sp, pills);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        table = new TableView<>();
        table.getStyleClass().add("modern-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(FxComponents.emptyState(
                FxIcons.Kind.DOCUMENT, "No violation records found",
                "Adjust your search filter or record a new apprehension.", null));

        TableColumn<ViolationSummary, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(d -> new SimpleStringProperty("#" + d.getValue().violationId));
        cId.setMaxWidth(68);
        FxComponents.applyMonoCellFactory(cId, false);

        TableColumn<ViolationSummary, String> cViolator = new TableColumn<>("VIOLATOR");
        cViolator.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().violatorName)));

        TableColumn<ViolationSummary, String> cLic = new TableColumn<>("LICENSE NO.");
        cLic.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().licenseNumber)));
        FxComponents.applyMonoCellFactory(cLic, false);

        TableColumn<ViolationSummary, String> cPlate = new TableColumn<>("PLATE NO.");
        cPlate.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().plateNumber)));
        cPlate.setMaxWidth(110);
        FxComponents.applyMonoCellFactory(cPlate, false);

        TableColumn<ViolationSummary, String> cType = new TableColumn<>("VIOLATION");
        cType.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().typeDescription)));

        TableColumn<ViolationSummary, String> cOff = new TableColumn<>("OFFENSE");
        cOff.setCellValueFactory(d -> new SimpleStringProperty(offenseLabel(d.getValue().offenseNumber)));
        cOff.setMaxWidth(95);
        FxComponents.applyStatusCellFactory(cOff);

        TableColumn<ViolationSummary, String> cFine = new TableColumn<>("FINE");
        cFine.setCellValueFactory(d -> new SimpleStringProperty(FxComponents.formatPeso(d.getValue().fineAmount)));
        cFine.setMaxWidth(115);
        FxComponents.applyMonoCellFactory(cFine, true);

        TableColumn<ViolationSummary, String> cDate = new TableColumn<>("DATE");
        cDate.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().violationDate != null ? df.format(d.getValue().violationDate) : "—"));
        cDate.setMaxWidth(105);
        FxComponents.applyMonoCellFactory(cDate, false);

        TableColumn<ViolationSummary, String> cStatus = new TableColumn<>("STATUS");
        cStatus.setCellValueFactory(d -> new SimpleStringProperty(
                "ARCHIVED".equalsIgnoreCase(d.getValue().recordStatus)
                        ? "ARCHIVED" : ns(d.getValue().paymentStatus)));
        cStatus.setMaxWidth(115);
        FxComponents.applyStatusCellFactory(cStatus);

        table.getColumns().addAll(cId, cViolator, cLic, cPlate, cType, cOff, cFine, cDate, cStatus);
        filtered = new FilteredList<>(master, v -> true);
        table.setItems(filtered);

        btnViewDetails = FxComponents.secondaryButton("View Details", FxIcons.Kind.INFO);
        btnMarkPaid = FxComponents.successButton("Mark Paid", FxIcons.Kind.CHECK);
        btnIssueTop = FxComponents.primaryButton("Issue Digital T.O.P.", FxIcons.Kind.RECEIPT);
        btnArchive = FxComponents.dangerButton("Archive", FxIcons.Kind.ARCHIVE);

        btnViewDetails.setOnAction(e -> showDetails());
        btnMarkPaid.setOnAction(e -> markPaid());
        btnIssueTop.setOnAction(e -> issueTop());
        btnArchive.setOnAction(e -> toggleArchive());

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> updateButtons(nv));
        updateButtons(null);

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.getChildren().add(btnViewDetails);
        if (shell.isAllowed("digitop")) {
            actions.getChildren().add(btnIssueTop);
        }
        actions.getChildren().add(btnMarkPaid);
        if (Session.getInstance().isAdministrator()) {
            actions.getChildren().add(btnArchive);
        }

        card.getChildren().addAll(toolbar, table, actions);
        getChildren().add(card);
    }

    private void updateButtons(ViolationSummary sel) {
        boolean has = sel != null;
        btnViewDetails.setDisable(!has);
        btnIssueTop.setDisable(!has);
        btnMarkPaid.setDisable(!has || "PAID".equalsIgnoreCase(sel.paymentStatus));
        if (btnArchive != null) {
            btnArchive.setDisable(!has);
            if (has && "ARCHIVED".equalsIgnoreCase(sel.recordStatus)) {
                btnArchive.setText("Restore");
            } else {
                btnArchive.setText("Archive");
            }
        }
    }

    private void applyFilter() {
        String q = searchBar.getText().toLowerCase(Locale.ROOT);
        int myId = Session.getInstance().getPersonnelId();
        boolean onlyMine = chkMyIssued.isSelected();

        filtered.setPredicate(v -> {
            if (onlyMine && v.personnelId != myId) {
                return false;
            }
            boolean isArchived = "ARCHIVED".equalsIgnoreCase(v.recordStatus);
            if ("ARCHIVED".equals(statusFilter)) {
                if (!isArchived) return false;
            } else if ("PAID".equals(statusFilter)) {
                if (isArchived || !"PAID".equalsIgnoreCase(v.paymentStatus)) return false;
            } else if ("UNPAID".equals(statusFilter)) {
                if (isArchived || "PAID".equalsIgnoreCase(v.paymentStatus)) return false;
            }

            if (q.isEmpty()) return true;
            return String.valueOf(v.violationId).contains(q)
                    || contains(v.violatorName, q)
                    || contains(v.licenseNumber, q)
                    || contains(v.plateNumber, q)
                    || contains(v.typeDescription, q)
                    || contains(v.violationCode, q)
                    || contains(v.location, q);
        });
    }

    private void markPaid() {
        ViolationSummary sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!FxComponents.confirmDialog(shell.getApp().getPrimaryStage(),
                "Confirm Settlement",
                "Mark Violation #" + sel.violationId + " (" + sel.violatorName + ") as PAID?",
                "Mark Paid", false)) {
            return;
        }
        if (violationService.setPaymentStatus(sel.violationId, "PAID")) {
            ServiceFactory.getActivityLogService().log(
                    Session.getInstance().getPersonnelId(), "UPDATE", "violations",
                    sel.violationId, "UNPAID", "Marked violation PAID");
            shell.getApp().getToast().success("Payment Recorded", "Violation #" + sel.violationId + " marked PAID.");
            refresh();
        } else {
            shell.getApp().getToast().error("Update Failed", "Could not update payment status.");
        }
    }

    private void toggleArchive() {
        ViolationSummary sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        boolean archived = "ARCHIVED".equalsIgnoreCase(sel.recordStatus);
        String nextStatus = archived ? "ACTIVE" : "ARCHIVED";
        if (!FxComponents.confirmDialog(shell.getApp().getPrimaryStage(),
                archived ? "Restore Violation" : "Archive Violation",
                (archived ? "Restore" : "Archive") + " Violation #" + sel.violationId + "?",
                archived ? "Restore" : "Archive", !archived)) {
            return;
        }
        if (violationService.setArchivedStatus(sel.violationId, nextStatus)) {
            ServiceFactory.getActivityLogService().log(
                    Session.getInstance().getPersonnelId(),
                    archived ? "RESTORE" : "ARCHIVE",
                    "violations", sel.violationId, sel.recordStatus, nextStatus);
            shell.getApp().getToast().success("Status Updated",
                    "Violation #" + sel.violationId + " is now " + nextStatus + ".");
            refresh();
        }
    }

    private void issueTop() {
        ViolationSummary sel = table.getSelectionModel().getSelectedItem();
        if (sel != null) {
            shell.openDigitalTopForApprehension(sel.violationId);
        }
    }

    private void showDetails() {
        ViolationSummary s = table.getSelectionModel().getSelectedItem();
        if (s == null) return;

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(10);
        grid.setPadding(new Insets(8));

        addDetailRow(grid, 0, "Apprehension ID", "#" + s.violationId);
        addDetailRow(grid, 1, "Violator", ns(s.violatorName));
        addDetailRow(grid, 2, "License No.", ns(s.licenseNumber));
        addDetailRow(grid, 3, "Address", ns(s.violatorAddress));
        addDetailRow(grid, 4, "Vehicle Plate", ns(s.plateNumber));
        addDetailRow(grid, 5, "Vehicle Details", ns(s.vehicleType) + " — " + ns(s.vehicleMakeModel));
        addDetailRow(grid, 6, "Violation Type", ns(s.violationCode) + " — " + ns(s.typeDescription));
        addDetailRow(grid, 7, "Offense Tier", offenseLabel(s.offenseNumber) + " offense");
        addDetailRow(grid, 8, "Fine Amount", FxComponents.formatPeso(s.fineAmount));
        addDetailRow(grid, 9, "Location", ns(s.location));
        addDetailRow(grid, 10, "Apprehending Officer", ns(s.officerName));
        addDetailRow(grid, 11, "Payment / Record", ns(s.paymentStatus) + " / " + ns(s.recordStatus));
        addDetailRow(grid, 12, "Remarks", ns(s.remarks));

        FxComponents.showDetailModal(shell.getApp().getPrimaryStage(),
                "Violation #" + s.violationId + " Details", grid, 540, 480);
    }

    private void addDetailRow(GridPane g, int row, String k, String v) {
        Label lk = new Label(k);
        lk.setStyle("-fx-font-weight: bold; -fx-text-fill: #64748B; -fx-font-size: 12px;");
        Label lv = new Label(v);
        lv.setStyle("-fx-text-fill: #0F172A; -fx-font-size: 13px;");
        lv.setWrapText(true);
        g.add(lk, 0, row);
        g.add(lv, 1, row);
    }

    @Override
    public void refresh() {
        Task<List<ViolationSummary>> task = new Task<>() {
            @Override
            protected List<ViolationSummary> call() {
                return violationService.findAllWithDetails();
            }
        };
        task.setOnSucceeded(e -> {
            master.setAll(task.getValue());
            applyFilter();
        });
        Thread t = new Thread(task, "tvims-violations-load");
        t.setDaemon(true);
        t.start();
    }

    private static String offenseLabel(int n) {
        return switch (n) {
            case 1 -> "1st";
            case 2 -> "2nd";
            case 3 -> "3rd";
            default -> n + "th";
        };
    }

    private static String ns(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }

    private static boolean contains(String v, String q) {
        return v != null && v.toLowerCase(Locale.ROOT).contains(q);
    }
}

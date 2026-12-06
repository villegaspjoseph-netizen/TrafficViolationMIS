package tvmis_villegas.fx.views;

import java.io.File;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.TopPermitService;
import tvmis_villegas.service.ViolationService;
import tvmis_villegas.service.ViolatorService;
import tvmis_villegas.ui.DigitalTopController;

/**
 * Issued Digital T.O.P. Registry with search, status filtering,
 * external O.R. verification, PDF export, and detail inspection.
 */
public class DigitalTopRecordsView extends VBox implements MainShellView.Refreshable {

    private final MainShellView shell;
    private final TopPermitService topService = ServiceFactory.getTopPermitService();
    private final ViolationService vioService = ServiceFactory.getViolationService();
    private final ViolatorService violatorService = ServiceFactory.getViolatorService();
    private final DigitalTopController controller = new DigitalTopController();
    private final SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private final ObservableList<TopRecordRow> master = FXCollections.observableArrayList();
    private FilteredList<TopRecordRow> filtered;
    private TableView<TopRecordRow> table;

    private FxComponents.SearchBar searchBar;
    private String statusFilter = "ALL";
    private final List<Button> filterPills = new ArrayList<>();
    private Button btnDetails, btnOpenGen, btnVerifyOr, btnExportPdf, btnDelete;

    public DigitalTopRecordsView(MainShellView shell) {
        this.shell = shell;
        setSpacing(14);
        buildUi();
    }

    @SuppressWarnings("unchecked")
    private void buildUi() {
        VBox card = FxComponents.card(18);
        VBox.setVgrow(card, Priority.ALWAYS);

        searchBar = new FxComponents.SearchBar("Search by T.O.P. #, violator, license, plate, or office...");
        searchBar.setPrefWidth(340);
        searchBar.getField().textProperty().addListener((o, a, b) -> applyFilter());

        HBox pills = new HBox(6);
        pills.setAlignment(Pos.CENTER);
        for (String[] p : new String[][]{{"All", "ALL"}, {"Unpaid", "UNPAID"}, {"Paid / Settled", "PAID"}}) {
            Button pill = new Button(p[0]);
            pill.setUserData(p[1]);
            pill.getStyleClass().add("ALL".equals(p[1]) ? "filter-pill-active" : "filter-pill");
            pill.setOnAction(e -> {
                statusFilter = (String) pill.getUserData();
                for (Button b : filterPills) {
                    b.getStyleClass().removeAll("filter-pill", "filter-pill-active");
                    b.getStyleClass().add(b == pill ? "filter-pill-active" : "filter-pill");
                }
                applyFilter();
            });
            filterPills.add(pill);
            pills.getChildren().add(pill);
        }

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button btnNewTop = FxComponents.primaryButton("Issue New T.O.P.", FxIcons.Kind.PLUS);
        btnNewTop.setOnAction(e -> shell.navigateTo("digitop"));
        btnNewTop.setVisible(shell.isAllowed("digitop"));
        btnNewTop.setManaged(shell.isAllowed("digitop"));

        HBox toolbar = new HBox(12, searchBar, pills, sp, btnNewTop);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        table = new TableView<>();
        table.getStyleClass().add("modern-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(FxComponents.emptyState(
                FxIcons.Kind.RECEIPT, "No Digital T.O.P. records",
                "Generated Temporary Operator's Permits will appear here.", null));

        TableColumn<TopRecordRow, String> cRef = new TableColumn<>("T.O.P. #");
        cRef.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().permitNo));
        FxComponents.applyMonoCellFactory(cRef, false);

        TableColumn<TopRecordRow, String> cViolator = new TableColumn<>("VIOLATOR");
        cViolator.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().violator));

        TableColumn<TopRecordRow, String> cPlate = new TableColumn<>("PLATE");
        cPlate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().plate));
        cPlate.setMaxWidth(105);
        FxComponents.applyMonoCellFactory(cPlate, false);

        TableColumn<TopRecordRow, String> cVio = new TableColumn<>("VIOLATION");
        cVio.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().violation));

        TableColumn<TopRecordRow, String> cFine = new TableColumn<>("FINE");
        cFine.setCellValueFactory(d -> new SimpleStringProperty(FxComponents.formatPeso(d.getValue().fine)));
        cFine.setMaxWidth(115);
        FxComponents.applyMonoCellFactory(cFine, true);

        TableColumn<TopRecordRow, String> cOfficer = new TableColumn<>("OFFICER");
        cOfficer.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().officer));

        TableColumn<TopRecordRow, String> cDate = new TableColumn<>("DATE ISSUED");
        cDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().date));
        FxComponents.applyMonoCellFactory(cDate, false);

        TableColumn<TopRecordRow, String> cSt = new TableColumn<>("STATUS");
        cSt.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status));
        cSt.setMaxWidth(115);
        FxComponents.applyStatusCellFactory(cSt);

        table.getColumns().addAll(cRef, cViolator, cPlate, cVio, cFine, cOfficer, cDate, cSt);
        filtered = new FilteredList<>(master, r -> true);
        table.setItems(filtered);

        btnDetails = FxComponents.secondaryButton("View Details", FxIcons.Kind.INFO);
        btnOpenGen = FxComponents.secondaryButton("Open Preview", FxIcons.Kind.RECEIPT);
        btnExportPdf = FxComponents.secondaryButton("Export PDF", FxIcons.Kind.DOWNLOAD);
        btnVerifyOr = FxComponents.successButton("Verify Settlement (O.R.)", FxIcons.Kind.CHECK);
        btnDelete = FxComponents.dangerButton("Delete", FxIcons.Kind.TRASH);

        btnDetails.setOnAction(e -> showDetails());
        btnOpenGen.setOnAction(e -> openInGenerator());
        btnExportPdf.setOnAction(e -> exportPdf());
        btnVerifyOr.setOnAction(e -> verifySettlement());
        btnDelete.setOnAction(e -> deleteSelected());

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> updateButtons(nv));
        updateButtons(null);

        HBox actions = new HBox(10, btnDetails, btnOpenGen, btnExportPdf, btnVerifyOr);
        if (Session.getInstance().isAdministrator()) {
            actions.getChildren().add(btnDelete);
        }
        actions.setAlignment(Pos.CENTER_RIGHT);

        card.getChildren().addAll(toolbar, table, actions);
        getChildren().add(card);
    }

    private void updateButtons(TopRecordRow sel) {
        boolean has = sel != null;
        btnDetails.setDisable(!has);
        btnOpenGen.setDisable(!has || sel.apprehensionId <= 0 || !shell.isAllowed("digitop"));
        btnExportPdf.setDisable(!has || sel.apprehensionId <= 0);
        btnVerifyOr.setDisable(!has || sel.apprehensionId <= 0
                || "PAID".equalsIgnoreCase(sel.status) || "SETTLED".equalsIgnoreCase(sel.status));
        btnDelete.setDisable(!has);
    }

    private void applyFilter() {
        String q = searchBar.getText().toLowerCase(Locale.ROOT);
        filtered.setPredicate(r -> {
            if ("PAID".equals(statusFilter)) {
                if (!"PAID".equalsIgnoreCase(r.status) && !"SETTLED".equalsIgnoreCase(r.status)) return false;
            } else if ("UNPAID".equals(statusFilter)) {
                if ("PAID".equalsIgnoreCase(r.status) || "SETTLED".equalsIgnoreCase(r.status)) return false;
            }
            if (q.isEmpty()) return true;
            return contains(r.permitNo, q) || contains(r.violator, q) || contains(r.plate, q)
                    || contains(r.license, q) || contains(r.violation, q) || contains(r.office, q);
        });
    }

    private void openInGenerator() {
        TopRecordRow sel = table.getSelectionModel().getSelectedItem();
        if (sel != null && sel.apprehensionId > 0) {
            shell.openDigitalTopForApprehension(sel.apprehensionId);
        }
    }

    private void verifySettlement() {
        TopRecordRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null || sel.apprehensionId <= 0) return;

        Optional<String> orOpt = FxComponents.inputDialog(shell.getApp().getPrimaryStage(),
                "Verify External Settlement",
                "Enter the Official Receipt (O.R.) number issued for T.O.P. " + sel.permitNo + ".",
                "e.g. OR-2026-008412", "Verify Settlement", false);
        if (orOpt.isEmpty()) return;

        if (controller.verifyExternalSettlement(sel.apprehensionId, orOpt.get())) {
            shell.getApp().getToast().success("Settlement Verified",
                    sel.permitNo + " marked SETTLED (O.R. " + orOpt.get().toUpperCase(Locale.ROOT) + ").");
            refresh();
        } else {
            shell.getApp().getToast().error("Verification Failed", "Could not verify settlement.");
        }
    }

    private void exportPdf() {
        TopRecordRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null || sel.apprehensionId <= 0) return;
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Digital T.O.P. PDF");
        fc.setInitialFileName(sel.permitNo + ".pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Documents", "*.pdf"));
        File file = fc.showSaveDialog(shell.getApp().getPrimaryStage());
        if (file == null) return;
        if (controller.exportPdf(sel.apprehensionId, file)) {
            shell.getApp().getToast().success("PDF Exported", "Saved " + file.getName());
        } else {
            shell.getApp().getToast().error("Export Failed", "Could not write PDF file.");
        }
    }

    private void deleteSelected() {
        TopRecordRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!FxComponents.confirmDialog(shell.getApp().getPrimaryStage(),
                "Delete Digital T.O.P. Record",
                "Delete T.O.P. " + sel.permitNo + " (" + sel.violator + ")? This cannot be undone.",
                "Delete", true)) {
            return;
        }
        boolean ok = topService.deleteViolations(sel.permitId) && topService.delete(sel.permitId);
        if (ok) {
            shell.getApp().getToast().success("Record Deleted", sel.permitNo + " removed.");
            refresh();
        } else {
            shell.getApp().getToast().error("Delete Failed", "Could not remove T.O.P. record.");
        }
    }

    private void showDetails() {
        TopRecordRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        TopPermit p = sel.permit;

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(10);
        grid.setPadding(new Insets(8));

        addRow(grid, 0, "Permit Number", sel.permitNo);
        addRow(grid, 1, "Apprehension ID", sel.apprehensionId > 0 ? "#" + sel.apprehensionId : "—");
        addRow(grid, 2, "Violator", sel.violator);
        addRow(grid, 3, "License No.", sel.license);
        addRow(grid, 4, "Plate Number", sel.plate);
        addRow(grid, 5, "Vehicle", ns(p.getMakeAndType()));
        addRow(grid, 6, "Violation", sel.violation);
        addRow(grid, 7, "Fine Amount", FxComponents.formatPeso(sel.fine));
        addRow(grid, 8, "Location", ns(p.getPlaceApprehension()));
        addRow(grid, 9, "Issuing Officer", sel.officer);
        addRow(grid, 10, "Redemption Office", sel.office);
        addRow(grid, 11, "Payment Ref / Status", ns(p.getPaymentReference()) + " (" + sel.status + ")");

        FxComponents.showDetailModal(shell.getApp().getPrimaryStage(),
                "T.O.P. Details — " + sel.permitNo, grid, 540, 460);
    }

    private void addRow(GridPane g, int r, String k, String v) {
        Label lk = new Label(k);
        lk.setStyle("-fx-font-weight: bold; -fx-text-fill: #64748B; -fx-font-size: 12px;");
        Label lv = new Label(v);
        lv.setStyle("-fx-text-fill: #0F172A; -fx-font-size: 13px;");
        lv.setWrapText(true);
        g.add(lk, 0, r);
        g.add(lv, 1, r);
    }

    @Override
    public void refresh() {
        Task<List<TopRecordRow>> task = new Task<>() {
            @Override
            protected List<TopRecordRow> call() {
                List<TopPermit> list = topService.findAll();
                List<TopRecordRow> rows = new ArrayList<>(list.size());
                for (TopPermit p : list) {
                    int appId = -1;
                    String vioDesc = "—";
                    double fine = 0;
                    String lic = ns(p.getLicenseNumber());
                    String name = ((p.getFirstName() == null ? "" : p.getFirstName()) + " "
                            + (p.getLastName() == null ? "" : p.getLastName())).trim();
                    if (name.isEmpty()) name = "—";

                    List<Object[]> vios = topService.listViolations(p.getTopPermitId());
                    if (!vios.isEmpty()) {
                        Object[] v = vios.get(0);
                        try {
                            appId = Integer.parseInt(String.valueOf(v[0]));
                        } catch (Exception ignored) {
                        }
                        if (v[1] != null) vioDesc = String.valueOf(v[1]);
                        if (v[2] instanceof BigDecimal bd) fine = bd.doubleValue();
                        else if (v[2] instanceof Number n) fine = n.doubleValue();

                        if (appId > 0) {
                            Violation vio = vioService.findById(appId);
                            if (vio != null) {
                                Violator vl = violatorService.findById(vio.getViolatorId());
                                if (vl != null) {
                                    if (!vl.getFullName().isBlank()) name = vl.getFullName();
                                    if (!vl.getLicenseNumber().isBlank()) lic = vl.getLicenseNumber();
                                }
                            }
                        }
                    }

                    String st = (p.getPaymentStatus() == null || p.getPaymentStatus().isBlank())
                            ? "UNPAID" : p.getPaymentStatus();
                    String dateStr = p.getCreatedAt() != null ? df.format(p.getCreatedAt())
                            : (p.getApprehensionDate() != null ? p.getApprehensionDate().toString() : "—");

                    rows.add(new TopRecordRow(
                            p, p.getTopPermitId(), appId,
                            ns(p.getPermitNumber()), name, lic, ns(p.getPlateNo()),
                            vioDesc, fine, ns(p.getOfficerName()), ns(p.getRedemptionOffice()),
                            dateStr, st));
                }
                return rows;
            }
        };
        task.setOnSucceeded(e -> {
            master.setAll(task.getValue());
            applyFilter();
        });
        Thread t = new Thread(task, "tvims-top-registry");
        t.setDaemon(true);
        t.start();
    }

    private static String ns(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }

    private static boolean contains(String v, String q) {
        return v != null && v.toLowerCase(Locale.ROOT).contains(q);
    }

    private record TopRecordRow(
            TopPermit permit, int permitId, int apprehensionId,
            String permitNo, String violator, String license, String plate,
            String violation, double fine, String officer, String office,
            String date, String status) {}
}

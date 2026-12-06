package tvmis_villegas.fx.views;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.model.Violation;
import tvmis_villegas.service.ServiceFactory;

/**
 * Executive Dashboard view with role-tailored KPIs, quick action launcher,
 * and recent violations / Digital T.O.P. tables.
 */
public class DashboardView extends ScrollPane implements MainShellView.Refreshable {

    private final MainShellView shell;
    private final VBox body;

    private FxComponents.KpiCard kpiPrimary1;
    private FxComponents.KpiCard kpiPrimary2;
    private FxComponents.KpiCard kpiPrimary3;
    private FxComponents.KpiCard kpiPrimary4;

    private Label lblRegCount;
    private Label lblActiveCount;
    private Label lblRejectedCount;
    private Label lblSuspendedCount;

    private TableView<ViolationRow> tblViolations;
    private TableView<TopRow> tblTops;

    public DashboardView(MainShellView shell) {
        this.shell = shell;
        getStyleClass().add("clean-scroll");
        setFitToWidth(true);

        body = new VBox(16);
        body.setPadding(new Insets(0, 2, 12, 0));
        setContent(body);

        buildLayout();
    }

    private void buildLayout() {
        body.getChildren().clear();
        Session s = Session.getInstance();
        boolean isAdmin = s.isAdministrator();

        body.getChildren().add(buildWelcomeBanner(s, isAdmin));
        body.getChildren().add(buildPrimaryKpis(isAdmin));

        if (isAdmin) {
            body.getChildren().add(buildAdminPersonnelStrip());
        }

        body.getChildren().add(buildTablesGrid());
    }

    private Node buildWelcomeBanner(Session s, boolean isAdmin) {
        HBox banner = new HBox(16);
        banner.getStyleClass().add("card");
        banner.setPadding(new Insets(18, 22, 18, 22));
        banner.setAlignment(Pos.CENTER_LEFT);

        VBox left = new VBox(6);
        String greetingName = s.getFullName() == null || s.getFullName().isBlank()
                ? "LTO Region XI Officer" : s.getFullName();
        Label welcome = new Label("Welcome back, " + greetingName);
        welcome.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        HBox meta = new HBox(10);
        meta.setAlignment(Pos.CENTER_LEFT);
        HBox roleBadge = FxComponents.statusBadge(s.getRoleName() == null ? "STAFF" : s.getRoleName());
        roleBadge.setMinWidth(Region.USE_PREF_SIZE);
        Label officeLbl = new Label(s.getOfficeName() + " • " + s.getRegion());
        officeLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        meta.getChildren().addAll(roleBadge, officeLbl);

        left.getChildren().addAll(welcome, meta);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox quickActions = new HBox(8);
        quickActions.setAlignment(Pos.CENTER_RIGHT);
        quickActions.setMinWidth(Region.USE_PREF_SIZE);

        if (shell.isAllowed("unifiedviolators")) {
            Button btnNewApprehension = FxComponents.primaryButton("New Apprehension", FxIcons.Kind.PLUS);
            btnNewApprehension.setMinWidth(Region.USE_PREF_SIZE);
            btnNewApprehension.setOnAction(e -> shell.navigateTo("unifiedviolators"));
            quickActions.getChildren().add(btnNewApprehension);
        }
        if (shell.isAllowed("digitop")) {
            Button btnGenTop = FxComponents.secondaryButton("Digital T.O.P.", FxIcons.Kind.RECEIPT);
            btnGenTop.setMinWidth(Region.USE_PREF_SIZE);
            btnGenTop.setOnAction(e -> shell.navigateTo("digitop"));
            quickActions.getChildren().add(btnGenTop);
        }
        if (isAdmin) {
            Button btnReviewPending = FxComponents.secondaryButton("Approvals", FxIcons.Kind.USERS);
            btnReviewPending.setMinWidth(Region.USE_PREF_SIZE);
            btnReviewPending.setOnAction(e -> shell.navigateTo("personneladmin"));
            quickActions.getChildren().add(btnReviewPending);
        }

        banner.getChildren().addAll(left, spacer, quickActions);
        return banner;
    }

    private Node buildPrimaryKpis(boolean isAdmin) {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(25);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        if (isAdmin) {
            kpiPrimary1 = new FxComponents.KpiCard(
                    "Pending Approvals", "—", "Awaiting administrator review",
                    FxIcons.Kind.USERS, "#B45309", "#FFFBEB",
                    () -> shell.navigateTo("personneladmin"));
            kpiPrimary2 = new FxComponents.KpiCard(
                    "Total Apprehensions", "—", "Recorded Region XI citations",
                    FxIcons.Kind.CAR, "#0038A8", "#EFF6FF",
                    () -> shell.navigateTo("violationrecords"));
            kpiPrimary3 = new FxComponents.KpiCard(
                    "Unpaid Violations", "—", "Pending external settlement",
                    FxIcons.Kind.ALERT, "#DC2626", "#FEF2F2",
                    () -> shell.navigateTo("violationrecords"));
            kpiPrimary4 = new FxComponents.KpiCard(
                    "Issued Digital T.O.P.s", "—", "Official permits generated",
                    FxIcons.Kind.RECEIPT, "#047857", "#ECFDF5",
                    () -> shell.navigateTo("digitoprecords"));
        } else {
            kpiPrimary1 = new FxComponents.KpiCard(
                    "Violations Recorded", "—", "Your recorded citations",
                    FxIcons.Kind.CAR, "#0038A8", "#EFF6FF",
                    () -> shell.navigateTo("violationrecords"));
            kpiPrimary2 = new FxComponents.KpiCard(
                    "Unpaid Cases", "—", "Pending violator settlement",
                    FxIcons.Kind.ALERT, "#B45309", "#FFFBEB",
                    () -> shell.navigateTo("violationrecords"));
            kpiPrimary3 = new FxComponents.KpiCard(
                    "Fines Assessed (Paid)", "—", "Settled citation value",
                    FxIcons.Kind.COINS, "#047857", "#ECFDF5",
                    () -> shell.navigateTo("violationrecords"));
            kpiPrimary4 = new FxComponents.KpiCard(
                    "Digital T.O.P. Registry", "—", "Total issued T.O.P. documents",
                    FxIcons.Kind.RECEIPT, "#1D4ED8", "#EFF6FF",
                    () -> shell.navigateTo("digitoprecords"));
        }

        grid.add(kpiPrimary1, 0, 0);
        grid.add(kpiPrimary2, 1, 0);
        grid.add(kpiPrimary3, 2, 0);
        grid.add(kpiPrimary4, 3, 0);
        return grid;
    }

    private Node buildAdminPersonnelStrip() {
        HBox strip = new HBox(12);
        strip.getStyleClass().add("card-flat");
        strip.setPadding(new Insets(12, 18, 12, 18));
        strip.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Region XI Personnel Directory Summary");
        title.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        lblRegCount = metricPill("Total Staff", "—", "#0F172A");
        lblActiveCount = metricPill("Active", "—", "#047857");
        lblRejectedCount = metricPill("Rejected", "—", "#B91C1C");
        lblSuspendedCount = metricPill("Suspended", "—", "#475569");

        Button btnOpen = FxComponents.ghostButton("Manage Personnel", FxIcons.Kind.CHEVRON_RIGHT);
        btnOpen.setOnAction(e -> shell.navigateTo("personneladmin"));

        strip.getChildren().addAll(title, spacer, lblRegCount, lblActiveCount, lblRejectedCount, lblSuspendedCount, btnOpen);
        return strip;
    }

    private Label metricPill(String name, String val, String colorHex) {
        Label l = new Label(name + ": " + val);
        l.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 999px; "
                + "-fx-background-radius: 999px; -fx-padding: 4 12 4 12; -fx-font-size: 12px; "
                + "-fx-font-weight: bold; -fx-text-fill: " + colorHex + ";");
        return l;
    }

    private Node buildTablesGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        // Left: Recent Violations
        VBox leftCard = FxComponents.card(18);
        HBox lh = new HBox(10);
        lh.setAlignment(Pos.CENTER_LEFT);
        lh.getChildren().add(FxComponents.sectionHeader("Recent Violations", "Latest traffic citations logged in Region XI"));
        Region lsp = new Region();
        HBox.setHgrow(lsp, Priority.ALWAYS);
        if (shell.isAllowed("violationrecords")) {
            Button viewAll = FxComponents.ghostButton("View all", FxIcons.Kind.CHEVRON_RIGHT);
            viewAll.setOnAction(e -> shell.navigateTo("violationrecords"));
            lh.getChildren().add(viewAll);
        }

        tblViolations = buildViolationsTable();
        leftCard.getChildren().addAll(lh, tblViolations);

        // Right: Recent Digital T.O.P.s
        VBox rightCard = FxComponents.card(18);
        HBox rh = new HBox(10);
        rh.setAlignment(Pos.CENTER_LEFT);
        rh.getChildren().add(FxComponents.sectionHeader("Recent Digital T.O.P.s", "Latest issued Temporary Operator's Permits"));
        Region rsp = new Region();
        HBox.setHgrow(rsp, Priority.ALWAYS);
        if (shell.isAllowed("digitoprecords")) {
            Button viewAll = FxComponents.ghostButton("View all", FxIcons.Kind.CHEVRON_RIGHT);
            viewAll.setOnAction(e -> shell.navigateTo("digitoprecords"));
            rh.getChildren().add(viewAll);
        }

        tblTops = buildTopsTable();
        rightCard.getChildren().addAll(rh, tblTops);

        grid.add(leftCard, 0, 0);
        grid.add(rightCard, 1, 0);
        return grid;
    }

    @SuppressWarnings("unchecked")
    private TableView<ViolationRow> buildViolationsTable() {
        TableView<ViolationRow> table = new TableView<>();
        table.getStyleClass().add("modern-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(300);
        table.setPlaceholder(FxComponents.emptyState(
                FxIcons.Kind.DOCUMENT, "No recent violations",
                "Recorded apprehensions will appear here.", null));

        TableColumn<ViolationRow, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().id));
        cId.setMaxWidth(75);
        FxComponents.applyMonoCellFactory(cId, false);

        TableColumn<ViolationRow, String> cLocation = new TableColumn<>("LOCATION");
        cLocation.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().location));

        TableColumn<ViolationRow, String> cFine = new TableColumn<>("FINE");
        cFine.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().fine));
        cFine.setMaxWidth(115);
        FxComponents.applyMonoCellFactory(cFine, true);

        TableColumn<ViolationRow, String> cStatus = new TableColumn<>("STATUS");
        cStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status));
        cStatus.setMaxWidth(115);
        FxComponents.applyStatusCellFactory(cStatus);

        TableColumn<ViolationRow, String> cDate = new TableColumn<>("DATE");
        cDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().date));
        cDate.setMaxWidth(105);
        FxComponents.applyMonoCellFactory(cDate, false);

        table.getColumns().addAll(cId, cLocation, cFine, cStatus, cDate);
        return table;
    }

    @SuppressWarnings("unchecked")
    private TableView<TopRow> buildTopsTable() {
        TableView<TopRow> table = new TableView<>();
        table.getStyleClass().add("modern-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(300);
        table.setPlaceholder(FxComponents.emptyState(
                FxIcons.Kind.RECEIPT, "No T.O.P. documents",
                "Generated Digital T.O.P. records will appear here.", null));

        TableColumn<TopRow, String> cNo = new TableColumn<>("T.O.P. #");
        cNo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().permitNo));
        FxComponents.applyMonoCellFactory(cNo, false);

        TableColumn<TopRow, String> cViolator = new TableColumn<>("VIOLATOR");
        cViolator.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().violator));

        TableColumn<TopRow, String> cPlate = new TableColumn<>("PLATE");
        cPlate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().plate));
        cPlate.setMaxWidth(105);
        FxComponents.applyMonoCellFactory(cPlate, false);

        TableColumn<TopRow, String> cStatus = new TableColumn<>("STATUS");
        cStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status));
        cStatus.setMaxWidth(115);
        FxComponents.applyStatusCellFactory(cStatus);

        TableColumn<TopRow, String> cDate = new TableColumn<>("DATE");
        cDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().date));
        cDate.setMaxWidth(105);
        FxComponents.applyMonoCellFactory(cDate, false);

        table.getColumns().addAll(cNo, cViolator, cPlate, cStatus, cDate);
        return table;
    }

    @Override
    public void refresh() {
        Session s = Session.getInstance();
        boolean isAdmin = s.isAdministrator();
        int myId = s.getPersonnelId();

        Task<DashboardSnapshot> task = new Task<>() {
            @Override
            protected DashboardSnapshot call() {
                DashboardSnapshot snap = new DashboardSnapshot();
                SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");

                List<Violation> allV = ServiceFactory.getViolationService().findAll();
                List<TopPermit> allT = ServiceFactory.getTopPermitService().findAll();

                if (isAdmin) {
                    snap.pending = countAccountStatus("PENDING");
                    snap.active = countAccountStatus("ACTIVE");
                    snap.rejected = countAccountStatus("REJECTED");
                    snap.suspended = countAccountStatus("SUSPENDED");
                    snap.totalPersonnel = safeCount(() -> ServiceFactory.getPersonnelService().findAll().size());
                    snap.kpi1 = String.valueOf(snap.pending);
                    snap.kpi2 = String.valueOf(allV.size());
                    snap.kpi3 = String.valueOf(allV.stream().filter(v -> !"PAID".equalsIgnoreCase(v.getPaymentStatus())).count());
                    snap.kpi4 = String.valueOf(allT.size());
                } else {
                    List<Violation> mine = allV.stream().filter(v -> v.getPersonnelId() == myId).toList();
                    long unpaidMine = mine.stream().filter(v -> !"PAID".equalsIgnoreCase(v.getPaymentStatus())).count();
                    double paidSum = mine.stream()
                            .filter(v -> "PAID".equalsIgnoreCase(v.getPaymentStatus()))
                            .mapToDouble(Violation::getFineAmount).sum();
                    snap.kpi1 = String.valueOf(mine.size());
                    snap.kpi2 = String.valueOf(unpaidMine);
                    snap.kpi3 = FxComponents.formatPeso(paidSum);
                    snap.kpi4 = String.valueOf(allT.size());
                }

                for (Violation v : allV.stream().limit(8).toList()) {
                    snap.recentViolations.add(new ViolationRow(
                            "#" + v.getViolationId(),
                            v.getViolationLocation() == null || v.getViolationLocation().isBlank() ? "—" : v.getViolationLocation(),
                            FxComponents.formatPeso(v.getFineAmount()),
                            v.getPaymentStatus() == null ? "UNPAID" : v.getPaymentStatus(),
                            v.getViolationDate() != null ? df.format(v.getViolationDate()) : "—"
                    ));
                }

                for (TopPermit t : allT.stream().limit(8).toList()) {
                    String fullName = ((t.getFirstName() == null ? "" : t.getFirstName()) + " "
                            + (t.getLastName() == null ? "" : t.getLastName())).trim();
                    snap.recentTops.add(new TopRow(
                            t.getPermitNumber() == null ? "—" : t.getPermitNumber(),
                            fullName.isEmpty() ? "—" : fullName,
                            t.getPlateNo() == null || t.getPlateNo().isBlank() ? "—" : t.getPlateNo(),
                            t.getPaymentStatus() == null || t.getPaymentStatus().isBlank() ? "UNPAID" : t.getPaymentStatus(),
                            t.getCreatedAt() != null ? df.format(t.getCreatedAt()) : "—"
                    ));
                }
                return snap;
            }
        };

        task.setOnSucceeded(e -> {
            DashboardSnapshot snap = task.getValue();
            kpiPrimary1.setValue(snap.kpi1);
            kpiPrimary2.setValue(snap.kpi2);
            kpiPrimary3.setValue(snap.kpi3);
            kpiPrimary4.setValue(snap.kpi4);
            if (isAdmin && lblRegCount != null) {
                lblRegCount.setText("Total Staff: " + snap.totalPersonnel);
                lblActiveCount.setText("Active: " + snap.active);
                lblRejectedCount.setText("Rejected: " + snap.rejected);
                lblSuspendedCount.setText("Suspended: " + snap.suspended);
            }
            tblViolations.setItems(FXCollections.observableArrayList(snap.recentViolations));
            tblTops.setItems(FXCollections.observableArrayList(snap.recentTops));
        });

        Thread t = new Thread(task, "tvims-dashboard-load");
        t.setDaemon(true);
        t.start();
    }

    private static int countAccountStatus(String status) {
        String sql = "SELECT COUNT(*) FROM user_accounts ua "
                + "JOIN employees e ON e.employee_id = ua.employee_id "
                + "JOIN lto_offices o ON o.office_id = e.office_id "
                + "JOIN regions r ON r.region_id = o.region_id "
                + "WHERE ua.account_status = ? AND r.region_code = 'XI'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private static int safeCount(java.util.concurrent.Callable<Integer> c) {
        try {
            return c.call();
        } catch (Exception e) {
            return 0;
        }
    }

    private static final class DashboardSnapshot {
        String kpi1 = "0", kpi2 = "0", kpi3 = "0", kpi4 = "0";
        int pending, active, rejected, suspended, totalPersonnel;
        final List<ViolationRow> recentViolations = new ArrayList<>();
        final List<TopRow> recentTops = new ArrayList<>();
    }

    private record ViolationRow(String id, String location, String fine, String status, String date) {}
    private record TopRow(String permitNo, String violator, String plate, String status, String date) {}
}

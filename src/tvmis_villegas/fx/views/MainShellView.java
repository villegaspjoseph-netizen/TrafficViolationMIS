package tvmis_villegas.fx.views;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import tvmis_villegas.fx.TvmisFxApp;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.PersonnelApprovalServiceImpl;
import tvmis_villegas.service.ServiceFactory;

/**
 * Main authenticated JavaFX shell with grouped role-gated sidebar,
 * sticky top header with live session clock, and smooth card transitions.
 */
public class MainShellView extends BorderPane {

    public interface Refreshable {
        void refresh();
    }

    private static final DateTimeFormatter CLOCK_FMT =
            DateTimeFormatter.ofPattern("EEE, MMM dd, yyyy  hh:mm:ss a");

    private final TvmisFxApp app;
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Map<String, Node> viewCache = new LinkedHashMap<>();

    private StackPane contentHost;
    private Label lblPageTitle;
    private Label lblBreadcrumb;
    private Label lblClock;
    private Label lblPendingBadge;
    private Button btnRefreshView;
    private Timeline clockTimeline;
    private String currentTarget = "dashboard";

    private DashboardView dashboardView;
    private ApprehensionView apprehensionView;
    private ViolationRecordsView violationRecordsView;
    private DigitalTopView digitalTopView;
    private DigitalTopRecordsView digitalTopRecordsView;
    private PersonnelAdminView personnelAdminView;
    private ViolationFineView violationFineView;
    private AuditLogsView auditLogsView;

    public MainShellView(TvmisFxApp app) {
        this.app = app;
        ServiceFactory.init();

        getStyleClass().add("canvas");
        setLeft(buildSidebar());
        setTop(buildTopBar());

        contentHost = new StackPane();
        contentHost.getStyleClass().add("canvas");
        contentHost.setPadding(new Insets(18, 22, 20, 22));
        setCenter(contentHost);

        initViews();
        navigateTo("dashboard");
        refreshPendingBadge();
        startClock();
    }

    private void initViews() {
        dashboardView = new DashboardView(this);
        apprehensionView = new ApprehensionView(this);
        violationRecordsView = new ViolationRecordsView(this);
        digitalTopView = new DigitalTopView(this);
        digitalTopRecordsView = new DigitalTopRecordsView(this);
        personnelAdminView = new PersonnelAdminView(this);
        violationFineView = new ViolationFineView(this);
        auditLogsView = new AuditLogsView(this);

        viewCache.put("dashboard", dashboardView);
        viewCache.put("unifiedviolators", apprehensionView);
        viewCache.put("violationrecords", violationRecordsView);
        viewCache.put("digitop", digitalTopView);
        viewCache.put("digitoprecords", digitalTopRecordsView);
        viewCache.put("personneladmin", personnelAdminView);
        viewCache.put("violationfine", violationFineView);
        viewCache.put("auditlogs", auditLogsView);
    }

    private Node buildSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(258);
        sidebar.setMinWidth(258);
        sidebar.setMaxWidth(258);
        sidebar.setPadding(new Insets(16, 12, 14, 12));

        // Brand Header
        HBox brand = new HBox(11);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(4, 8, 12, 8));
        brand.getChildren().add(FxComponents.badgeView(36));

        VBox brandText = new VBox(1);
        Label sysName = new Label("TVMIS XI");
        sysName.getStyleClass().add("sidebar-brand-title");
        Label sysSub = new Label("LTO Region XI Portal");
        sysSub.getStyleClass().add("sidebar-brand-sub");
        brandText.getChildren().addAll(sysName, sysSub);
        brand.getChildren().add(brandText);

        Region div1 = new Region();
        div1.getStyleClass().add("sidebar-divider");

        VBox navList = new VBox(3);
        navList.setPadding(new Insets(4, 0, 4, 0));

        addGroup(navList, "OVERVIEW");
        addNavItem(navList, "Dashboard", "dashboard", FxIcons.Kind.DASHBOARD, false);

        if (isAllowed("unifiedviolators") || isAllowed("violationrecords")
                || isAllowed("digitop") || isAllowed("digitoprecords")) {
            addGroup(navList, "ENFORCEMENT");
            addNavItem(navList, "Traffic Apprehension", "unifiedviolators", FxIcons.Kind.CAR, false);
            addNavItem(navList, "Violation Records", "violationrecords", FxIcons.Kind.DOCUMENT, false);
            addNavItem(navList, "Digital T.O.P. Generator", "digitop", FxIcons.Kind.RECEIPT, false);
            addNavItem(navList, "Digital T.O.P. Records", "digitoprecords", FxIcons.Kind.ARCHIVE, false);
        }

        if (isAllowed("personneladmin") || isAllowed("violationfine") || isAllowed("auditlogs")) {
            addGroup(navList, "ADMINISTRATION");
            addNavItem(navList, "Personnel Administration", "personneladmin", FxIcons.Kind.USERS, true);
            addNavItem(navList, "Violation & Fine Schedule", "violationfine", FxIcons.Kind.COINS, false);
            addNavItem(navList, "Audit Logs", "auditlogs", FxIcons.Kind.HISTORY, false);
        }

        ScrollPane navScroll = new ScrollPane(navList);
        navScroll.getStyleClass().add("clean-scroll");
        navScroll.setFitToWidth(true);
        VBox.setVgrow(navScroll, Priority.ALWAYS);

        Region div2 = new Region();
        div2.getStyleClass().add("sidebar-divider");

        // User Profile Card
        Session s = Session.getInstance();
        HBox profile = new HBox(10);
        profile.getStyleClass().add("sidebar-profile");
        profile.setAlignment(Pos.CENTER_LEFT);

        Label avatar = new Label(initials(s.getFullName()));
        avatar.getStyleClass().add("avatar-circle");
        avatar.setMinSize(38, 38);
        avatar.setPrefSize(38, 38);
        avatar.setAlignment(Pos.CENTER);

        VBox userInfo = new VBox(1);
        HBox.setHgrow(userInfo, Priority.ALWAYS);
        Label uName = new Label(s.getFullName() == null || s.getFullName().isBlank() ? "Personnel" : s.getFullName());
        uName.setStyle("-fx-text-fill: #F8FAFC; -fx-font-size: 12.5px; -fx-font-weight: bold;");
        Label uRole = new Label(s.getRoleName() == null ? "Staff" : s.getRoleName());
        uRole.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 11px;");
        Label uId = new Label("ID #" + s.getPersonnelId());
        uId.setStyle("-fx-text-fill: #64748B; -fx-font-size: 10.5px; -fx-font-family: 'Consolas', monospace;");
        userInfo.getChildren().addAll(uName, uRole, uId);
        profile.getChildren().addAll(avatar, userInfo);

        Button btnLogout = new Button("Sign Out");
        btnLogout.getStyleClass().add("signout-btn");
        btnLogout.setGraphic(FxIcons.icon(FxIcons.Kind.LOGOUT, 15, "#CBD5E1"));
        btnLogout.setGraphicTextGap(8);
        btnLogout.setMaxWidth(Double.MAX_VALUE);
        btnLogout.setOnAction(e -> confirmLogout());

        sidebar.getChildren().addAll(brand, div1, navScroll, div2, profile, btnLogout);
        return sidebar;
    }

    private void addGroup(VBox parent, String labelText) {
        Label g = new Label(labelText);
        g.getStyleClass().add("sidebar-group-label");
        parent.getChildren().add(g);
    }

    private void addNavItem(VBox parent, String label, String target, FxIcons.Kind icon, boolean withPendingBadge) {
        if (!isAllowed(target)) {
            return;
        }
        Button btn = new Button();
        btn.getStyleClass().add("nav-item");
        btn.setMaxWidth(Double.MAX_VALUE);

        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        Node ic = FxIcons.icon(icon, 16, "#94A3B8");
        Label lbl = new Label(label);
        lbl.setStyle("-fx-text-fill: inherit; -fx-font-size: 13px; -fx-font-weight: bold;");
        row.getChildren().addAll(ic, lbl);

        if (withPendingBadge) {
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            lblPendingBadge = new Label("0");
            lblPendingBadge.getStyleClass().add("nav-badge");
            lblPendingBadge.setVisible(false);
            lblPendingBadge.setManaged(false);
            row.getChildren().addAll(sp, lblPendingBadge);
        }

        btn.setGraphic(row);
        btn.setUserData(icon);
        btn.setOnAction(e -> navigateTo(target));

        navButtons.put(target, btn);
        parent.getChildren().add(btn);
    }

    private Node buildTopBar() {
        HBox bar = new HBox(14);
        bar.getStyleClass().add("topbar");
        bar.setAlignment(Pos.CENTER_LEFT);

        VBox titleCol = new VBox(2);
        lblPageTitle = new Label("Executive Overview & Activity");
        lblPageTitle.getStyleClass().add("page-title");
        lblBreadcrumb = new Label("TVMIS Region XI  /  Dashboard");
        lblBreadcrumb.getStyleClass().add("page-subtitle");
        titleCol.getChildren().addAll(lblPageTitle, lblBreadcrumb);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        String officeName = Session.getInstance().getOfficeName();
        HBox officeChip = new HBox(6,
                FxIcons.icon(FxIcons.Kind.BUILDING, 13, "#0038A8"),
                new Label(officeName));
        officeChip.getStyleClass().add("office-chip");
        officeChip.setAlignment(Pos.CENTER);

        lblClock = new Label(LocalDateTime.now().format(CLOCK_FMT));
        HBox clockChip = new HBox(6,
                FxIcons.icon(FxIcons.Kind.CLOCK, 13, "#475569"),
                lblClock);
        clockChip.getStyleClass().add("clock-chip");
        clockChip.setAlignment(Pos.CENTER);

        btnRefreshView = FxComponents.secondaryButton("Refresh", FxIcons.Kind.REFRESH);
        btnRefreshView.setOnAction(e -> refreshCurrentView());

        bar.getChildren().addAll(titleCol, spacer, officeChip, clockChip, btnRefreshView);
        return bar;
    }

    public boolean isAllowed(String target) {
        Session s = Session.getInstance();
        return switch (target) {
            case "dashboard" -> true;
            case "unifiedviolators", "digitop", "violationrecords" ->
                s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer();
            case "digitoprecords" ->
                s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer() || s.isRegionalPersonnel();
            case "personneladmin", "violationfine", "auditlogs" ->
                s.isAdministrator();
            default -> false;
        };
    }

    public void navigateTo(String target) {
        if (target == null) {
            return;
        }
        if ("logout".equals(target)) {
            confirmLogout();
            return;
        }
        if ("personnelmanagement".equals(target)) {
            target = "personneladmin";
        }
        if (!isAllowed(target)) {
            app.getToast().warn("Access Restricted", "You do not have permission to open that section.");
            return;
        }
        Node view = viewCache.get(target);
        if (view == null) {
            return;
        }

        currentTarget = target;
        lblPageTitle.setText(displayName(target));
        lblBreadcrumb.setText("LTO Region XI  /  " + shortBreadcrumb(target));

        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            Button btn = entry.getValue();
            boolean active = entry.getKey().equals(target);
            btn.getStyleClass().removeAll("nav-item", "nav-item-active");
            btn.getStyleClass().add(active ? "nav-item-active" : "nav-item");
            if (btn.getGraphic() instanceof HBox row && !row.getChildren().isEmpty()
                    && btn.getUserData() instanceof FxIcons.Kind kind) {
                row.getChildren().set(0, FxIcons.icon(kind, 16, active ? "#FFFFFF" : "#94A3B8"));
            }
        }

        view.setOpacity(0);
        contentHost.getChildren().setAll(view);
        FadeTransition ft = new FadeTransition(Duration.millis(140), view);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();

        if (view instanceof Refreshable r) {
            r.refresh();
        }
    }

    public void openDigitalTopForApprehension(int apprehensionId) {
        navigateTo("digitop");
        digitalTopView.selectApprehension(apprehensionId);
    }

    public void onApprehensionSaved() {
        digitalTopView.refresh();
        violationRecordsView.refresh();
        dashboardView.refresh();
    }

    public void onTopGenerated() {
        digitalTopRecordsView.refresh();
        dashboardView.refresh();
    }

    public void refreshCurrentView() {
        Node view = viewCache.get(currentTarget);
        if (view instanceof Refreshable r) {
            r.refresh();
            app.getToast().info("Refreshed", displayName(currentTarget) + " updated.");
        }
        refreshPendingBadge();
    }

    public void refreshPendingBadge() {
        if (lblPendingBadge == null || !Session.getInstance().isAdministrator()) {
            return;
        }
        Thread t = new Thread(() -> {
            int count = new PersonnelApprovalServiceImpl().countPending();
            Platform.runLater(() -> {
                lblPendingBadge.setText(String.valueOf(count));
                lblPendingBadge.setVisible(count > 0);
                lblPendingBadge.setManaged(count > 0);
            });
        }, "tvims-pending-badge");
        t.setDaemon(true);
        t.start();
    }

    public TvmisFxApp getApp() {
        return app;
    }

    private void confirmLogout() {
        boolean ok = FxComponents.confirmDialog(
                app.getPrimaryStage(),
                "Sign Out of TVMIS",
                "Are you sure you want to end your current LTO Region XI session?",
                "Sign Out",
                false);
        if (ok) {
            stopClock();
            Session s = Session.getInstance();
            if (s.isLoggedIn()) {
                ServiceFactory.getActivityLogService().log(
                        s.getPersonnelId(), "LOGOUT", "users", s.getUserId(),
                        null, "User signed out: " + s.getUsername());
            }
            s.logout();
            app.showLogin();
        }
    }

    private void startClock() {
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            lblClock.setText(LocalDateTime.now().format(CLOCK_FMT));
            if (Session.getInstance().isExpired()) {
                stopClock();
                Session.getInstance().logout();
                app.getToast().warn("Session Expired",
                        "Signed out after " + Session.getInactivityTimeoutMinutes()
                        + " minutes of inactivity.");
                app.showLogin();
            }
        }));
        clockTimeline.setCycleCount(Animation.INDEFINITE);
        clockTimeline.play();
    }

    private void stopClock() {
        if (clockTimeline != null) {
            clockTimeline.stop();
        }
    }

    private static String displayName(String target) {
        return switch (target) {
            case "dashboard" -> "Executive Overview & Activity";
            case "unifiedviolators" -> "Traffic Apprehension Management";
            case "violationrecords" -> "Violation Records";
            case "digitop" -> "Official Digital T.O.P. Generator";
            case "digitoprecords" -> "Issued Digital T.O.P. Registry";
            case "personneladmin" -> "Personnel Administration";
            case "violationfine" -> "Violation Types & Fine Schedule";
            case "auditlogs" -> "System Security & Activity Audit Trail";
            default -> "TVMIS Portal";
        };
    }

    private static String shortBreadcrumb(String target) {
        return switch (target) {
            case "dashboard" -> "Dashboard";
            case "unifiedviolators" -> "Traffic Apprehension";
            case "violationrecords" -> "Violation Records";
            case "digitop" -> "Digital T.O.P. Generator";
            case "digitoprecords" -> "Digital T.O.P. Records";
            case "personneladmin" -> "Personnel Administration";
            case "violationfine" -> "Violation & Fine Schedule";
            case "auditlogs" -> "Audit Logs";
            default -> target;
        };
    }

    private static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "LT";
        }
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) {
            sb.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        return sb.toString();
    }
}

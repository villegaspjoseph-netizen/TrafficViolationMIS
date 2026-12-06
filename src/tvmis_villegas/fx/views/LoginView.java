package tvmis_villegas.fx.views;

import java.sql.PreparedStatement;
import java.util.Optional;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.fx.TvmisFxApp;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.images.Images;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.UserService;

/**
 * Modern split-pane JavaFX sign-in screen for TVMIS LTO Region XI.
 */
public class LoginView extends GridPane {

    private final TvmisFxApp app;

    private ComboBox<String> cmbRole;
    private TextField txtUsername;
    private PasswordField txtPasswordHidden;
    private TextField txtPasswordVisible;
    private boolean passwordShown = false;

    private Label lblErrorBanner;
    private Button btnSignIn;
    private ProgressIndicator spinner;

    public LoginView(TvmisFxApp app) {
        this.app = app;
        buildUi();
    }

    private void buildUi() {
        setMinSize(960, 640);

        ColumnConstraints colLeft = new ColumnConstraints();
        colLeft.setPercentWidth(45);
        colLeft.setHgrow(Priority.ALWAYS);

        ColumnConstraints colRight = new ColumnConstraints();
        colRight.setPercentWidth(55);
        colRight.setHgrow(Priority.ALWAYS);

        RowConstraints row = new RowConstraints();
        row.setPercentHeight(100);
        row.setVgrow(Priority.ALWAYS);

        getColumnConstraints().addAll(colLeft, colRight);
        getRowConstraints().add(row);

        add(buildHeroPane(), 0, 0);
        add(buildFormPane(), 1, 0);
    }

    private Node buildHeroPane() {
        StackPane hero = new StackPane();
        hero.getStyleClass().add("auth-hero-panel");
        hero.setMinWidth(380);
        javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle();
        clip.widthProperty().bind(hero.widthProperty());
        clip.heightProperty().bind(hero.heightProperty());
        hero.setClip(clip);

        Image bg = FxComponents.loadFxImage(Images.LOGIN_BACKGROUND);
        if (bg != null) {
            ImageView iv = new ImageView(bg);
            iv.setManaged(false);
            iv.setPreserveRatio(false);
            iv.setOpacity(0.32);
            iv.fitWidthProperty().bind(hero.widthProperty());
            iv.fitHeightProperty().bind(hero.heightProperty());
            hero.getChildren().add(iv);
        }

        Region overlay = new Region();
        overlay.setManaged(false);
        overlay.prefWidthProperty().bind(hero.widthProperty());
        overlay.prefHeightProperty().bind(hero.heightProperty());
        overlay.getStyleClass().add("auth-overlay");
        hero.getChildren().add(overlay);

        VBox content = new VBox(16);
        content.setPadding(new Insets(36, 38, 28, 38));
        content.setAlignment(Pos.TOP_LEFT);
        StackPane.setAlignment(content, Pos.TOP_LEFT);
        content.maxHeightProperty().bind(hero.heightProperty());

        // Seals / badge header
        HBox sealRow = new HBox(14);
        sealRow.setAlignment(Pos.CENTER_LEFT);
        Image seals = FxComponents.loadFxImage(Images.LTO_SEALS);
        if (seals != null) {
            ImageView sv = new ImageView(seals);
            sv.setFitHeight(52);
            sv.setPreserveRatio(true);
            sv.setSmooth(true);
            sealRow.getChildren().add(sv);
        } else {
            sealRow.getChildren().add(FxComponents.badgeView(48));
        }

        VBox agencyText = new VBox(2);
        Label rep = new Label("REPUBLIC OF THE PHILIPPINES");
        rep.setStyle("-fx-text-fill: #FCD116; -fx-font-size: 10.5px; -fx-font-weight: bold;");
        Label dept = new Label("Department of Transportation • Land Transportation Office");
        dept.setStyle("-fx-text-fill: #E2E8F0; -fx-font-size: 12px; -fx-font-weight: bold;");
        Label region = new Label("Regional Office No. XI — Davao Region");
        region.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 11.5px;");
        agencyText.getChildren().addAll(rep, dept, region);
        sealRow.getChildren().add(agencyText);

        Region topSpacer = new Region();
        VBox.setVgrow(topSpacer, Priority.ALWAYS);

        VBox headlineBox = new VBox(10);
        Label headline = new Label("Traffic Violation Management\nInformation System");
        headline.setStyle("-fx-text-fill: #FFFFFF; -fx-font-size: 28px; -fx-font-weight: bold;");
        headline.setWrapText(true);

        Label lead = new Label(
                "Authorized Region XI enforcement workbench for citation intake, "
                + "tiered penalty computation, and official Digital T.O.P. issuance.");
        lead.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 13.5px;");
        lead.setWrapText(true);
        headlineBox.getChildren().addAll(headline, lead);

        VBox pillars = new VBox(10);
        pillars.getChildren().addAll(
                pillarItem(FxIcons.Kind.SHIELD, "Role-Enforced Access",
                        "Strict personnel verification for Administrators, Field Officers, and Enforcers."),
                pillarItem(FxIcons.Kind.DOCUMENT, "Digital T.O.P. Issuance",
                        "Live A4 preview, PDF export, and automated settlement deadline tracking."),
                pillarItem(FxIcons.Kind.HISTORY, "Full Audit Accountability",
                        "Every apprehension, fine adjustment, and approval is logged to MySQL.")
        );

        Region bottomSpacer = new Region();
        VBox.setVgrow(bottomSpacer, Priority.ALWAYS);

        Label foot = new Label("LTO Region XI Official Enforcement Portal • Davao City");
        foot.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");

        content.getChildren().addAll(sealRow, topSpacer, headlineBox, pillars, bottomSpacer, foot);
        hero.getChildren().add(content);
        return hero;
    }

    private HBox pillarItem(FxIcons.Kind iconKind, String title, String desc) {
        HBox box = new HBox(12);
        box.getStyleClass().add("auth-pillar");
        box.setAlignment(Pos.CENTER_LEFT);

        StackPane ic = new StackPane(FxIcons.icon(iconKind, 17, "#93C5FD"));
        ic.setMinSize(32, 32);
        ic.setPrefSize(32, 32);
        ic.setStyle("-fx-background-color: rgba(59,130,246,0.18); -fx-background-radius: 8px;");

        VBox text = new VBox(2);
        Label t = new Label(title);
        t.setStyle("-fx-text-fill: #F8FAFC; -fx-font-size: 12.5px; -fx-font-weight: bold;");
        Label d = new Label(desc);
        d.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 11.5px;");
        d.setWrapText(true);
        text.getChildren().addAll(t, d);

        box.getChildren().addAll(ic, text);
        return box;
    }

    private Node buildFormPane() {
        StackPane right = new StackPane();
        right.setStyle("-fx-background-color: #F3F5F8;");
        right.setPadding(new Insets(36));

        VBox card = FxComponents.card(34);
        card.setMaxWidth(430);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        HBox titleRow = new HBox(12);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        titleRow.getChildren().add(FxComponents.badgeView(40));

        VBox titleCol = new VBox(2);
        Label title = new Label("Sign in to TVMIS");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Label subtitle = new Label("Enter your Region XI credentials to continue.");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748B;");
        titleCol.getChildren().addAll(title, subtitle);
        titleRow.getChildren().add(titleCol);

        lblErrorBanner = new Label();
        lblErrorBanner.getStyleClass().add("banner-error");
        lblErrorBanner.setWrapText(true);
        lblErrorBanner.setMaxWidth(Double.MAX_VALUE);
        lblErrorBanner.setVisible(false);
        lblErrorBanner.setManaged(false);

        cmbRole = new ComboBox<>();
        cmbRole.getItems().addAll(
                "Administrator",
                "LTO Field Officer",
                "LTO Traffic Enforcer",
                "LTO REGIONAL PERSONNEL"
        );
        cmbRole.setPromptText("Select assigned role");
        cmbRole.getStyleClass().add("field-input");
        cmbRole.setMaxWidth(Double.MAX_VALUE);

        txtUsername = new TextField();
        txtUsername.setPromptText("Enter your username");

        // Synced password field + show/hide toggle
        txtPasswordHidden = new PasswordField();
        txtPasswordHidden.setPromptText("Enter your password");
        txtPasswordHidden.getStyleClass().add("search-input-bare");
        HBox.setHgrow(txtPasswordHidden, Priority.ALWAYS);

        txtPasswordVisible = new TextField();
        txtPasswordVisible.setPromptText("Enter your password");
        txtPasswordVisible.getStyleClass().add("search-input-bare");
        txtPasswordVisible.setVisible(false);
        txtPasswordVisible.setManaged(false);
        HBox.setHgrow(txtPasswordVisible, Priority.ALWAYS);

        txtPasswordHidden.textProperty().bindBidirectional(txtPasswordVisible.textProperty());

        Button btnTogglePwd = new Button();
        btnTogglePwd.setGraphic(FxIcons.icon(FxIcons.Kind.EYE, 16, "#64748B"));
        btnTogglePwd.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 6;");
        btnTogglePwd.setFocusTraversable(false);
        btnTogglePwd.setOnAction(e -> {
            passwordShown = !passwordShown;
            txtPasswordVisible.setVisible(passwordShown);
            txtPasswordVisible.setManaged(passwordShown);
            txtPasswordHidden.setVisible(!passwordShown);
            txtPasswordHidden.setManaged(!passwordShown);
            btnTogglePwd.setGraphic(FxIcons.icon(
                    passwordShown ? FxIcons.Kind.EYE_OFF : FxIcons.Kind.EYE, 16, "#64748B"));
        });

        HBox pwdWrap = new HBox(4, txtPasswordHidden, txtPasswordVisible, btnTogglePwd);
        pwdWrap.getStyleClass().add("search-box");
        pwdWrap.setAlignment(Pos.CENTER_LEFT);

        Label pwdLabel = new Label("Password *");
        pwdLabel.getStyleClass().add("field-label");
        VBox pwdBox = new VBox(5, pwdLabel, pwdWrap);

        spinner = new ProgressIndicator();
        spinner.setMaxSize(18, 18);
        spinner.setVisible(false);
        spinner.setManaged(false);

        btnSignIn = FxComponents.primaryButton("Sign In", FxIcons.Kind.LOCK);
        btnSignIn.setMaxWidth(Double.MAX_VALUE);
        btnSignIn.setPrefHeight(42);
        btnSignIn.setDefaultButton(true);
        btnSignIn.setOnAction(e -> attemptLogin());

        // Enter key on inputs triggers sign-in
        txtUsername.setOnAction(e -> attemptLogin());
        txtPasswordHidden.setOnAction(e -> attemptLogin());
        txtPasswordVisible.setOnAction(e -> attemptLogin());

        HBox signUpRow = new HBox(4);
        signUpRow.setAlignment(Pos.CENTER);
        Label noAcc = new Label("New LTO Region XI personnel?");
        noAcc.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12.5px;");
        Button btnRegister = new Button("Register Account");
        btnRegister.getStyleClass().add("btn-link");
        btnRegister.setOnAction(e -> app.showSignUp());
        signUpRow.getChildren().addAll(noAcc, btnRegister);

        card.getChildren().addAll(
                titleRow,
                lblErrorBanner,
                FxComponents.formField("Assigned Role", cmbRole, true),
                FxComponents.formField("Username", txtUsername, true),
                pwdBox,
                btnSignIn,
                signUpRow
        );

        right.getChildren().add(card);
        Platform.runLater(() -> txtUsername.requestFocus());
        return right;
    }

    private void showError(String msg) {
        lblErrorBanner.setText(msg);
        lblErrorBanner.setVisible(true);
        lblErrorBanner.setManaged(true);
    }

    private void clearError() {
        lblErrorBanner.setVisible(false);
        lblErrorBanner.setManaged(false);
    }

    private void setBusy(boolean busy) {
        btnSignIn.setDisable(busy);
        btnSignIn.setText(busy ? "Signing in..." : "Sign In");
        spinner.setVisible(busy);
        spinner.setManaged(busy);
    }

    private void attemptLogin() {
        clearError();
        String role = cmbRole.getValue() == null ? "" : cmbRole.getValue().trim();
        String username = txtUsername.getText() == null ? "" : txtUsername.getText().trim();
        String password = txtPasswordHidden.getText() == null ? "" : txtPasswordHidden.getText();

        if (role.isEmpty() || username.isEmpty() || password.isEmpty()) {
            showError("Please select your role and enter both username and password.");
            return;
        }

        setBusy(true);

        Task<LoginOutcome> task = new Task<>() {
            @Override
            protected LoginOutcome call() {
                try {
                    DatabaseConnection.bootstrapDefaultAdmin();
                } catch (Exception e) {
                    return LoginOutcome.fail("Database not available: " + e.getMessage());
                }

                UserService userService = ServiceFactory.getUserService();
                Optional<Integer[]> result = userService.authenticate(username, password);
                if (result.isEmpty()) {
                    String ltoState = RegionXiService.accountStatus(username);
                    if ("PENDING".equalsIgnoreCase(ltoState)) {
                        return LoginOutcome.fail(
                                "Your registration is awaiting administrator approval. "
                                + "Please sign in again once an LTO Region XI administrator approves it.");
                    } else if ("REJECTED".equalsIgnoreCase(ltoState)) {
                        return LoginOutcome.fail("This registration was rejected by the administrator.");
                    } else if ("INACTIVE".equalsIgnoreCase(ltoState)) {
                        return LoginOutcome.fail("This account is inactive. Contact an LTO Region XI administrator.");
                    } else if ("SUSPENDED".equalsIgnoreCase(ltoState)) {
                        return LoginOutcome.fail("Your account is temporarily suspended. Contact the Administrator.");
                    }
                    return LoginOutcome.fail("Invalid username or password.");
                }

                Integer[] creds = result.get();
                int userId = creds[0];
                int personnelId = creds[1];

                if (!RegionXiService.isPersonnelAuthorized(personnelId)) {
                    return LoginOutcome.fail("Access denied. TVMIS is exclusive to approved LTO Region XI personnel.");
                }

                String fullName = userService.getFullName(personnelId);
                String roleName = userService.getRoleName(userId);

                if (!normalizeRole(role).equals(roleName)) {
                    return LoginOutcome.fail(
                            "The selected role does not match your registered role (" + roleName + "). "
                            + "Please select the role assigned to your account.");
                }

                String[] summary = RegionXiService.employeeSummary(personnelId);
                if (summary != null && summary.length >= 4) {
                    Session.getInstance().login(
                            userId, personnelId, username, fullName, roleName,
                            roleName, summary[0], 0,
                            summary[1], summary[3], "REGION XI \u2013 DAVAO REGION");
                } else {
                    Session.getInstance().login(userId, personnelId, username, fullName, roleName);
                }

                try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(
                        "UPDATE personnel SET last_login = NOW() WHERE personnel_id = ?")) {
                    ps.setInt(1, personnelId);
                    ps.executeUpdate();
                } catch (Exception ignored) {
                }

                ServiceFactory.getActivityLogService().log(
                        personnelId, "LOGIN", "users", userId, null, "User logged in: " + username);

                return LoginOutcome.ok(fullName);
            }
        };

        task.setOnSucceeded(e -> {
            setBusy(false);
            LoginOutcome outcome = task.getValue();
            if (outcome.success) {
                app.getToast().success("Welcome back", "Signed in as " + outcome.displayName);
                app.showMainShell();
            } else {
                showError(outcome.errorMessage);
            }
        });

        task.setOnFailed(e -> {
            setBusy(false);
            Throwable ex = task.getException();
            showError("Sign-in failed: " + (ex != null ? ex.getMessage() : "Unexpected error"));
        });

        Thread t = new Thread(task, "tvims-login-task");
        t.setDaemon(true);
        t.start();
    }

    private static String normalizeRole(String role) {
        if (role == null) {
            return "";
        }
        return "Administrator personnel".equals(role) ? "Administrator" : role;
    }

    private record LoginOutcome(boolean success, String displayName, String errorMessage) {
        static LoginOutcome ok(String name) {
            return new LoginOutcome(true, name, null);
        }

        static LoginOutcome fail(String msg) {
            return new LoginOutcome(false, null, msg);
        }
    }
}

package tvmis_villegas.fx.views;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import tvmis_villegas.fx.TvmisFxApp;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.region.LtoOffice;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;

/**
 * Modern JavaFX Personnel Registration portal — exclusive to LTO Region XI.
 * Preserves cascading Province -> City/Municipality -> Barangay loading,
 * editable ZIP code, office auto-assignment, and PENDING approval workflow.
 */
public class SignUpView extends BorderPane {

    private final TvmisFxApp app;
    private final List<LtoOffice> offices = new ArrayList<>();

    private TextField txtFullName;
    private TextField txtEmail;
    private TextField txtContact;
    private ComboBox<String> cmbProvince;
    private ComboBox<String> cmbCity;
    private ComboBox<String> cmbBarangay;
    private TextField txtZipCode;

    private TextField txtEmployeeId;
    private ComboBox<String> cmbPosition;
    private ComboBox<String> cmbOffice;
    private TextField txtAssignedProvince;
    private TextField txtAssignedCity;
    private TextField txtRegion;

    private TextField txtUsername;
    private PasswordField txtPassword;
    private TextField txtPasswordVisible;
    private PasswordField txtConfirmPassword;
    private ProgressBar strengthBar;
    private Label lblStrength;
    private Label lblMatch;

    private Label lblErrorBanner;
    private Button btnSubmit;
    private boolean suppressCascade;
    private boolean passwordShown;

    public SignUpView(TvmisFxApp app) {
        this.app = app;
        getStyleClass().add("canvas");
        setTop(buildTopHeader());
        setCenter(buildScrollForm());
        loadReferenceData();
    }

    private Node buildTopHeader() {
        HBox bar = new HBox(14);
        bar.getStyleClass().add("topbar");
        bar.setAlignment(Pos.CENTER_LEFT);

        bar.getChildren().add(FxComponents.badgeView(38));

        VBox titleCol = new VBox(2);
        Label title = new Label("LTO Region XI Personnel Registration");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Department of Transportation • Land Transportation Office — Davao Region");
        sub.getStyleClass().add("page-subtitle");
        titleCol.getChildren().addAll(title, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnBack = FxComponents.secondaryButton("Back to Sign In", FxIcons.Kind.LOGOUT);
        btnBack.setOnAction(e -> app.showLogin());

        bar.getChildren().addAll(titleCol, spacer, btnBack);
        return bar;
    }

    private Node buildScrollForm() {
        VBox container = new VBox(18);
        container.setMaxWidth(920);
        container.setPadding(new Insets(24, 24, 36, 24));

        lblErrorBanner = new Label();
        lblErrorBanner.getStyleClass().add("banner-error");
        lblErrorBanner.setWrapText(true);
        lblErrorBanner.setMaxWidth(Double.MAX_VALUE);
        lblErrorBanner.setVisible(false);
        lblErrorBanner.setManaged(false);

        container.getChildren().addAll(
                lblErrorBanner,
                buildPersonalCard(),
                buildOfficeCard(),
                buildCredentialsCard(),
                buildFooterCard()
        );

        HBox centerWrap = new HBox(container);
        centerWrap.setAlignment(Pos.TOP_CENTER);
        HBox.setHgrow(container, Priority.ALWAYS);

        ScrollPane scroll = new ScrollPane(centerWrap);
        scroll.getStyleClass().add("clean-scroll");
        scroll.setFitToWidth(true);
        return scroll;
    }

    private VBox buildPersonalCard() {
        VBox card = FxComponents.card(22);
        card.getChildren().add(FxComponents.sectionHeader(
                "Personal Information",
                "Enter your details as they appear on your official government IDs."));

        GridPane grid = twoColGrid();

        txtFullName = new TextField();
        txtFullName.setPromptText("e.g. Juan Dela Cruz");
        grid.add(FxComponents.formField("Full Name", txtFullName, true), 0, 0, 2, 1);

        txtEmail = new TextField();
        txtEmail.setPromptText("e.g. name@lto.gov.ph");
        grid.add(FxComponents.formField("Email Address", txtEmail, true), 0, 1);

        txtContact = new TextField();
        txtContact.setPromptText("e.g. 0917 123 4567");
        grid.add(FxComponents.formField("Contact Number", txtContact, true), 1, 1);

        cmbProvince = new ComboBox<>();
        cmbProvince.setPromptText("Select province");
        cmbProvince.setOnAction(e -> {
            if (!suppressCascade) {
                onProvinceChanged();
            }
        });
        grid.add(FxComponents.formField("Province", cmbProvince, false), 0, 2);

        cmbCity = new ComboBox<>();
        cmbCity.setPromptText("Select city / municipality");
        cmbCity.setOnAction(e -> {
            if (!suppressCascade) {
                onCityChanged();
            }
        });
        grid.add(FxComponents.formField("City / Municipality", cmbCity, false), 1, 2);

        cmbBarangay = new ComboBox<>();
        cmbBarangay.setPromptText("Select barangay");
        grid.add(FxComponents.formField("Barangay", cmbBarangay, false), 0, 3);

        txtZipCode = new TextField();
        txtZipCode.setPromptText("e.g. 8000");
        grid.add(FxComponents.formField("ZIP Code", txtZipCode, false), 1, 3);

        card.getChildren().add(grid);
        return card;
    }

    private VBox buildOfficeCard() {
        VBox card = FxComponents.card(22);
        card.getChildren().add(FxComponents.sectionHeader(
                "Office Assignment (LTO Region XI)",
                "Select your authorized office branch and designation."));

        GridPane grid = twoColGrid();

        txtEmployeeId = new TextField();
        txtEmployeeId.setPromptText("e.g. LTO-XI-2026-014");
        grid.add(FxComponents.formField("Employee ID Number", txtEmployeeId, true), 0, 0);

        cmbPosition = new ComboBox<>();
        cmbPosition.getItems().addAll("Administrator", "LTO Field Officer", "LTO Traffic Enforcer");
        cmbPosition.setPromptText("Select position / designation");
        grid.add(FxComponents.formField("Position / Designation", cmbPosition, true), 1, 0);

        cmbOffice = new ComboBox<>();
        cmbOffice.setPromptText("Select authorized Region XI office");
        cmbOffice.setOnAction(e -> onOfficeChanged());
        grid.add(FxComponents.formField("Office / Branch", cmbOffice, true), 0, 1);

        txtAssignedProvince = readOnlyField("—");
        grid.add(FxComponents.formField("Assigned Province", txtAssignedProvince, false), 1, 1);

        txtAssignedCity = readOnlyField("—");
        grid.add(FxComponents.formField("Assigned City / Municipality", txtAssignedCity, false), 0, 2);

        txtRegion = readOnlyField("REGION XI – DAVAO REGION");
        grid.add(FxComponents.formField("Region", txtRegion, false), 1, 2);

        card.getChildren().add(grid);
        return card;
    }

    private VBox buildCredentialsCard() {
        VBox card = FxComponents.card(22);
        card.getChildren().add(FxComponents.sectionHeader(
                "Account Credentials",
                "Choose a username and strong password (minimum 8 characters)."));

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(14);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(33.33);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        txtUsername = new TextField();
        txtUsername.setPromptText("4-30 characters");
        grid.add(FxComponents.formField("Username", txtUsername, true), 0, 0);

        // Password with eye toggle
        txtPassword = new PasswordField();
        txtPassword.setPromptText("At least 8 characters");
        txtPassword.getStyleClass().add("search-input-bare");
        HBox.setHgrow(txtPassword, Priority.ALWAYS);

        txtPasswordVisible = new TextField();
        txtPasswordVisible.setPromptText("At least 8 characters");
        txtPasswordVisible.getStyleClass().add("search-input-bare");
        txtPasswordVisible.setVisible(false);
        txtPasswordVisible.setManaged(false);
        HBox.setHgrow(txtPasswordVisible, Priority.ALWAYS);

        txtPassword.textProperty().bindBidirectional(txtPasswordVisible.textProperty());

        Button btnEye = new Button();
        btnEye.setGraphic(FxIcons.icon(FxIcons.Kind.EYE, 15, "#64748B"));
        btnEye.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 6;");
        btnEye.setFocusTraversable(false);
        btnEye.setOnAction(e -> {
            passwordShown = !passwordShown;
            txtPasswordVisible.setVisible(passwordShown);
            txtPasswordVisible.setManaged(passwordShown);
            txtPassword.setVisible(!passwordShown);
            txtPassword.setManaged(!passwordShown);
            btnEye.setGraphic(FxIcons.icon(
                    passwordShown ? FxIcons.Kind.EYE_OFF : FxIcons.Kind.EYE, 15, "#64748B"));
        });

        HBox pwdWrap = new HBox(4, txtPassword, txtPasswordVisible, btnEye);
        pwdWrap.getStyleClass().add("search-box");
        pwdWrap.setAlignment(Pos.CENTER_LEFT);

        Label pwdLab = new Label("Password *");
        pwdLab.getStyleClass().add("field-label");

        strengthBar = new ProgressBar(0);
        strengthBar.setMaxWidth(Double.MAX_VALUE);
        strengthBar.setPrefHeight(5);
        lblStrength = new Label("Minimum 8 characters");
        lblStrength.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

        VBox pwdCol = new VBox(5, pwdLab, pwdWrap, strengthBar, lblStrength);
        grid.add(pwdCol, 1, 0);

        txtConfirmPassword = new PasswordField();
        txtConfirmPassword.setPromptText("Re-enter password");
        lblMatch = new Label("");
        lblMatch.setStyle("-fx-font-size: 11px;");
        VBox confirmWrap = FxComponents.formField("Confirm Password", txtConfirmPassword, true);
        confirmWrap.getChildren().add(lblMatch);
        grid.add(confirmWrap, 2, 0);

        txtPassword.textProperty().addListener((obs, o, n) -> {
            updateStrength(n);
            updateMatch();
        });
        txtConfirmPassword.textProperty().addListener((obs, o, n) -> updateMatch());

        HBox notice = new HBox(10);
        notice.getStyleClass().add("banner-info");
        notice.setAlignment(Pos.CENTER_LEFT);
        notice.getChildren().add(FxIcons.icon(FxIcons.Kind.INFO, 16, "#1D4ED8"));
        Label noteText = new Label(
                "Administrator Approval Required: New accounts start in PENDING status "
                + "and cannot sign in until verified and approved by an LTO Region XI Administrator.");
        noteText.setWrapText(true);
        noteText.setStyle("-fx-text-fill: #1E3A8A; -fx-font-size: 12.5px;");
        notice.getChildren().add(noteText);

        card.getChildren().addAll(grid, notice);
        return card;
    }

    private HBox buildFooterCard() {
        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(4, 0, 0, 0));

        Label leftNote = new Label("Exclusive to authorized LTO Region XI (Davao Region) personnel.");
        leftNote.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnCancel = FxComponents.secondaryButton("Cancel", null);
        btnCancel.setOnAction(e -> app.showLogin());

        btnSubmit = FxComponents.primaryButton("Submit Registration", FxIcons.Kind.CHECK);
        btnSubmit.setPrefHeight(40);
        btnSubmit.setOnAction(e -> submit());

        footer.getChildren().addAll(leftNote, spacer, btnCancel, btnSubmit);
        return footer;
    }

    private GridPane twoColGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(14);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        c1.setHgrow(Priority.ALWAYS);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);
        return grid;
    }

    private static TextField readOnlyField(String initial) {
        TextField tf = new TextField(initial);
        tf.setEditable(false);
        tf.setFocusTraversable(false);
        tf.getStyleClass().add("field-readonly");
        return tf;
    }

    private void updateStrength(String pwd) {
        if (pwd == null || pwd.isEmpty()) {
            strengthBar.setProgress(0);
            lblStrength.setText("Minimum 8 characters");
            lblStrength.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
            return;
        }
        int score = 0;
        if (pwd.length() >= 8) score++;
        if (pwd.length() >= 12) score++;
        if (pwd.matches(".*[A-Z].*") && pwd.matches(".*[a-z].*")) score++;
        if (pwd.matches(".*\\d.*")) score++;
        if (pwd.matches(".*[^A-Za-z0-9].*")) score++;

        double progress = Math.min(1.0, score / 5.0);
        strengthBar.setProgress(progress);
        if (pwd.length() < 8) {
            strengthBar.setStyle("-fx-accent: #DC2626;");
            lblStrength.setText("Too short (need 8+ chars)");
            lblStrength.setStyle("-fx-font-size: 11px; -fx-text-fill: #DC2626;");
        } else if (score <= 2) {
            strengthBar.setStyle("-fx-accent: #F59E0B;");
            lblStrength.setText("Fair password");
            lblStrength.setStyle("-fx-font-size: 11px; -fx-text-fill: #B45309;");
        } else {
            strengthBar.setStyle("-fx-accent: #10B981;");
            lblStrength.setText("Strong password");
            lblStrength.setStyle("-fx-font-size: 11px; -fx-text-fill: #047857;");
        }
    }

    private void updateMatch() {
        String p = txtPassword.getText();
        String c = txtConfirmPassword.getText();
        if (c == null || c.isEmpty()) {
            lblMatch.setText("");
        } else if (c.equals(p)) {
            lblMatch.setText("Passwords match");
            lblMatch.setStyle("-fx-font-size: 11px; -fx-text-fill: #047857;");
        } else {
            lblMatch.setText("Passwords do not match");
            lblMatch.setStyle("-fx-font-size: 11px; -fx-text-fill: #DC2626;");
        }
    }

    private void loadReferenceData() {
        Task<Void> loader = new Task<>() {
            List<LtoOffice> loadedOffices = List.of();
            List<String> loadedProvinces = List.of();
            String regName = "REGION XI – DAVAO REGION";

            @Override
            protected Void call() throws Exception {
                loadedOffices = RegionXiService.listOffices();
                loadedProvinces = RegionXiService.listProvinces();
                regName = RegionXiService.regionName();
                return null;
            }

            @Override
            protected void succeeded() {
                offices.clear();
                offices.addAll(loadedOffices);
                cmbOffice.getItems().setAll(loadedOffices.stream().map(LtoOffice::getOfficeName).toList());
                cmbProvince.getItems().setAll(loadedProvinces);
                txtRegion.setText(regName);
                if (offices.isEmpty()) {
                    showError("No authorized LTO Region XI offices are configured in the database.");
                }
            }

            @Override
            protected void failed() {
                Throwable ex = getException();
                showError("Could not load LTO Region XI reference data: "
                        + (ex != null ? ex.getMessage() : "Database unavailable"));
            }
        };
        Thread t = new Thread(loader, "tvims-signup-loader");
        t.setDaemon(true);
        t.start();
    }

    private void onOfficeChanged() {
        String name = cmbOffice.getValue();
        LtoOffice office = findOffice(name);
        if (office == null) {
            txtAssignedProvince.setText("—");
            txtAssignedCity.setText("—");
            return;
        }
        txtAssignedProvince.setText(office.getProvince());
        txtAssignedCity.setText(office.getCityMunicipality());
        txtRegion.setText(office.getRegionName());

        try {
            suppressCascade = true;
            for (String p : cmbProvince.getItems()) {
                if (office.getProvince().equalsIgnoreCase(p)) {
                    cmbProvince.setValue(p);
                    break;
                }
            }
            int provinceId = RegionXiService.provinceIdByName(office.getProvince());
            List<String> munis = RegionXiService.listMunicipalities(provinceId);
            cmbCity.getItems().setAll(munis);
            for (String m : munis) {
                if (office.getCityMunicipality().equalsIgnoreCase(m)) {
                    cmbCity.setValue(m);
                    break;
                }
            }
            if (cmbCity.getValue() != null) {
                int muniId = RegionXiService.municipalityIdByName(provinceId, cmbCity.getValue());
                cmbBarangay.getItems().setAll(RegionXiService.listBarangays(muniId));
            } else {
                cmbBarangay.getItems().clear();
            }
        } catch (SQLException ex) {
            showError("Failed to resolve office address: " + ex.getMessage());
        } finally {
            suppressCascade = false;
        }
    }

    private void onProvinceChanged() {
        String prov = cmbProvince.getValue();
        cmbCity.getItems().clear();
        cmbCity.setValue(null);
        cmbBarangay.getItems().clear();
        cmbBarangay.setValue(null);
        if (prov == null || prov.isBlank()) {
            return;
        }
        try {
            int provId = RegionXiService.provinceIdByName(prov);
            cmbCity.getItems().setAll(RegionXiService.listMunicipalities(provId));
        } catch (SQLException ex) {
            showError("Could not load municipalities: " + ex.getMessage());
        }
    }

    private void onCityChanged() {
        String prov = cmbProvince.getValue();
        String city = cmbCity.getValue();
        cmbBarangay.getItems().clear();
        cmbBarangay.setValue(null);
        if (prov == null || prov.isBlank() || city == null || city.isBlank()) {
            return;
        }
        try {
            int provId = RegionXiService.provinceIdByName(prov);
            int muniId = RegionXiService.municipalityIdByName(provId, city);
            cmbBarangay.getItems().setAll(RegionXiService.listBarangays(muniId));
        } catch (SQLException ex) {
            showError("Could not load barangays: " + ex.getMessage());
        }
    }

    private LtoOffice findOffice(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        return offices.stream()
                .filter(o -> o.getOfficeName().equalsIgnoreCase(name.trim()))
                .findFirst()
                .orElse(null);
    }

    private void submit() {
        hideError();
        LtoOffice office = findOffice(cmbOffice.getValue());
        int officeId = office != null ? office.getOfficeId() : 0;

        String fullName = val(txtFullName);
        String empId = val(txtEmployeeId);
        String position = cmbPosition.getValue() == null ? "" : cmbPosition.getValue().trim();
        String email = val(txtEmail);
        String contact = val(txtContact);
        String username = val(txtUsername);
        String password = txtPassword.getText() == null ? "" : txtPassword.getText();
        String confirm = txtConfirmPassword.getText() == null ? "" : txtConfirmPassword.getText();
        String province = cmbProvince.getValue() == null ? "" : cmbProvince.getValue().trim();
        String city = cmbCity.getValue() == null ? "" : cmbCity.getValue().trim();
        String barangay = cmbBarangay.getValue() == null ? "" : cmbBarangay.getValue().trim();
        String zip = val(txtZipCode);

        btnSubmit.setDisable(true);
        btnSubmit.setText("Submitting...");

        Task<RegistrationResult> task = new Task<>() {
            @Override
            protected RegistrationResult call() {
                int provId = 0;
                int muniId = 0;
                int brgyId = 0;
                try {
                    if (!province.isEmpty()) {
                        provId = RegionXiService.provinceIdByName(province);
                    }
                    if (provId > 0 && !city.isEmpty()) {
                        muniId = RegionXiService.municipalityIdByName(provId, city);
                    }
                    if (muniId > 0 && !barangay.isEmpty()) {
                        brgyId = RegionXiService.barangayIdByName(muniId, barangay);
                    }
                } catch (SQLException ex) {
                    return RegistrationResult.fail("Address lookup failed: " + ex.getMessage());
                }

                return RegionXiService.register(
                        fullName, empId, position, officeId, email, contact,
                        username, password, confirm, provId, muniId, brgyId, zip);
            }
        };

        task.setOnSucceeded(e -> {
            btnSubmit.setDisable(false);
            btnSubmit.setText("Submit Registration");
            RegistrationResult res = task.getValue();
            if (res.isSuccess()) {
                app.getToast().success("Registration submitted",
                        "Your account is PENDING administrator approval.");
                app.showLogin();
            } else {
                showError(res.getMessage());
            }
        });

        task.setOnFailed(e -> {
            btnSubmit.setDisable(false);
            btnSubmit.setText("Submit Registration");
            Throwable ex = task.getException();
            showError("Registration failed: " + (ex != null ? ex.getMessage() : "Unexpected error"));
        });

        Thread t = new Thread(task, "tvims-signup-submit");
        t.setDaemon(true);
        t.start();
    }

    private static String val(TextField tf) {
        return tf.getText() == null ? "" : tf.getText().trim();
    }

    private void showError(String msg) {
        lblErrorBanner.setText(msg);
        lblErrorBanner.setVisible(true);
        lblErrorBanner.setManaged(true);
    }

    private void hideError() {
        lblErrorBanner.setVisible(false);
        lblErrorBanner.setManaged(false);
    }
}

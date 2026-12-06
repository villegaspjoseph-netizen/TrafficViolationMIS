package tvmis_villegas.fx.views;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import tvmis_villegas.dao.ViolationDaoImpl;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.dao.ViolationTypeDaoImpl;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.ViolationType;
import tvmis_villegas.model.Violator;
import tvmis_villegas.service.ApprehensionService;
import tvmis_villegas.service.ApprehensionServiceImpl;
import tvmis_villegas.service.FineCalculationService;
import tvmis_villegas.service.FineCalculationServiceImpl;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.VehicleService;
import tvmis_villegas.service.ViolationTypeService;
import tvmis_villegas.service.ViolatorService;

/**
 * Three-step Traffic Apprehension workflow in JavaFX:
 * 1. Violator Information -> 2. Vehicle Information -> 3. Record Violation.
 */
public class ApprehensionView extends VBox implements MainShellView.Refreshable {

    private final MainShellView shell;
    private final ViolatorService violatorService = ServiceFactory.getViolatorService();
    private final VehicleService vehicleService = ServiceFactory.getVehicleService();
    private final ViolationTypeService vtypeService = ServiceFactory.getViolationTypeService();
    private final FineCalculationService fineService =
            new FineCalculationServiceImpl(new ViolationDaoImpl(), new ViolationTypeDaoImpl());
    private final ApprehensionService apprehensionService =
            new ApprehensionServiceImpl(new ViolationDaoImpl(), fineService, ServiceFactory.getActivityLogService());
    private final SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private Button tab1Btn, tab2Btn, tab3Btn;
    private final StackPane stepHost = new StackPane();
    private Label lblContextPill;

    private final ObservableList<Violator> violatorsMaster = FXCollections.observableArrayList();
    private final ObservableList<ViolationType> vtypesMaster = FXCollections.observableArrayList();
    private Violator activeViolator;
    private Vehicle activeVehicle;

    // Step 1: Violator
    private int editingViolatorId = -1;
    private TextField tfVName, tfVLicense, tfVAddress, tfVContact;
    private Button btnVSave, btnVUpdate, btnVDelete;
    private TableView<Violator> tblViolators;
    private FilteredList<Violator> violatorsFiltered;
    private FxComponents.SearchBar violatorSearch;

    // Step 2: Vehicle
    private int editingVehicleId = -1;
    private ComboBox<Violator> cmbVehViolator;
    private TextField tfPlate, tfBrand, tfModel, tfColor, tfBodyType, tfYear, tfEngine, tfChassis, tfMvFile, tfClass;
    private ComboBox<String> cmbVehType, cmbFuelType;
    private Button btnVehSave, btnVehUpdate, btnVehDelete;
    private TableView<Vehicle> tblVehicles;
    private final ObservableList<Vehicle> vehiclesForViolator = FXCollections.observableArrayList();

    // Step 3: Violation
    private ComboBox<Violator> cmbAppViolator;
    private ComboBox<Vehicle> cmbAppVehicle;
    private ComboBox<ViolationType> cmbAppType;
    private TextField tfOffense, tfFine, tfLegalRef, tfLocation, tfTime;
    private DatePicker dpDate;
    private TextArea taRemarks;
    private TableView<ViolationSummary> tblRecentApp;
    private final ObservableList<ViolationSummary> recentAppList = FXCollections.observableArrayList();

    public ApprehensionView(MainShellView shell) {
        this.shell = shell;
        setSpacing(14);
        buildUi();
    }

    private void buildUi() {
        HBox topRow = new HBox(12);
        topRow.setAlignment(Pos.CENTER_LEFT);

        HBox seg = new HBox(4);
        seg.getStyleClass().add("segmented-bar");
        tab1Btn = new Button("1. Violator Information");
        tab2Btn = new Button("2. Vehicle Information");
        tab3Btn = new Button("3. Record Violation");
        tab1Btn.setOnAction(e -> switchStep(0));
        tab2Btn.setOnAction(e -> switchStep(1));
        tab3Btn.setOnAction(e -> switchStep(2));
        seg.getChildren().addAll(tab1Btn, tab2Btn, tab3Btn);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        lblContextPill = new Label("No violator selected");
        lblContextPill.getStyleClass().add("office-chip");

        topRow.getChildren().addAll(seg, sp, lblContextPill);

        VBox.setVgrow(stepHost, Priority.ALWAYS);
        stepHost.getChildren().addAll(buildStep1Violator(), buildStep2Vehicle(), buildStep3Violation());

        getChildren().addAll(topRow, stepHost);
        switchStep(0);
    }

    private void switchStep(int idx) {
        Button[] btns = {tab1Btn, tab2Btn, tab3Btn};
        for (int i = 0; i < btns.length; i++) {
            btns[i].getStyleClass().removeAll("segmented-tab", "segmented-tab-active");
            btns[i].getStyleClass().add(i == idx ? "segmented-tab-active" : "segmented-tab");
            Node n = stepHost.getChildren().get(i);
            n.setVisible(i == idx);
            n.setManaged(i == idx);
        }
        if (idx == 1 && activeViolator != null) {
            cmbVehViolator.setValue(activeViolator);
        } else if (idx == 2) {
            if (activeViolator != null) {
                cmbAppViolator.setValue(activeViolator);
                if (activeVehicle != null) {
                    cmbAppVehicle.setValue(activeVehicle);
                }
            }
            recalcFine();
        }
    }

    private void updateContextPill() {
        if (activeViolator == null) {
            lblContextPill.setText("No violator selected");
        } else if (activeVehicle == null) {
            lblContextPill.setText("Violator: " + activeViolator.getFullName() + " (" + activeViolator.getLicenseNumber() + ")");
        } else {
            lblContextPill.setText(activeViolator.getFullName() + "  •  Plate: " + activeVehicle.getPlateNumber());
        }
    }

    /* ==================== STEP 1: VIOLATOR ==================== */

    @SuppressWarnings("unchecked")
    private Node buildStep1Violator() {
        GridPane split = new GridPane();
        split.setHgap(16);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(38);
        c1.setHgrow(Priority.ALWAYS);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(62);
        c2.setHgrow(Priority.ALWAYS);
        split.getColumnConstraints().addAll(c1, c2);

        VBox formCard = FxComponents.card(20);
        formCard.getChildren().add(FxComponents.sectionHeader(
                "Violator Profile",
                "Register a new violator or select an existing record to edit."));

        tfVName = new TextField();
        tfVName.setPromptText("Full name of driver / violator");
        tfVLicense = new TextField();
        tfVLicense.setPromptText("e.g. D01-23-456789");
        tfVContact = new TextField();
        tfVContact.setPromptText("e.g. 0917 000 0000");
        tfVAddress = new TextField();
        tfVAddress.setPromptText("Complete residential address");

        btnVSave = FxComponents.primaryButton("Save Violator", FxIcons.Kind.PLUS);
        btnVUpdate = FxComponents.secondaryButton("Update", FxIcons.Kind.EDIT);
        btnVDelete = FxComponents.dangerButton("Deactivate", FxIcons.Kind.TRASH);
        Button btnVClear = FxComponents.ghostButton("Clear", null);
        Button btnNextVeh = FxComponents.successButton("Next: Vehicle", FxIcons.Kind.CHEVRON_RIGHT);

        btnVUpdate.setDisable(true);
        btnVDelete.setDisable(true);

        btnVSave.setOnAction(e -> saveViolator());
        btnVUpdate.setOnAction(e -> updateViolator());
        btnVDelete.setOnAction(e -> deactivateViolator());
        btnVClear.setOnAction(e -> clearViolatorForm());
        btnNextVeh.setOnAction(e -> switchStep(1));

        HBox row1 = new HBox(8, btnVSave, btnVUpdate, btnVClear);
        HBox row2 = new HBox(8, btnVDelete, btnNextVeh);
        row2.setAlignment(Pos.CENTER_RIGHT);

        formCard.getChildren().addAll(
                FxComponents.formField("Full Name", tfVName, true),
                FxComponents.formField("Driver's License Number", tfVLicense, true),
                FxComponents.formField("Contact Number", tfVContact, false),
                FxComponents.formField("Complete Address", tfVAddress, false),
                row1, row2
        );

        VBox tableCard = FxComponents.card(18);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        violatorSearch = new FxComponents.SearchBar("Search violators by name, license, or address...");
        violatorSearch.getField().textProperty().addListener((o, a, b) -> applyViolatorFilter());

        tblViolators = new TableView<>();
        tblViolators.getStyleClass().add("modern-table");
        tblViolators.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(tblViolators, Priority.ALWAYS);

        TableColumn<Violator, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(d -> new SimpleStringProperty("#" + d.getValue().getViolatorId()));
        cId.setMaxWidth(65);
        FxComponents.applyMonoCellFactory(cId, false);

        TableColumn<Violator, String> cName = new TableColumn<>("FULL NAME");
        cName.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getFullName())));

        TableColumn<Violator, String> cLic = new TableColumn<>("LICENSE NO.");
        cLic.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getLicenseNumber())));
        FxComponents.applyMonoCellFactory(cLic, false);

        TableColumn<Violator, String> cAddr = new TableColumn<>("ADDRESS");
        cAddr.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getAddress())));

        TableColumn<Violator, String> cSt = new TableColumn<>("STATUS");
        cSt.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isActive() ? "ACTIVE" : "INACTIVE"));
        cSt.setMaxWidth(110);
        FxComponents.applyStatusCellFactory(cSt);

        tblViolators.getColumns().addAll(cId, cName, cLic, cAddr, cSt);
        violatorsFiltered = new FilteredList<>(violatorsMaster, v -> true);
        tblViolators.setItems(violatorsFiltered);

        tblViolators.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> {
            if (nv != null) {
                editingViolatorId = nv.getViolatorId();
                activeViolator = nv;
                activeVehicle = null;
                tfVName.setText(nv.getFullName());
                tfVLicense.setText(nv.getLicenseNumber());
                tfVAddress.setText(nv.getAddress());
                tfVContact.setText(nv.getContactNumber());
                btnVSave.setDisable(true);
                btnVUpdate.setDisable(false);
                btnVDelete.setDisable(!Session.getInstance().isAdministrator());
                updateContextPill();
            }
        });

        tableCard.getChildren().addAll(violatorSearch, tblViolators);

        split.add(formCard, 0, 0);
        split.add(tableCard, 1, 0);
        GridPane.setVgrow(tableCard, Priority.ALWAYS);
        return split;
    }

    private void applyViolatorFilter() {
        String q = violatorSearch.getText().toLowerCase(Locale.ROOT);
        violatorsFiltered.setPredicate(v -> {
            if (q.isEmpty()) return true;
            return contains(v.getFullName(), q)
                    || contains(v.getLicenseNumber(), q)
                    || contains(v.getAddress(), q);
        });
    }

    private void saveViolator() {
        String name = tfVName.getText().trim();
        String lic = tfVLicense.getText().trim();
        String addr = tfVAddress.getText().trim();
        String contact = tfVContact.getText().trim();
        if (name.isEmpty() || lic.isEmpty()) {
            shell.getApp().getToast().warn("Missing Fields", "Full Name and Driver's License Number are required.");
            return;
        }
        if (violatorService.licenseExists(lic, 0)) {
            shell.getApp().getToast().error("Duplicate License", "That license number is already registered.");
            return;
        }
        if (violatorService.save(name, lic, addr, contact)) {
            shell.getApp().getToast().success("Violator Saved", name + " registered.");
            Violator saved = violatorService.findByLicense(lic);
            activeViolator = saved;
            activeVehicle = null;
            updateContextPill();
            refreshViolators();
        } else {
            shell.getApp().getToast().error("Save Failed", "Could not register violator.");
        }
    }

    private void updateViolator() {
        if (editingViolatorId <= 0) return;
        String name = tfVName.getText().trim();
        String lic = tfVLicense.getText().trim();
        String addr = tfVAddress.getText().trim();
        String contact = tfVContact.getText().trim();
        if (name.isEmpty() || lic.isEmpty()) {
            shell.getApp().getToast().warn("Missing Fields", "Full Name and License Number are required.");
            return;
        }
        if (violatorService.update(editingViolatorId, name, lic, addr, contact, true)) {
            shell.getApp().getToast().success("Violator Updated", name + " updated.");
            refreshViolators();
        } else {
            shell.getApp().getToast().error("Update Failed", "License number may conflict with another record.");
        }
    }

    private void deactivateViolator() {
        if (editingViolatorId <= 0) return;
        if (!FxComponents.confirmDialog(shell.getApp().getPrimaryStage(),
                "Deactivate Violator", "Mark this violator record inactive?", "Deactivate", true)) {
            return;
        }
        if (violatorService.deactivate(editingViolatorId)) {
            shell.getApp().getToast().info("Deactivated", "Violator record deactivated.");
            clearViolatorForm();
            refreshViolators();
        }
    }

    private void clearViolatorForm() {
        editingViolatorId = -1;
        tfVName.clear();
        tfVLicense.clear();
        tfVAddress.clear();
        tfVContact.clear();
        btnVSave.setDisable(false);
        btnVUpdate.setDisable(true);
        btnVDelete.setDisable(true);
        tblViolators.getSelectionModel().clearSelection();
    }

    /* ==================== STEP 2: VEHICLE ==================== */

    @SuppressWarnings("unchecked")
    private Node buildStep2Vehicle() {
        VBox wrapper = new VBox(14);

        VBox formCard = FxComponents.card(18);
        cmbVehViolator = new ComboBox<>(violatorsMaster);
        cmbVehViolator.setPromptText("Select registered violator");
        cmbVehViolator.setConverter(violatorConverter());
        cmbVehViolator.setOnAction(e -> {
            Violator v = cmbVehViolator.getValue();
            activeViolator = v;
            activeVehicle = null;
            updateContextPill();
            loadVehiclesFor(v != null ? v.getViolatorId() : -1, vehiclesForViolator);
        });

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(25);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        tfPlate = new TextField(); tfPlate.setPromptText("e.g. ABC 1234");
        cmbVehType = new ComboBox<>();
        cmbVehType.getItems().addAll("MOTORCYCLE", "CAR", "TRUCK", "BUS", "VAN", "SUV", "TRICYCLE");
        cmbVehType.setValue("MOTORCYCLE");
        tfBrand = new TextField(); tfBrand.setPromptText("e.g. Honda");
        tfModel = new TextField(); tfModel.setPromptText("e.g. Click 125");
        tfColor = new TextField(); tfColor.setPromptText("e.g. White");
        tfBodyType = new TextField(); tfBodyType.setPromptText("e.g. Sedan / MC");
        tfYear = new TextField(); tfYear.setPromptText("e.g. 2024");
        tfMvFile = new TextField(); tfMvFile.setPromptText("MV File No.");
        tfEngine = new TextField(); tfEngine.setPromptText("Engine No.");
        tfChassis = new TextField(); tfChassis.setPromptText("Chassis No.");
        cmbFuelType = new ComboBox<>();
        cmbFuelType.getItems().addAll("GASOLINE", "DIESEL", "ELECTRIC", "HYBRID");
        cmbFuelType.setValue("GASOLINE");
        tfClass = new TextField(); tfClass.setPromptText("Private / For Hire");

        grid.add(FxComponents.formField("Plate Number", tfPlate, true), 0, 0);
        grid.add(FxComponents.formField("Vehicle Type", cmbVehType, true), 1, 0);
        grid.add(FxComponents.formField("Brand / Make", tfBrand, false), 2, 0);
        grid.add(FxComponents.formField("Model", tfModel, false), 3, 0);

        grid.add(FxComponents.formField("Color", tfColor, false), 0, 1);
        grid.add(FxComponents.formField("Body Type", tfBodyType, false), 1, 1);
        grid.add(FxComponents.formField("Year Model", tfYear, false), 2, 1);
        grid.add(FxComponents.formField("MV File No.", tfMvFile, false), 3, 1);

        grid.add(FxComponents.formField("Engine No.", tfEngine, false), 0, 2);
        grid.add(FxComponents.formField("Chassis No.", tfChassis, false), 1, 2);
        grid.add(FxComponents.formField("Fuel Type", cmbFuelType, false), 2, 2);
        grid.add(FxComponents.formField("Classification", tfClass, false), 3, 2);

        btnVehSave = FxComponents.primaryButton("Save Vehicle", FxIcons.Kind.PLUS);
        btnVehUpdate = FxComponents.secondaryButton("Update Vehicle", FxIcons.Kind.EDIT);
        btnVehDelete = FxComponents.dangerButton("Deactivate", FxIcons.Kind.TRASH);
        Button btnVehClear = FxComponents.ghostButton("Clear", null);
        Button btnNextApp = FxComponents.successButton("Next: Record Violation", FxIcons.Kind.CHEVRON_RIGHT);
        btnVehUpdate.setDisable(true);
        btnVehDelete.setDisable(true);

        btnVehSave.setOnAction(e -> saveVehicle());
        btnVehUpdate.setOnAction(e -> updateVehicle());
        btnVehDelete.setOnAction(e -> deactivateVehicle());
        btnVehClear.setOnAction(e -> clearVehicleForm());
        btnNextApp.setOnAction(e -> switchStep(2));

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox btnBar = new HBox(10, btnVehSave, btnVehUpdate, btnVehDelete, btnVehClear, sp, btnNextApp);
        btnBar.setAlignment(Pos.CENTER_LEFT);

        formCard.getChildren().addAll(
                FxComponents.formField("Registered Violator (Owner / Driver)", cmbVehViolator, true),
                grid, btnBar);

        VBox tableCard = FxComponents.card(16);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        tblVehicles = new TableView<>(vehiclesForViolator);
        tblVehicles.getStyleClass().add("modern-table");
        tblVehicles.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tblVehicles.setPrefHeight(220);
        VBox.setVgrow(tblVehicles, Priority.ALWAYS);

        TableColumn<Vehicle, String> cPlate = new TableColumn<>("PLATE NO.");
        cPlate.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getPlateNumber())));
        FxComponents.applyMonoCellFactory(cPlate, false);
        TableColumn<Vehicle, String> cType = new TableColumn<>("TYPE");
        cType.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getVehicleType())));
        TableColumn<Vehicle, String> cMake = new TableColumn<>("MAKE / MODEL");
        cMake.setCellValueFactory(d -> new SimpleStringProperty((ns(d.getValue().getBrand()) + " " + ns(d.getValue().getModel())).trim()));
        TableColumn<Vehicle, String> cColor = new TableColumn<>("COLOR");
        cColor.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getColor())));
        TableColumn<Vehicle, String> cMv = new TableColumn<>("MV FILE NO.");
        cMv.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getMvFileNo())));
        FxComponents.applyMonoCellFactory(cMv, false);

        tblVehicles.getColumns().addAll(cPlate, cType, cMake, cColor, cMv);
        tblVehicles.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> {
            if (nv != null) {
                editingVehicleId = nv.getVehicleId();
                activeVehicle = nv;
                tfPlate.setText(nv.getPlateNumber());
                cmbVehType.setValue(nv.getVehicleType());
                tfBrand.setText(nv.getBrand());
                tfModel.setText(nv.getModel());
                tfColor.setText(nv.getColor());
                tfBodyType.setText(nv.getBodyType());
                tfYear.setText(nv.getYearModel());
                tfEngine.setText(nv.getEngineNo());
                tfChassis.setText(nv.getChassisNo());
                tfMvFile.setText(nv.getMvFileNo());
                cmbFuelType.setValue(nv.getFuelType());
                tfClass.setText(nv.getClassification());
                btnVehSave.setDisable(true);
                btnVehUpdate.setDisable(false);
                btnVehDelete.setDisable(!Session.getInstance().isAdministrator());
                updateContextPill();
            }
        });

        tableCard.getChildren().addAll(
                FxComponents.sectionHeader("Vehicles Registered to Selected Violator", null),
                tblVehicles);

        wrapper.getChildren().addAll(formCard, tableCard);
        ScrollPane sc = new ScrollPane(wrapper);
        sc.getStyleClass().add("clean-scroll");
        sc.setFitToWidth(true);
        return sc;
    }

    private void saveVehicle() {
        Violator v = cmbVehViolator.getValue();
        if (v == null) {
            shell.getApp().getToast().warn("Select Violator", "Please select a violator first.");
            return;
        }
        String plate = tfPlate.getText().trim();
        if (plate.isEmpty()) {
            shell.getApp().getToast().warn("Missing Plate", "Plate number is required.");
            return;
        }
        if (vehicleService.plateExists(plate, 0)) {
            shell.getApp().getToast().error("Duplicate Plate", "Plate number already exists.");
            return;
        }
        boolean ok = vehicleService.save(
                v.getViolatorId(), plate,
                cmbVehType.getValue(), tfBrand.getText(), tfModel.getText(),
                tfColor.getText(), tfBodyType.getText(), tfYear.getText(),
                tfEngine.getText(), tfChassis.getText(), tfMvFile.getText(),
                cmbFuelType.getValue(), tfClass.getText());
        if (ok) {
            shell.getApp().getToast().success("Vehicle Saved", "Plate " + plate.toUpperCase(Locale.ROOT) + " linked.");
            activeVehicle = vehicleService.findByPlate(plate.toUpperCase(Locale.ROOT));
            updateContextPill();
            loadVehiclesFor(v.getViolatorId(), vehiclesForViolator);
            clearVehicleForm();
        } else {
            shell.getApp().getToast().error("Save Failed", "Could not register vehicle.");
        }
    }

    private void updateVehicle() {
        Violator v = cmbVehViolator.getValue();
        if (v == null || editingVehicleId <= 0) return;
        boolean ok = vehicleService.update(
                editingVehicleId, v.getViolatorId(), tfPlate.getText().trim(),
                cmbVehType.getValue(), tfBrand.getText(), tfModel.getText(),
                tfColor.getText(), tfBodyType.getText(), tfYear.getText(),
                tfEngine.getText(), tfChassis.getText(), tfMvFile.getText(),
                cmbFuelType.getValue(), tfClass.getText(), true);
        if (ok) {
            shell.getApp().getToast().success("Vehicle Updated", "Vehicle details updated.");
            loadVehiclesFor(v.getViolatorId(), vehiclesForViolator);
        } else {
            shell.getApp().getToast().error("Update Failed", "Could not update vehicle.");
        }
    }

    private void deactivateVehicle() {
        Violator v = cmbVehViolator.getValue();
        if (v == null || editingVehicleId <= 0) return;
        if (vehicleService.deactivate(editingVehicleId)) {
            shell.getApp().getToast().info("Deactivated", "Vehicle deactivated.");
            clearVehicleForm();
            loadVehiclesFor(v.getViolatorId(), vehiclesForViolator);
        }
    }

    private void clearVehicleForm() {
        editingVehicleId = -1;
        tfPlate.clear(); tfBrand.clear(); tfModel.clear(); tfColor.clear();
        tfBodyType.clear(); tfYear.clear(); tfEngine.clear(); tfChassis.clear();
        tfMvFile.clear(); tfClass.clear();
        btnVehSave.setDisable(false);
        btnVehUpdate.setDisable(true);
        btnVehDelete.setDisable(true);
        tblVehicles.getSelectionModel().clearSelection();
    }

    /* ==================== STEP 3: RECORD VIOLATION ==================== */

    @SuppressWarnings("unchecked")
    private Node buildStep3Violation() {
        VBox wrapper = new VBox(14);
        VBox formCard = FxComponents.card(18);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(33.33);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        cmbAppViolator = new ComboBox<>(violatorsMaster);
        cmbAppViolator.setPromptText("Select violator");
        cmbAppViolator.setConverter(violatorConverter());
        cmbAppViolator.setOnAction(e -> {
            Violator v = cmbAppViolator.getValue();
            ObservableList<Vehicle> list = FXCollections.observableArrayList();
            cmbAppVehicle.setItems(list);
            if (v != null) {
                loadVehiclesFor(v.getViolatorId(), list);
            }
            recalcFine();
        });

        cmbAppVehicle = new ComboBox<>();
        cmbAppVehicle.setPromptText("Select vehicle (optional)");
        cmbAppVehicle.setConverter(new StringConverter<>() {
            @Override public String toString(Vehicle ve) {
                return ve == null ? "" : ve.getPlateNumber() + " — " + ve.getBrand() + " " + ve.getModel();
            }
            @Override public Vehicle fromString(String s) { return null; }
        });

        cmbAppType = new ComboBox<>(vtypesMaster);
        cmbAppType.setPromptText("Select traffic violation");
        cmbAppType.setConverter(new StringConverter<>() {
            @Override public String toString(ViolationType vt) {
                return vt == null ? "" : vt.getViolationCode() + " — " + vt.getDescription();
            }
            @Override public ViolationType fromString(String s) { return null; }
        });
        cmbAppType.setOnAction(e -> recalcFine());

        tfOffense = readOnly("1st offense (auto)");
        tfFine = readOnly("₱ 0.00");
        tfFine.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-weight: bold; -fx-text-fill: #0038A8;");
        tfLegalRef = readOnly("—");

        dpDate = new DatePicker(LocalDate.now());
        tfTime = new TextField(LocalTime.now().withSecond(0).withNano(0).toString());
        tfLocation = new TextField();
        tfLocation.setPromptText("e.g. McArthur Hwy, Matina, Davao City");

        TextField tfOfficer = readOnly(Session.getInstance().getFullName() + " (" + Session.getInstance().getOfficeName() + ")");
        taRemarks = new TextArea();
        taRemarks.setPrefRowCount(2);
        taRemarks.setPromptText("Observed infraction details, confiscated items, or remarks...");
        taRemarks.setWrapText(true);

        grid.add(FxComponents.formField("Violator", cmbAppViolator, true), 0, 0);
        grid.add(FxComponents.formField("Vehicle", cmbAppVehicle, false), 1, 0);
        grid.add(FxComponents.formField("Violation Type", cmbAppType, true), 2, 0);

        grid.add(FxComponents.formField("Computed Offense Tier", tfOffense, false), 0, 1);
        grid.add(FxComponents.formField("Applicable Fine", tfFine, false), 1, 1);
        grid.add(FxComponents.formField("Legal Reference", tfLegalRef, false), 2, 1);

        grid.add(FxComponents.formField("Apprehension Date", dpDate, true), 0, 2);
        grid.add(FxComponents.formField("Time (HH:MM)", tfTime, false), 1, 2);
        grid.add(FxComponents.formField("Location", tfLocation, true), 2, 2);

        grid.add(FxComponents.formField("Apprehending Officer", tfOfficer, false), 0, 3);
        grid.add(FxComponents.formField("Remarks", taRemarks, false), 1, 3, 2, 1);

        Button btnSaveApp = FxComponents.primaryButton("Save Traffic Apprehension", FxIcons.Kind.CHECK);
        btnSaveApp.setPrefHeight(40);
        btnSaveApp.setOnAction(e -> submitApprehension());

        Button btnClearApp = FxComponents.secondaryButton("Reset", null);
        btnClearApp.setOnAction(e -> {
            cmbAppType.setValue(null);
            tfLocation.clear();
            taRemarks.clear();
            tfOffense.setText("—");
            tfFine.setText("₱ 0.00");
        });

        HBox actionRow = new HBox(10, btnSaveApp, btnClearApp);
        actionRow.setAlignment(Pos.CENTER_RIGHT);

        formCard.getChildren().addAll(
                FxComponents.sectionHeader("Record Traffic Apprehension",
                        "Offense tier and fine amount are automatically calculated from LTO Region XI records."),
                grid, actionRow);

        VBox tableCard = FxComponents.card(16);
        tblRecentApp = new TableView<>(recentAppList);
        tblRecentApp.getStyleClass().add("modern-table");
        tblRecentApp.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tblRecentApp.setPrefHeight(230);

        TableColumn<ViolationSummary, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(d -> new SimpleStringProperty("#" + d.getValue().violationId));
        cId.setMaxWidth(68);
        FxComponents.applyMonoCellFactory(cId, false);
        TableColumn<ViolationSummary, String> cV = new TableColumn<>("VIOLATOR");
        cV.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().violatorName)));
        TableColumn<ViolationSummary, String> cP = new TableColumn<>("PLATE");
        cP.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().plateNumber)));
        FxComponents.applyMonoCellFactory(cP, false);
        TableColumn<ViolationSummary, String> cT = new TableColumn<>("VIOLATION");
        cT.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().typeDescription)));
        TableColumn<ViolationSummary, String> cF = new TableColumn<>("FINE");
        cF.setCellValueFactory(d -> new SimpleStringProperty(FxComponents.formatPeso(d.getValue().fineAmount)));
        FxComponents.applyMonoCellFactory(cF, true);
        TableColumn<ViolationSummary, String> cD = new TableColumn<>("DATE");
        cD.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().violationDate != null ? df.format(d.getValue().violationDate) : "—"));
        FxComponents.applyMonoCellFactory(cD, false);

        tblRecentApp.getColumns().addAll(cId, cV, cP, cT, cF, cD);

        Button btnIssueTop = FxComponents.primaryButton("Issue Digital T.O.P. for Selected", FxIcons.Kind.RECEIPT);
        btnIssueTop.setDisable(true);
        tblRecentApp.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> btnIssueTop.setDisable(nv == null));
        btnIssueTop.setOnAction(e -> {
            ViolationSummary sel = tblRecentApp.getSelectionModel().getSelectedItem();
            if (sel != null) shell.openDigitalTopForApprehension(sel.violationId);
        });

        HBox tableHead = new HBox(10,
                FxComponents.sectionHeader("Recent Apprehensions", null),
                new Region(), btnIssueTop);
        HBox.setHgrow(tableHead.getChildren().get(1), Priority.ALWAYS);
        tableHead.setAlignment(Pos.CENTER_LEFT);

        tableCard.getChildren().addAll(tableHead, tblRecentApp);

        wrapper.getChildren().addAll(formCard, tableCard);
        ScrollPane sc = new ScrollPane(wrapper);
        sc.getStyleClass().add("clean-scroll");
        sc.setFitToWidth(true);
        return sc;
    }

    private void recalcFine() {
        Violator v = cmbAppViolator.getValue();
        ViolationType vt = cmbAppType.getValue();
        if (vt == null) {
            tfOffense.setText("—");
            tfFine.setText("₱ 0.00");
            tfLegalRef.setText("—");
            return;
        }
        int violId = v != null ? v.getViolatorId() : 0;
        FineCalculationService.FineCalculationResult res = fineService.calculate(violId, vt.getViolationTypeId());
        String ord = switch (res.offenseNumber) {
            case 1 -> "1st offense";
            case 2 -> "2nd offense";
            default -> res.offenseNumber + "rd+ offense";
        };
        tfOffense.setText(ord);
        tfFine.setText(FxComponents.formatPeso(res.fineAmount));
        tfLegalRef.setText(ns(res.legalReference));
    }

    private void submitApprehension() {
        Violator v = cmbAppViolator.getValue();
        ViolationType vt = cmbAppType.getValue();
        String loc = tfLocation.getText().trim();
        if (v == null || vt == null || loc.isEmpty()) {
            shell.getApp().getToast().warn("Missing Fields",
                    "Select a violator, violation type, and enter the apprehension location.");
            return;
        }
        Vehicle veh = cmbAppVehicle.getValue();
        Integer vehId = veh != null ? veh.getVehicleId() : null;

        LocalDate date = dpDate.getValue() != null ? dpDate.getValue() : LocalDate.now();
        LocalTime time = LocalTime.now();
        try {
            time = LocalTime.parse(tfTime.getText().trim());
        } catch (Exception ignored) {
        }
        Timestamp ts = Timestamp.valueOf(LocalDateTime.of(date, time));

        try {
            boolean ok = apprehensionService.recordApprehension(
                    v.getViolatorId(), vehId, vt.getViolationTypeId(),
                    ts, loc, taRemarks.getText().trim());
            if (ok) {
                shell.getApp().getToast().success("Apprehension Recorded",
                        v.getFullName() + " — " + vt.getViolationCode() + " saved.");
                tfLocation.clear();
                taRemarks.clear();
                refreshRecentApprehensions();
                shell.onApprehensionSaved();
            } else {
                shell.getApp().getToast().error("Save Failed", "Could not save apprehension record.");
            }
        } catch (Exception ex) {
            shell.getApp().getToast().error("Error", ex.getMessage());
        }
    }

    private void loadVehiclesFor(int violatorId, ObservableList<Vehicle> target) {
        target.clear();
        if (violatorId <= 0) return;
        Task<List<Vehicle>> task = new Task<>() {
            @Override protected List<Vehicle> call() {
                return vehicleService.findByViolator(violatorId).stream().filter(Vehicle::isActive).toList();
            }
        };
        task.setOnSucceeded(e -> target.setAll(task.getValue()));
        Thread t = new Thread(task, "tvims-load-vehicles");
        t.setDaemon(true);
        t.start();
    }

    private void refreshViolators() {
        Task<List<Violator>> task = new Task<>() {
            @Override protected List<Violator> call() { return violatorService.findAll(); }
        };
        task.setOnSucceeded(e -> {
            violatorsMaster.setAll(task.getValue());
            applyViolatorFilter();
        });
        Thread t = new Thread(task, "tvims-load-violators");
        t.setDaemon(true);
        t.start();
    }

    private void refreshRecentApprehensions() {
        Task<List<ViolationSummary>> task = new Task<>() {
            @Override protected List<ViolationSummary> call() { return apprehensionService.listAll(); }
        };
        task.setOnSucceeded(e -> recentAppList.setAll(task.getValue()));
        Thread t = new Thread(task, "tvims-load-apprehensions");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void refresh() {
        refreshViolators();
        refreshRecentApprehensions();
        Task<List<ViolationType>> vtTask = new Task<>() {
            @Override protected List<ViolationType> call() { return vtypeService.findActive(); }
        };
        vtTask.setOnSucceeded(e -> vtypesMaster.setAll(vtTask.getValue()));
        Thread t = new Thread(vtTask, "tvims-load-vtypes");
        t.setDaemon(true);
        t.start();
    }

    private static TextField readOnly(String val) {
        TextField tf = new TextField(val);
        tf.setEditable(false);
        tf.setFocusTraversable(false);
        tf.getStyleClass().add("field-readonly");
        return tf;
    }

    private static StringConverter<Violator> violatorConverter() {
        return new StringConverter<>() {
            @Override public String toString(Violator v) {
                return v == null ? "" : "#" + v.getViolatorId() + " — " + v.getFullName() + " (" + v.getLicenseNumber() + ")";
            }
            @Override public Violator fromString(String s) { return null; }
        };
    }

    private static String ns(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }

    private static boolean contains(String v, String q) {
        return v != null && v.toLowerCase(Locale.ROOT).contains(q);
    }
}

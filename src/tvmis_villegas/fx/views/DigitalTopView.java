package tvmis_villegas.fx.views;

import java.io.File;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.transform.Scale;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.model.DigitalTop;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.LtoOffice;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.ui.DigitalTopController;

/**
 * Modern JavaFX Official Digital T.O.P. Generator.
 */
public class DigitalTopView extends BorderPane implements MainShellView.Refreshable {

    private static final double A4_W = 794;
    private static final double A4_H = 1080;
    private static final int SETTLEMENT_DAYS = 7;

    private final MainShellView shell;
    private final DigitalTopController controller = new DigitalTopController();
    private final SimpleDateFormat dtFmt = new SimpleDateFormat("yyyy-MM-dd hh:mm a");

    private ComboBox<ViolationSummary> cmbRecord;
    private Label lblCountdown, lblDeadline, lblOfficeList;
    private Button btnGenerate, btnExportPdf, btnPrint;
    private Button btnZoom75, btnZoom100, btnZoom125;

    private VBox a4Sheet;
    private final Scale sheetScale = new Scale(1.0, 1.0);
    private Label docTopNo, docDateIssued, docStatusBadge;
    private Label s1Name, s1License, s1Address, s1Id;
    private Label s2Plate, s2Type, s2Make;
    private Label s3Id, s3Type, s3Offense, s3Fine, s3Date, s3Location, s3Officer, s3EmpId, s3Office;
    private Label s4Fine, s4Instructions;
    private Label sigOfficer, sigDriver;

    private ViolationSummary currentSummary;
    private DigitalTop currentTop;
    private Integer pendingSelectId;

    public DigitalTopView(MainShellView shell) {
        this.shell = shell;
        setLeft(buildControlRail());
        setCenter(buildPreviewArea());
        loadOfficesLocator();
    }

    private Node buildControlRail() {
        VBox rail = new VBox(14);
        rail.setPrefWidth(350);
        rail.setMinWidth(330);
        rail.setPadding(new Insets(0, 16, 0, 0));

        VBox selCard = FxComponents.card(16);
        cmbRecord = new ComboBox<>();
        cmbRecord.setPromptText("Select an apprehension record...");
        cmbRecord.setMaxWidth(Double.MAX_VALUE);
        cmbRecord.setConverter(new StringConverter<>() {
            @Override public String toString(ViolationSummary s) {
                if (s == null) return "";
                return "#" + s.violationId + " • " + ns(s.violatorName) + " • " + ns(s.plateNumber);
            }
            @Override public ViolationSummary fromString(String s) { return null; }
        });
        cmbRecord.setOnAction(e -> onRecordSelected(cmbRecord.getValue()));

        selCard.getChildren().addAll(
                FxComponents.sectionHeader("Apprehension Record", "Choose a violation to generate or preview its Digital T.O.P."),
                cmbRecord);

        VBox officerCard = FxComponents.card(16);
        Session ses = Session.getInstance();
        String officerName = (ses.getFullName() == null || ses.getFullName().isBlank()) ? "LTO Officer" : ses.getFullName();
        String empNo = (ses.getEmployeeNumber() == null || ses.getEmployeeNumber().isBlank())
                ? "ID #" + ses.getPersonnelId() : ses.getEmployeeNumber();

        Label offVal = new Label(officerName);
        offVal.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #0F172A;");
        Label offMeta = new Label(ses.getRoleName() + " • " + empNo + "\n" + ses.getOfficeName());
        offMeta.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        offMeta.setWrapText(true);
        officerCard.getChildren().addAll(
                FxComponents.sectionHeader("Issuing Officer", null),
                offVal, offMeta);

        VBox countCard = FxComponents.card(16);
        lblCountdown = new Label("Select a record to view settlement deadline");
        lblCountdown.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #0038A8;");
        lblCountdown.setWrapText(true);
        lblDeadline = new Label("Standard LTO settlement window: 72 hours (grace) / 7 working days.");
        lblDeadline.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748B;");
        lblDeadline.setWrapText(true);
        countCard.getChildren().addAll(
                FxComponents.sectionHeader("Settlement Window", null),
                lblCountdown, lblDeadline);

        VBox actCard = FxComponents.card(16);
        btnGenerate = FxComponents.primaryButton("Generate & Save T.O.P.", FxIcons.Kind.RECEIPT);
        btnGenerate.setMaxWidth(Double.MAX_VALUE);
        btnGenerate.setPrefHeight(40);
        btnGenerate.setOnAction(e -> generateTop());

        btnExportPdf = FxComponents.secondaryButton("Export Official PDF", FxIcons.Kind.DOWNLOAD);
        btnExportPdf.setMaxWidth(Double.MAX_VALUE);
        btnExportPdf.setOnAction(e -> exportPdf());

        btnPrint = FxComponents.secondaryButton("Print T.O.P.", FxIcons.Kind.PRINTER);
        btnPrint.setMaxWidth(Double.MAX_VALUE);
        btnPrint.setOnAction(e -> printSheet());

        HBox zoomBar = new HBox(4);
        zoomBar.getStyleClass().add("segmented-bar");
        btnZoom75 = zoomBtn("75%", 0.75);
        btnZoom100 = zoomBtn("100%", 1.0);
        btnZoom125 = zoomBtn("125%", 1.25);
        zoomBar.getChildren().addAll(btnZoom75, btnZoom100, btnZoom125);
        setZoom(0.75, btnZoom75);

        Label zoomTitle = new Label("Preview Zoom");
        zoomTitle.getStyleClass().add("field-label");

        actCard.getChildren().addAll(
                FxComponents.sectionHeader("Document Actions", null),
                btnGenerate, btnExportPdf, btnPrint,
                zoomTitle, zoomBar);

        VBox locCard = FxComponents.card(16);
        lblOfficeList = new Label("Loading LTO Region XI offices...");
        lblOfficeList.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        lblOfficeList.setWrapText(true);
        locCard.getChildren().addAll(
                FxComponents.sectionHeader("LTO Region XI Settlement Offices", null),
                lblOfficeList);

        rail.getChildren().addAll(selCard, officerCard, countCard, actCard, locCard);

        ScrollPane sc = new ScrollPane(rail);
        sc.getStyleClass().add("clean-scroll");
        sc.setFitToWidth(true);
        sc.setPrefWidth(366);
        return sc;
    }

    private Button zoomBtn(String text, double factor) {
        Button b = new Button(text);
        b.getStyleClass().add("segmented-tab");
        b.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(b, Priority.ALWAYS);
        b.setOnAction(e -> setZoom(factor, b));
        return b;
    }

    private void setZoom(double factor, Button active) {
        sheetScale.setX(factor);
        sheetScale.setY(factor);
        for (Button b : new Button[]{btnZoom75, btnZoom100, btnZoom125}) {
            if (b == null) continue;
            b.getStyleClass().removeAll("segmented-tab", "segmented-tab-active");
            b.getStyleClass().add(b == active ? "segmented-tab-active" : "segmented-tab");
        }
    }

    private Node buildPreviewArea() {
        a4Sheet = new VBox(16);
        a4Sheet.getStyleClass().add("a4-sheet");
        a4Sheet.setPrefSize(A4_W, A4_H);
        a4Sheet.setMinSize(A4_W, A4_H);
        a4Sheet.setMaxSize(A4_W, Region.USE_PREF_SIZE);
        a4Sheet.setPadding(new Insets(32, 36, 32, 36));

        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getChildren().add(FxComponents.badgeView(56));

        VBox agency = new VBox(2);
        Label l1 = new Label("REPUBLIC OF THE PHILIPPINES");
        l1.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #334155;");
        Label l2 = new Label("DEPARTMENT OF TRANSPORTATION • LAND TRANSPORTATION OFFICE");
        l2.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #0B1B2B;");
        Label l3 = new Label("REGIONAL OFFICE NO. XI — DAVAO REGION");
        l3.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748B;");
        Label l4 = new Label("TEMPORARY OPERATOR'S PERMIT (DIGITAL T.O.P.)");
        l4.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0038A8;");
        agency.getChildren().addAll(l1, l2, l3, l4);

        Region hsp = new Region();
        HBox.setHgrow(hsp, Priority.ALWAYS);

        VBox serialCol = new VBox(3);
        serialCol.setAlignment(Pos.CENTER_RIGHT);
        serialCol.setMinWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(agency, Priority.ALWAYS);
        Label serialLbl = new Label("T.O.P. CONTROL NUMBER");
        serialLbl.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        docTopNo = new Label("DRAFT PREVIEW");
        docTopNo.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #B91C1C;");
        docDateIssued = new Label("Date Issued: Not Yet Issued");
        docDateIssued.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #475569;");
        docStatusBadge = new Label("STATUS: DRAFT");
        docStatusBadge.setStyle("-fx-background-color: #F1F5F9; -fx-padding: 3 8 3 8; -fx-background-radius: 6px; -fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #334155;");
        serialCol.getChildren().addAll(serialLbl, docTopNo, docDateIssued, docStatusBadge);

        header.getChildren().addAll(agency, hsp, serialCol);

        s1Name = valLabel(); s1License = monoVal(); s1Id = monoVal(); s1Address = valLabel();
        VBox sec1 = a4Section("SECTION 1 — APPREHENDED DRIVER / VIOLATOR DETAILS", new Object[][]{
                {"Full Name", s1Name, "Driver's License No.", s1License},
                {"Violator ID", s1Id, "Complete Address", s1Address}
        });

        s2Plate = monoVal(); s2Type = valLabel(); s2Make = valLabel();
        VBox sec2 = a4Section("SECTION 2 — MOTOR VEHICLE DETAILS", new Object[][]{
                {"Plate Number", s2Plate, "Vehicle Classification / Type", s2Type},
                {"Make & Model", s2Make, "Jurisdiction", new Label("LTO Region XI (Davao Region)")}
        });

        s3Id = monoVal(); s3Type = valLabel(); s3Offense = valLabel(); s3Fine = monoVal();
        s3Date = monoVal(); s3Location = valLabel(); s3Officer = valLabel(); s3EmpId = monoVal(); s3Office = valLabel();
        VBox sec3 = a4Section("SECTION 3 — VIOLATION & APPREHENSION RECORD", new Object[][]{
                {"Apprehension ID", s3Id, "Date & Time", s3Date},
                {"Traffic Violation", s3Type, "Offense Tier", s3Offense},
                {"Place of Apprehension", s3Location, "Assessed Fine", s3Fine},
                {"Apprehending Officer", s3Officer, "Officer ID / Office", s3EmpId},
                {"Issuing Office", s3Office, "Authority", new Label("RA 4136 / JAO 2014-01")}
        });

        VBox sec4Box = new VBox(6);
        sec4Box.getStyleClass().add("a4-section-box");
        Label s4Head = new Label("SECTION 4 — PENALTY ASSESSMENT & SETTLEMENT NOTICE");
        s4Head.getStyleClass().add("a4-section-head");
        s4Head.setMaxWidth(Double.MAX_VALUE);

        VBox s4Body = new VBox(6);
        s4Body.setPadding(new Insets(12));
        s4Fine = new Label("Total Payable Fine: ₱ 0.00");
        s4Fine.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0B1B2B;");
        s4Instructions = new Label(
                "This Temporary Operator's Permit authorizes the holder to operate a motor vehicle for "
                + "seventy-two (72) hours from date of apprehension. Settle the assessed fine at any "
                + "authorized LTO Region XI District Office within seven (7) working days to avoid "
                + "surcharges or license suspension.");
        s4Instructions.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #334155;");
        s4Instructions.setWrapText(true);
        s4Body.getChildren().addAll(s4Fine, s4Instructions);
        sec4Box.getChildren().addAll(s4Head, s4Body);

        GridPane sigGrid = new GridPane();
        sigGrid.setHgap(40);
        sigGrid.setPadding(new Insets(24, 0, 0, 0));
        ColumnConstraints sc1 = new ColumnConstraints(); sc1.setPercentWidth(50);
        ColumnConstraints sc2 = new ColumnConstraints(); sc2.setPercentWidth(50);
        sigGrid.getColumnConstraints().addAll(sc1, sc2);

        sigOfficer = new Label("—");
        sigDriver = new Label("—");
        sigGrid.add(signatureBlock(sigOfficer, "Apprehending / Issuing LTO Officer"), 0, 0);
        sigGrid.add(signatureBlock(sigDriver, "Signature of Apprehended Driver / Violator"), 1, 0);

        Region footSp = new Region();
        VBox.setVgrow(footSp, Priority.ALWAYS);

        Label footerLine = new Label("Generated electronically via TVMIS — Land Transportation Office Regional Office XI (Davao Region)");
        footerLine.setStyle("-fx-font-size: 10px; -fx-text-fill: #94A3B8;");

        a4Sheet.getChildren().addAll(header, new Separator(), sec1, sec2, sec3, sec4Box, sigGrid, footSp, new Separator(), footerLine);
        a4Sheet.getTransforms().add(sheetScale);

        Group zoomGroup = new Group(a4Sheet);
        StackPane desk = new StackPane(zoomGroup);
        desk.setPadding(new Insets(20));
        desk.setStyle("-fx-background-color: #E5EAF0; -fx-background-radius: 14px;");

        ScrollPane sc = new ScrollPane(desk);
        sc.getStyleClass().add("clean-scroll");
        sc.setFitToWidth(true);
        return sc;
    }

    private VBox a4Section(String title, Object[][] rows) {
        VBox box = new VBox();
        box.getStyleClass().add("a4-section-box");
        Label head = new Label(title);
        head.getStyleClass().add("a4-section-head");
        head.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(8);
        grid.setPadding(new Insets(10, 12, 10, 12));
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(50);
        grid.getColumnConstraints().addAll(c1, c2);

        for (int r = 0; r < rows.length; r++) {
            grid.add(kvCell((String) rows[r][0], (Label) rows[r][1]), 0, r);
            grid.add(kvCell((String) rows[r][2], (Label) rows[r][3]), 1, r);
        }
        box.getChildren().addAll(head, grid);
        return box;
    }

    private VBox kvCell(String k, Label v) {
        Label lk = new Label(k.toUpperCase());
        lk.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        v.setWrapText(true);
        return new VBox(2, lk, v);
    }

    private VBox signatureBlock(Label name, String role) {
        name.setStyle("-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-text-fill: #0F172A;");
        Region line = new Region();
        line.setStyle("-fx-background-color: #334155; -fx-pref-height: 1px; -fx-max-height: 1px;");
        Label r = new Label(role);
        r.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #64748B;");
        VBox b = new VBox(4, name, line, r);
        b.setAlignment(Pos.CENTER);
        return b;
    }

    private Label valLabel() {
        Label l = new Label("—");
        l.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        return l;
    }

    private Label monoVal() {
        Label l = new Label("—");
        l.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        return l;
    }

    public void selectApprehension(int apprehensionId) {
        this.pendingSelectId = apprehensionId;
        for (ViolationSummary s : cmbRecord.getItems()) {
            if (s.violationId == apprehensionId) {
                cmbRecord.setValue(s);
                onRecordSelected(s);
                pendingSelectId = null;
                return;
            }
        }
        refresh();
    }

    private void onRecordSelected(ViolationSummary s) {
        currentSummary = s;
        if (s == null) {
            currentTop = null;
            resetPreview();
            return;
        }
        currentTop = controller.findTopByApprehension(s.violationId);
        populatePreview(s, currentTop);
    }

    private void populatePreview(ViolationSummary s, DigitalTop top) {
        Session ses = Session.getInstance();
        String activeOfficer = (ses.getFullName() != null && !ses.getFullName().isBlank())
                ? ses.getFullName() : ns(s.officerName);
        String activeEmpId = (ses.getEmployeeNumber() != null && !ses.getEmployeeNumber().isBlank())
                ? ses.getEmployeeNumber() : "LTO-" + ses.getPersonnelId();
        String office = (s.officeBranch != null && !s.officeBranch.isBlank())
                ? s.officeBranch : ses.getOfficeName();

        if (top != null) {
            docTopNo.setText(top.getTopNumber());
            docTopNo.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #0B1B2B;");
            docDateIssued.setText("Date Issued: " + (top.getGenerationDate() != null ? dtFmt.format(top.getGenerationDate()) : "—"));
            docStatusBadge.setText("STATUS: " + ns(top.getTopStatus()).toUpperCase());
            btnGenerate.setDisable(true);
            btnGenerate.setText("T.O.P. Already Issued");
        } else {
            docTopNo.setText("NEXT: " + controller.previewNextTopNumber());
            docTopNo.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #B91C1C;");
            docDateIssued.setText("Date Issued: Draft Preview");
            docStatusBadge.setText("STATUS: DRAFT PREVIEW");
            btnGenerate.setDisable(false);
            btnGenerate.setText("Generate & Save T.O.P.");
        }

        s1Id.setText("#" + s.violatorId);
        s1Name.setText(ns(s.violatorName));
        s1License.setText(ns(s.licenseNumber));
        s1Address.setText(ns(s.violatorAddress));

        s2Plate.setText(ns(s.plateNumber));
        s2Type.setText(ns(s.vehicleType));
        s2Make.setText(ns(s.vehicleMakeModel));

        s3Id.setText("#" + s.violationId);
        s3Type.setText(ns(s.violationCode) + " — " + ns(s.typeDescription));
        s3Offense.setText(s.offenseNumber + (s.offenseNumber == 1 ? "st" : s.offenseNumber == 2 ? "nd" : "rd") + " Offense");
        s3Fine.setText(FxComponents.formatPeso(s.fineAmount));
        s3Date.setText(s.violationDate != null ? dtFmt.format(s.violationDate) : "—");
        s3Location.setText(ns(s.location));
        s3Officer.setText(activeOfficer);
        s3EmpId.setText(activeEmpId);
        s3Office.setText(office);

        s4Fine.setText("Total Payable Fine: " + FxComponents.formatPeso(s.fineAmount));
        sigOfficer.setText(activeOfficer);
        sigDriver.setText(ns(s.violatorName));

        if ("PAID".equalsIgnoreCase(s.paymentStatus) || (top != null && "SETTLED".equalsIgnoreCase(top.getTopStatus()))) {
            lblCountdown.setText("SETTLED — Fine fully paid");
            lblCountdown.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #047857;");
            lblDeadline.setText("No pending settlement balance.");
        } else if (s.violationDate != null) {
            Instant deadline = s.violationDate.toInstant().plus(Duration.ofDays(SETTLEMENT_DAYS));
            Duration rem = Duration.between(Instant.now(), deadline);
            String dStr = DateTimeFormatter.ofPattern("MMM dd, yyyy").withZone(ZoneId.systemDefault()).format(deadline);
            if (rem.isNegative()) {
                lblCountdown.setText("OVERDUE by " + Math.abs(rem.toDays()) + " day(s)");
                lblCountdown.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #B91C1C;");
            } else {
                lblCountdown.setText(rem.toDays() + "d " + (rem.toHours() % 24) + "h remaining");
                lblCountdown.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #B45309;");
            }
            lblDeadline.setText("Settlement due on or before " + dStr + " at any LTO Region XI office.");
        }
    }

    private void resetPreview() {
        docTopNo.setText("DRAFT PREVIEW");
        docDateIssued.setText("Date Issued: Not Yet Issued");
        docStatusBadge.setText("STATUS: DRAFT");
        for (Label l : new Label[]{s1Id, s1Name, s1License, s1Address, s2Plate, s2Type, s2Make,
                s3Id, s3Type, s3Offense, s3Fine, s3Date, s3Location, s3Officer, s3EmpId, s3Office, sigOfficer, sigDriver}) {
            l.setText("—");
        }
        s4Fine.setText("Total Payable Fine: ₱ 0.00");
        btnGenerate.setDisable(true);
    }

    private void generateTop() {
        if (currentSummary == null) {
            shell.getApp().getToast().warn("No Record Selected", "Select an apprehension record first.");
            return;
        }
        DigitalTop created = controller.generateTop(currentSummary.violationId);
        if (created != null) {
            currentTop = created;
            populatePreview(currentSummary, created);
            shell.getApp().getToast().success("Digital T.O.P. Issued", "Issued " + created.getTopNumber());
            shell.onTopGenerated();
        } else {
            shell.getApp().getToast().error("Generation Failed", "Could not generate T.O.P. (may already exist).");
        }
    }

    private void exportPdf() {
        if (currentSummary == null) {
            shell.getApp().getToast().warn("No Record Selected", "Select an apprehension record first.");
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Official Digital T.O.P. PDF");
        String defaultName = (currentTop != null ? currentTop.getTopNumber() : "TOP-DRAFT-" + currentSummary.violationId) + ".pdf";
        fc.setInitialFileName(defaultName);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Documents", "*.pdf"));
        File file = fc.showSaveDialog(shell.getApp().getPrimaryStage());
        if (file == null) return;

        if (controller.exportPdf(currentSummary.violationId, file)) {
            shell.getApp().getToast().success("PDF Exported", "Saved to " + file.getName());
        } else {
            shell.getApp().getToast().error("Export Failed", "Could not write PDF file.");
        }
    }

    private void printSheet() {
        if (currentSummary == null) {
            shell.getApp().getToast().warn("No Record Selected", "Select an apprehension record first.");
            return;
        }
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            shell.getApp().getToast().error("No Printer", "No system printer available.");
            return;
        }
        if (job.showPrintDialog(shell.getApp().getPrimaryStage())) {
            double oldX = sheetScale.getX();
            double oldY = sheetScale.getY();
            double scale = Math.min(
                    job.getJobSettings().getPageLayout().getPrintableWidth() / A4_W,
                    job.getJobSettings().getPageLayout().getPrintableHeight() / A4_H);
            sheetScale.setX(scale);
            sheetScale.setY(scale);
            boolean printed = job.printPage(a4Sheet);
            sheetScale.setX(oldX);
            sheetScale.setY(oldY);
            if (printed) {
                job.endJob();
                shell.getApp().getToast().success("Sent to Printer", "Digital T.O.P. print job queued.");
            }
        }
    }

    private void loadOfficesLocator() {
        Task<List<LtoOffice>> task = new Task<>() {
            @Override protected List<LtoOffice> call() throws SQLException {
                return RegionXiService.listOffices();
            }
        };
        task.setOnSucceeded(e -> {
            List<LtoOffice> list = task.getValue();
            if (list.isEmpty()) {
                lblOfficeList.setText("LTO Regional Office XI — Quimpo Blvd., Davao City");
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(6, list.size()); i++) {
                LtoOffice o = list.get(i);
                sb.append("• ").append(o.getOfficeName()).append(" (").append(o.getCityMunicipality()).append(")\n");
            }
            lblOfficeList.setText(sb.toString().trim());
        });
        Thread t = new Thread(task, "tvims-top-offices");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void refresh() {
        Task<List<ViolationSummary>> task = new Task<>() {
            @Override protected List<ViolationSummary> call() {
                return controller.loadAllApprehensions();
            }
        };
        task.setOnSucceeded(e -> {
            List<ViolationSummary> list = task.getValue();
            cmbRecord.setItems(FXCollections.observableArrayList(list));
            if (pendingSelectId != null) {
                for (ViolationSummary s : list) {
                    if (s.violationId == pendingSelectId) {
                        cmbRecord.setValue(s);
                        onRecordSelected(s);
                        pendingSelectId = null;
                        return;
                    }
                }
            } else if (currentSummary != null) {
                for (ViolationSummary s : list) {
                    if (s.violationId == currentSummary.violationId) {
                        cmbRecord.setValue(s);
                        onRecordSelected(s);
                        return;
                    }
                }
            }
        });
        Thread t = new Thread(task, "tvims-top-records");
        t.setDaemon(true);
        t.start();
    }

    private static String ns(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }
}

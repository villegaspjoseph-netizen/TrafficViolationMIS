package tvmis_villegas.fx.views;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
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
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.model.Session;
import tvmis_villegas.service.ServiceFactory;
import tvmis_villegas.service.ViolationTypeService;

/**
 * Violation Types & Tiered Fine Schedule (Admin).
 * Manages violation_types and violation_fines (1st, 2nd, 3rd offense & fixed fines).
 */
public class ViolationFineView extends VBox implements MainShellView.Refreshable {

    private final MainShellView shell;
    private final ViolationTypeService vtypeService = ServiceFactory.getViolationTypeService();

    private final ObservableList<FineRow> master = FXCollections.observableArrayList();
    private FilteredList<FineRow> filtered;
    private TableView<FineRow> table;

    private FxComponents.SearchBar searchBar;
    private String statusFilter = "ALL";
    private final List<Button> filterPills = new ArrayList<>();
    private Button btnEdit, btnToggle, btnDelete;

    public ViolationFineView(MainShellView shell) {
        this.shell = shell;
        setSpacing(14);
        buildUi();
    }

    @SuppressWarnings("unchecked")
    private void buildUi() {
        VBox card = FxComponents.card(18);
        VBox.setVgrow(card, Priority.ALWAYS);

        searchBar = new FxComponents.SearchBar("Search violation code, description, or category...");
        searchBar.setPrefWidth(340);
        searchBar.getField().textProperty().addListener((o, a, b) -> applyFilter());

        HBox pills = new HBox(6);
        pills.setAlignment(Pos.CENTER);
        for (String[] p : new String[][]{{"All", "ALL"}, {"Active", "ACTIVE"}, {"Inactive", "INACTIVE"}}) {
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

        Button btnAdd = FxComponents.primaryButton("Add Violation Type", FxIcons.Kind.PLUS);
        btnAdd.setOnAction(e -> openEditor(null));

        HBox toolbar = new HBox(12, searchBar, pills, sp, btnAdd);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        table = new TableView<>();
        table.getStyleClass().add("modern-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<FineRow, String> cCode = new TableColumn<>("CODE");
        cCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().code));
        cCode.setMaxWidth(105);
        FxComponents.applyMonoCellFactory(cCode, false);

        TableColumn<FineRow, String> cDesc = new TableColumn<>("DESCRIPTION");
        cDesc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().description));

        TableColumn<FineRow, String> cCat = new TableColumn<>("CATEGORY");
        cCat.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().category));
        cCat.setMaxWidth(145);

        TableColumn<FineRow, String> c1 = new TableColumn<>("1ST OFFENSE");
        c1.setCellValueFactory(d -> new SimpleStringProperty(fmtFine(d.getValue().first)));
        c1.setMaxWidth(115);
        FxComponents.applyMonoCellFactory(c1, true);

        TableColumn<FineRow, String> c2 = new TableColumn<>("2ND OFFENSE");
        c2.setCellValueFactory(d -> new SimpleStringProperty(fmtFine(d.getValue().second)));
        c2.setMaxWidth(115);
        FxComponents.applyMonoCellFactory(c2, true);

        TableColumn<FineRow, String> c3 = new TableColumn<>("3RD OFFENSE");
        c3.setCellValueFactory(d -> new SimpleStringProperty(fmtFine(d.getValue().third)));
        c3.setMaxWidth(115);
        FxComponents.applyMonoCellFactory(c3, true);

        TableColumn<FineRow, String> cFix = new TableColumn<>("FIXED FINE");
        cFix.setCellValueFactory(d -> new SimpleStringProperty(fmtFine(d.getValue().fixed)));
        cFix.setMaxWidth(110);
        FxComponents.applyMonoCellFactory(cFix, true);

        TableColumn<FineRow, String> cSt = new TableColumn<>("STATUS");
        cSt.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().active ? "ACTIVE" : "INACTIVE"));
        cSt.setMaxWidth(115);
        FxComponents.applyStatusCellFactory(cSt);

        table.getColumns().addAll(cCode, cDesc, cCat, c1, c2, c3, cFix, cSt);
        filtered = new FilteredList<>(master, r -> true);
        table.setItems(filtered);

        btnEdit = FxComponents.secondaryButton("Edit Schedule", FxIcons.Kind.EDIT);
        btnToggle = FxComponents.secondaryButton("Toggle Active", FxIcons.Kind.REFRESH);
        btnDelete = FxComponents.dangerButton("Delete", FxIcons.Kind.TRASH);
        btnEdit.setDisable(true);
        btnToggle.setDisable(true);
        btnDelete.setDisable(true);

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> {
            btnEdit.setDisable(nv == null);
            btnToggle.setDisable(nv == null);
            btnDelete.setDisable(nv == null);
            if (nv != null) {
                btnToggle.setText(nv.active ? "Deactivate" : "Activate");
            }
        });

        btnEdit.setOnAction(e -> {
            FineRow sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) openEditor(sel);
        });
        btnToggle.setOnAction(e -> toggleActive());
        btnDelete.setOnAction(e -> deleteSelected());

        HBox actions = new HBox(10, btnEdit, btnToggle, btnDelete);
        actions.setAlignment(Pos.CENTER_RIGHT);

        card.getChildren().addAll(toolbar, table, actions);
        getChildren().add(card);
    }

    private void applyFilter() {
        String q = searchBar.getText().toLowerCase(Locale.ROOT);
        filtered.setPredicate(r -> {
            if ("ACTIVE".equals(statusFilter) && !r.active) return false;
            if ("INACTIVE".equals(statusFilter) && r.active) return false;
            if (q.isEmpty()) return true;
            return r.code.toLowerCase(Locale.ROOT).contains(q)
                    || r.description.toLowerCase(Locale.ROOT).contains(q)
                    || r.category.toLowerCase(Locale.ROOT).contains(q);
        });
    }

    private void toggleActive() {
        FineRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        boolean next = !sel.active;
        try (Connection c = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE violation_types SET is_active = ? WHERE violation_type_id = ?")) {
                ps.setBoolean(1, next);
                ps.setInt(2, sel.id);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE violation_fines SET is_active = ? WHERE violation_type_id = ?")) {
                ps.setBoolean(1, next);
                ps.setInt(2, sel.id);
                ps.executeUpdate();
            }
            ServiceFactory.getActivityLogService().log(
                    Session.getInstance().getPersonnelId(),
                    next ? "ACTIVATE_VIOLATION" : "DEACTIVATE_VIOLATION",
                    "violation_types", sel.id, sel.code, next ? "ACTIVE" : "INACTIVE");
            shell.getApp().getToast().success("Status Updated",
                    sel.code + " is now " + (next ? "ACTIVE" : "INACTIVE") + ".");
            refresh();
        } catch (SQLException ex) {
            shell.getApp().getToast().error("Update Failed", ex.getMessage());
        }
    }

    private void deleteSelected() {
        FineRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!FxComponents.confirmDialog(shell.getApp().getPrimaryStage(),
                "Delete Violation Type",
                "Delete violation \"" + sel.code + " — " + sel.description + "\"?",
                "Delete", true)) {
            return;
        }
        if (vtypeService.delete(sel.id)) {
            ServiceFactory.getActivityLogService().log(
                    Session.getInstance().getPersonnelId(), "DELETE_VIOLATION",
                    "violation_types", sel.id, sel.code, "Deleted violation type");
            shell.getApp().getToast().success("Deleted", sel.code + " removed.");
            refresh();
        } else {
            shell.getApp().getToast().error("Delete Failed",
                    "Cannot delete violation type referenced by existing apprehensions.");
        }
    }

    private void openEditor(FineRow existing) {
        boolean isEdit = existing != null;
        Stage dialog = new Stage();
        dialog.initOwner(shell.getApp().getPrimaryStage());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle(isEdit ? "Edit Violation Type & Fines" : "Add Violation Type");

        VBox root = new VBox(14);
        root.setPadding(new Insets(22));
        root.setStyle("-fx-background-color: #FFFFFF;");
        root.setPrefWidth(540);

        Label title = new Label(isEdit ? "Edit " + existing.code : "Create Violation Type & Fine Schedule");
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        Label err = new Label();
        err.getStyleClass().add("banner-error");
        err.setVisible(false);
        err.setManaged(false);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);

        TextField tfCode = new TextField(isEdit ? existing.code : "");
        ComboBox<String> cbCategory = new ComboBox<>();
        cbCategory.setEditable(true);
        cbCategory.getItems().addAll("Licensing", "Registration", "Traffic Safety", "Equipment", "Reckless Driving");
        cbCategory.setValue(isEdit && !"—".equals(existing.category) ? existing.category : "Traffic Safety");

        TextArea taDesc = new TextArea(isEdit ? existing.description : "");
        taDesc.setPrefRowCount(2);
        taDesc.setWrapText(true);

        TextField tf1 = new TextField(isEdit && existing.first != null ? String.valueOf(existing.first) : "1000");
        TextField tf2 = new TextField(isEdit && existing.second != null ? String.valueOf(existing.second) : "1500");
        TextField tf3 = new TextField(isEdit && existing.third != null ? String.valueOf(existing.third) : "2000");
        TextField tfFix = new TextField(isEdit && existing.fixed != null ? String.valueOf(existing.fixed) : "0");
        TextField tfDate = new TextField(isEdit && existing.effectiveDate != null
                ? existing.effectiveDate : LocalDate.now().toString());
        CheckBox chkActive = new CheckBox("Active in enforcement schedule");
        chkActive.setSelected(!isEdit || existing.active);

        grid.add(FxComponents.formField("Violation Code", tfCode, true), 0, 0);
        grid.add(FxComponents.formField("Category", cbCategory, false), 1, 0);
        grid.add(FxComponents.formField("Description", taDesc, true), 0, 1, 2, 1);
        grid.add(FxComponents.formField("1st Offense Fine (PHP)", tf1, false), 0, 2);
        grid.add(FxComponents.formField("2nd Offense Fine (PHP)", tf2, false), 1, 2);
        grid.add(FxComponents.formField("3rd Offense Fine (PHP)", tf3, false), 0, 3);
        grid.add(FxComponents.formField("Fixed Fine (Optional)", tfFix, false), 1, 3);
        grid.add(FxComponents.formField("Effective Date (YYYY-MM-DD)", tfDate, true), 0, 4);
        grid.add(chkActive, 1, 4);

        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancel = FxComponents.secondaryButton("Cancel", null);
        Button save = FxComponents.primaryButton(isEdit ? "Save Changes" : "Create Violation", FxIcons.Kind.CHECK);
        cancel.setOnAction(e -> dialog.close());
        save.setOnAction(e -> {
            String code = tfCode.getText().trim().toUpperCase(Locale.ROOT);
            String desc = taDesc.getText().trim();
            String cat = cbCategory.getValue() == null ? "" : cbCategory.getValue().trim();
            String eff = tfDate.getText().trim();
            if (code.isEmpty() || desc.isEmpty() || eff.isEmpty()) {
                err.setText("Code, description, and effective date are required.");
                err.setVisible(true);
                err.setManaged(true);
                return;
            }
            double f1 = parseNum(tf1.getText());
            double f2 = parseNum(tf2.getText());
            double f3 = parseNum(tf3.getText());
            double ff = parseNum(tfFix.getText());
            boolean act = chkActive.isSelected();

            try (Connection c = DatabaseConnection.getConnection()) {
                int id;
                if (!isEdit) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO violation_types (violation_code, description, violation_category, is_active) VALUES (?, ?, ?, ?)",
                            PreparedStatement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, code);
                        ps.setString(2, desc);
                        ps.setString(3, cat.isEmpty() ? null : cat);
                        ps.setBoolean(4, act);
                        ps.executeUpdate();
                        try (ResultSet gk = ps.getGeneratedKeys()) {
                            id = gk.next() ? gk.getInt(1) : -1;
                        }
                    }
                } else {
                    id = existing.id;
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE violation_types SET violation_code=?, description=?, violation_category=?, is_active=? WHERE violation_type_id=?")) {
                        ps.setString(1, code);
                        ps.setString(2, desc);
                        ps.setString(3, cat.isEmpty() ? null : cat);
                        ps.setBoolean(4, act);
                        ps.setInt(5, id);
                        ps.executeUpdate();
                    }
                }

                if (id > 0) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO violation_fines (violation_type_id, first_offense_fine, second_offense_fine, third_offense_fine, fixed_fine, effective_date, is_active) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                            + "ON DUPLICATE KEY UPDATE first_offense_fine=VALUES(first_offense_fine), "
                            + "second_offense_fine=VALUES(second_offense_fine), third_offense_fine=VALUES(third_offense_fine), "
                            + "fixed_fine=VALUES(fixed_fine), effective_date=VALUES(effective_date), is_active=VALUES(is_active)")) {
                        ps.setInt(1, id);
                        ps.setDouble(2, f1);
                        ps.setDouble(3, f2);
                        ps.setDouble(4, f3);
                        ps.setDouble(5, ff);
                        ps.setString(6, eff);
                        ps.setBoolean(7, act);
                        ps.executeUpdate();
                    }
                    ServiceFactory.getActivityLogService().log(
                            Session.getInstance().getPersonnelId(),
                            isEdit ? "UPDATE_VIOLATION" : "CREATE_VIOLATION",
                            "violation_types", id, isEdit ? existing.code : null, code + " — " + desc);
                }
                shell.getApp().getToast().success("Saved", code + " fine schedule updated.");
                dialog.close();
                refresh();
            } catch (SQLException ex) {
                err.setText("Database error: " + ex.getMessage());
                err.setVisible(true);
                err.setManaged(true);
            }
        });
        footer.getChildren().addAll(cancel, save);

        root.getChildren().addAll(title, err, grid, footer);
        Scene sc = new Scene(root);
        FxComponents.applyStylesheet(sc);
        dialog.setScene(sc);
        dialog.showAndWait();
    }

    @Override
    public void refresh() {
        Task<List<FineRow>> task = new Task<>() {
            @Override
            protected List<FineRow> call() throws SQLException {
                List<FineRow> list = new ArrayList<>();
                String sql = "SELECT vt.violation_type_id, vt.violation_code, vt.description, vt.violation_category, vt.is_active, "
                        + "vf.first_offense_fine, vf.second_offense_fine, vf.third_offense_fine, vf.fixed_fine, vf.effective_date "
                        + "FROM violation_types vt LEFT JOIN violation_fines vf ON vf.violation_type_id = vt.violation_type_id "
                        + "ORDER BY vt.violation_code";
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Double f1 = getNullable(rs, "first_offense_fine");
                        Double f2 = getNullable(rs, "second_offense_fine");
                        Double f3 = getNullable(rs, "third_offense_fine");
                        Double ff = getNullable(rs, "fixed_fine");
                        java.sql.Date eff = rs.getDate("effective_date");
                        String cat = rs.getString("violation_category");
                        list.add(new FineRow(
                                rs.getInt("violation_type_id"),
                                rs.getString("violation_code"),
                                rs.getString("description"),
                                (cat == null || cat.isBlank()) ? "—" : cat,
                                rs.getInt("is_active") == 1,
                                f1, f2, f3, ff,
                                eff != null ? eff.toString() : null
                        ));
                    }
                }
                return list;
            }
        };
        task.setOnSucceeded(e -> {
            master.setAll(task.getValue());
            applyFilter();
        });
        Thread t = new Thread(task, "tvims-fines-load");
        t.setDaemon(true);
        t.start();
    }

    private static Double getNullable(ResultSet rs, String col) throws SQLException {
        double v = rs.getDouble(col);
        return rs.wasNull() ? null : v;
    }

    private static double parseNum(String s) {
        if (s == null || s.isBlank()) return 0;
        try {
            return Math.max(0, Double.parseDouble(s.replace(",", "").replace("₱", "").trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String fmtFine(Double d) {
        return (d == null || d <= 0) ? "—" : FxComponents.formatPeso(d);
    }

    private static final class FineRow {
        final int id;
        final String code, description, category, effectiveDate;
        final boolean active;
        final Double first, second, third, fixed;

        FineRow(int id, String code, String description, String category, boolean active,
                Double first, Double second, Double third, Double fixed, String effectiveDate) {
            this.id = id;
            this.code = code == null ? "" : code;
            this.description = description == null ? "" : description;
            this.category = category;
            this.active = active;
            this.first = first;
            this.second = second;
            this.third = third;
            this.fixed = fixed;
            this.effectiveDate = effectiveDate;
        }
    }
}

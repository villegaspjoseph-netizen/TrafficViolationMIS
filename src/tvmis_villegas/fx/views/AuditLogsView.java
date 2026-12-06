package tvmis_villegas.fx.views;

import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.fx.ui.FxComponents;
import tvmis_villegas.fx.ui.FxIcons;
import tvmis_villegas.model.ActivityLog;
import tvmis_villegas.service.ActivityLogService;
import tvmis_villegas.service.ServiceFactory;

/**
 * System Security & Activity Audit Trail (Admin-only) with summary metrics,
 * live keyword/action filtering, and CSV export.
 */
public class AuditLogsView extends VBox implements MainShellView.Refreshable {

    private final MainShellView shell;
    private final ActivityLogService logService = ServiceFactory.getActivityLogService();
    private final SimpleDateFormat dtFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    private final ObservableList<ActivityLog> master = FXCollections.observableArrayList();
    private FilteredList<ActivityLog> filtered;
    private TableView<ActivityLog> table;

    private Label lblTotal, lblToday, lblLogins, lblAdmin;
    private FxComponents.SearchBar searchBar;
    private ComboBox<String> cmbAction;

    public AuditLogsView(MainShellView shell) {
        this.shell = shell;
        setSpacing(14);
        buildUi();
    }

    @SuppressWarnings("unchecked")
    private void buildUi() {
        // Compact summary strip
        HBox summaryStrip = new HBox(12);
        summaryStrip.getStyleClass().add("card-flat");
        summaryStrip.setPadding(new Insets(12, 18, 12, 18));
        summaryStrip.setAlignment(Pos.CENTER_LEFT);

        lblTotal = chip("Total Logs: —", "#0F172A");
        lblToday = chip("Today: —", "#047857");
        lblLogins = chip("Logins: —", "#0038A8");
        lblAdmin = chip("Admin Actions: —", "#B45309");

        Region sp0 = new Region();
        HBox.setHgrow(sp0, Priority.ALWAYS);
        Label readOnlyNote = new Label("Immutable security audit log (read-only)");
        readOnlyNote.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748B;");

        summaryStrip.getChildren().addAll(lblTotal, lblToday, lblLogins, lblAdmin, sp0, readOnlyNote);

        VBox card = FxComponents.card(18);
        VBox.setVgrow(card, Priority.ALWAYS);

        searchBar = new FxComponents.SearchBar("Search personnel, action, table, or description...");
        searchBar.setPrefWidth(340);
        searchBar.getField().textProperty().addListener((o, a, b) -> applyFilter());

        cmbAction = new ComboBox<>();
        cmbAction.getItems().addAll(
                "All Actions", "LOGIN", "LOGOUT", "CREATE", "UPDATE", "DELETE",
                "APPROVE", "REJECT", "SUSPEND", "REACTIVATE",
                "TOP_GENERATE", "SETTLEMENT_VERIFY");
        cmbAction.setValue("All Actions");
        cmbAction.getStyleClass().add("field-input");
        cmbAction.setOnAction(e -> applyFilter());

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button btnExport = FxComponents.primaryButton("Export CSV", FxIcons.Kind.DOWNLOAD);
        btnExport.setOnAction(e -> exportCsv());

        HBox toolbar = new HBox(12, searchBar, cmbAction, sp, btnExport);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        table = new TableView<>();
        table.getStyleClass().add("modern-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<ActivityLog, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(d -> new SimpleStringProperty("#" + d.getValue().getLogId()));
        cId.setMaxWidth(70);
        FxComponents.applyMonoCellFactory(cId, false);

        TableColumn<ActivityLog, String> cTime = new TableColumn<>("TIMESTAMP");
        cTime.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCreatedAt() != null ? dtFmt.format(d.getValue().getCreatedAt()) : "—"));
        cTime.setMaxWidth(160);
        FxComponents.applyMonoCellFactory(cTime, false);

        TableColumn<ActivityLog, String> cPers = new TableColumn<>("PERSONNEL");
        cPers.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getPersonnelName())));

        TableColumn<ActivityLog, String> cAction = new TableColumn<>("ACTION");
        cAction.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getAction())));
        cAction.setMaxWidth(160);
        FxComponents.applyStatusCellFactory(cAction);

        TableColumn<ActivityLog, String> cTable = new TableColumn<>("ENTITY");
        cTable.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getTableName())));
        cTable.setMaxWidth(120);
        FxComponents.applyMonoCellFactory(cTable, false);

        TableColumn<ActivityLog, String> cDesc = new TableColumn<>("DETAILS");
        cDesc.setCellValueFactory(d -> {
            ActivityLog l = d.getValue();
            String msg = (l.getNewValues() != null && !l.getNewValues().isBlank())
                    ? l.getNewValues() : ns(l.getOldValues());
            return new SimpleStringProperty(msg);
        });

        TableColumn<ActivityLog, String> cOff = new TableColumn<>("OFFICE");
        cOff.setCellValueFactory(d -> new SimpleStringProperty(ns(d.getValue().getOfficeBranch())));

        table.getColumns().addAll(cId, cTime, cPers, cAction, cTable, cDesc, cOff);
        filtered = new FilteredList<>(master, l -> true);
        table.setItems(filtered);

        card.getChildren().addAll(toolbar, table);
        getChildren().addAll(summaryStrip, card);
    }

    private Label chip(String text, String colorHex) {
        Label l = new Label(text);
        l.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 999px; "
                + "-fx-background-radius: 999px; -fx-padding: 4 12 4 12; -fx-font-size: 12px; "
                + "-fx-font-weight: bold; -fx-text-fill: " + colorHex + ";");
        return l;
    }

    private void applyFilter() {
        String q = searchBar.getText().toLowerCase(Locale.ROOT);
        String act = cmbAction.getValue();
        boolean allAct = act == null || "All Actions".equals(act);

        filtered.setPredicate(l -> {
            if (!allAct && !act.equalsIgnoreCase(l.getAction())) {
                return false;
            }
            if (q.isEmpty()) return true;
            return contains(l.getPersonnelName(), q)
                    || contains(l.getAction(), q)
                    || contains(l.getTableName(), q)
                    || contains(l.getNewValues(), q)
                    || contains(l.getOldValues(), q)
                    || contains(l.getOfficeBranch(), q);
        });
    }

    private void exportCsv() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Audit Logs (CSV)");
        fc.setInitialFileName("tvims-audit-logs.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fc.showSaveDialog(shell.getApp().getPrimaryStage());
        if (file == null) return;

        try (PrintWriter pw = new PrintWriter(file, StandardCharsets.UTF_8)) {
            pw.println("Log ID,Timestamp,Personnel,Action,Table,Details,Office");
            for (ActivityLog l : filtered) {
                String details = (l.getNewValues() != null && !l.getNewValues().isBlank())
                        ? l.getNewValues() : ns(l.getOldValues());
                pw.printf("%d,%s,%s,%s,%s,%s,%s%n",
                        l.getLogId(),
                        csv(l.getCreatedAt() != null ? dtFmt.format(l.getCreatedAt()) : ""),
                        csv(ns(l.getPersonnelName())),
                        csv(ns(l.getAction())),
                        csv(ns(l.getTableName())),
                        csv(details),
                        csv(ns(l.getOfficeBranch())));
            }
            shell.getApp().getToast().success("CSV Exported", "Saved " + filtered.size() + " rows to " + file.getName());
        } catch (Exception ex) {
            shell.getApp().getToast().error("Export Failed", ex.getMessage());
        }
    }

    @Override
    public void refresh() {
        Task<Void> task = new Task<>() {
            List<ActivityLog> logs = List.of();
            int total, today, logins, admin;

            @Override
            protected Void call() {
                logs = logService.listRecent(500);
                try (Connection conn = DatabaseConnection.getConnection()) {
                    total = count(conn, "SELECT COUNT(*) FROM activity_logs");
                    today = count(conn, "SELECT COUNT(*) FROM activity_logs WHERE DATE(created_at) = CURDATE()");
                    logins = count(conn, "SELECT COUNT(*) FROM activity_logs WHERE action = 'LOGIN'");
                    admin = count(conn,
                            "SELECT COUNT(*) FROM activity_logs WHERE action IN "
                            + "('APPROVE','REJECT','SUSPEND','REACTIVATE','DELETE','ARCHIVE','RESTORE',"
                            + "'CREATE_VIOLATION','UPDATE_VIOLATION','DELETE_VIOLATION','ADD_PERSONNEL','EDIT_PERSONNEL','DELETE_PERSONNEL')");
                } catch (Exception ignored) {
                }
                return null;
            }

            @Override
            protected void succeeded() {
                lblTotal.setText("Total Logs: " + total);
                lblToday.setText("Today: " + today);
                lblLogins.setText("Logins: " + logins);
                lblAdmin.setText("Admin Actions: " + admin);
                master.setAll(logs);
                applyFilter();
            }
        };
        Thread t = new Thread(task, "tvims-audit-load");
        t.setDaemon(true);
        t.start();
    }

    private static int count(Connection conn, String sql) {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception ignored) {
        }
        return 0;
    }

    private static String csv(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static String ns(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }

    private static boolean contains(String v, String q) {
        return v != null && v.toLowerCase(Locale.ROOT).contains(q);
    }
}

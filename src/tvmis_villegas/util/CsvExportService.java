package tvmis_villegas.util;

import java.awt.Component;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.table.TableModel;

/**
 * Single point for exporting table data to CSV in TVMIS.
 *
 * <p>Replaces the duplicated CSV-writing logic formerly scattered across
 * {@code ReportsPanel}, {@code AuditLogsPanel}, and other panels.</p>
 *
 * <pre>
 * new CsvExportService()
 *     .headers(List.of("ID", "Violator", "Fine", "Status"))
 *     .rows(tableModelRows)
 *     .suggestedFileName("tvmis_export_" + timestamp + ".csv")
 *     .title("Export to CSV")
 *     .export(parentComponent);
 * </pre>
 */
public class CsvExportService {

    private List<String> headers;
    private List<List<String>> rows;
    private String suggestedFileName = "export.csv";
    private String title = "Export to CSV";
    private String reportTitle = "TVMIS Export";

    public CsvExportService headers(List<String> headers) {
        this.headers = headers;
        return this;
    }

    public CsvExportService rows(List<List<String>> rows) {
        this.rows = rows;
        return this;
    }

    public CsvExportService suggestedFileName(String suggestedFileName) {
        this.suggestedFileName = suggestedFileName;
        return this;
    }

    public CsvExportService title(String title) {
        this.title = title;
        return this;
    }

    /** Optional title shown at the top of the exported file. */
    public CsvExportService reportTitle(String reportTitle) {
        this.reportTitle = reportTitle;
        return this;
    }

    /**
     * Build row strings from a {@link TableModel} (all columns, all rows).
     */
    public static List<List<String>> fromTableModel(TableModel model) {
        java.util.List<List<String>> out = new java.util.ArrayList<>();
        for (int r = 0; r < model.getRowCount(); r++) {
            java.util.List<String> row = new java.util.ArrayList<>();
            for (int c = 0; c < model.getColumnCount(); c++) {
                Object v = model.getValueAt(r, c);
                row.add(v == null ? "" : String.valueOf(v));
            }
            out.add(row);
        }
        return out;
    }

    /** Execute the export: chooser, write, then notify the user. */
    public boolean export(Component parent) {
        if (headers == null || rows == null) {
            UiNotify.error(parent, "Nothing to export.", title);
            return false;
        }
        if (rows.isEmpty()) {
            UiNotify.warn(parent, "No records to export.", title);
            return false;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setSelectedFile(new File(suggestedFileName));
        int result = chooser.showSaveDialog(parent);
        if (result != JFileChooser.APPROVE_OPTION) {
            return false;
        }

        File file = chooser.getSelectedFile();
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(reportTitle + " - LTO Region XI");
            writer.write(System.lineSeparator());
            writer.write("Generated: "
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            writer.write(System.lineSeparator());
            writer.write(System.lineSeparator());

            for (int i = 0; i < headers.size(); i++) {
                writer.write(escape(headers.get(i)));
                if (i < headers.size() - 1) {
                    writer.write(",");
                }
            }
            writer.write(System.lineSeparator());

            for (List<String> row : rows) {
                for (int i = 0; i < row.size(); i++) {
                    writer.write(escape(row.get(i)));
                    if (i < row.size() - 1) {
                        writer.write(",");
                    }
                }
                writer.write(System.lineSeparator());
            }

            UiNotify.success(parent,
                    "Exported " + rows.size() + " record(s) to " + file.getName(),
                    title);
            return true;
        } catch (IOException ex) {
            tvmis_villegas.util.ErrorReporter.unexpected("CsvExportService", ex);
            UiNotify.error(parent, "Export failed: " + ex.getMessage(),
                    "Export Error");
            return false;
        }
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}

package tvmis_villegas.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.List;
import tvmis_villegas.dao.ViolationSummary;

/**
 * Polymorphic Excel-compatible CSV report export implementation (writes UTF-8 BOM
 * so Microsoft Excel opens peso symbols and special characters cleanly).
 */
public class ExcelCsvReportExporter implements ReportExporter {

    @Override
    public String getFormatName() {
        return "Excel Spreadsheet CSV (*.csv)";
    }

    @Override
    public String getFileExtension() {
        return "csv";
    }

    @Override
    public void export(File destination, String title, String subtitle, List<ViolationSummary> records) throws IOException {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        try (FileOutputStream fos = new FileOutputStream(destination);
             OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
             PrintWriter pw = new PrintWriter(osw)) {
            fos.write(0xEF);
            fos.write(0xBB);
            fos.write(0xBF);

            pw.println(csv(title));
            pw.println(csv(subtitle));
            pw.println();
            pw.println("Apprehension ID,T.O.P. Number,Violator Name,License Number,Plate Number,"
                     + "Violation Type,Offense Number,Fine Amount,Apprehension Date,"
                     + "Apprehending Officer,LTO Office,Record Status");
            for (ViolationSummary s : records) {
                pw.printf("%d,%s,%s,%s,%s,%s,%d,%.2f,%s,%s,%s,%s%n",
                    s.violationId,
                    csv(s.topNumber != null ? s.topNumber : "UNISSUED"),
                    csv(s.violatorName),
                    csv(s.licenseNumber),
                    csv(s.plateNumber != null ? s.plateNumber : "N/A"),
                    csv(s.typeDescription),
                    s.offenseNumber,
                    s.fineAmount,
                    csv(s.violationDate != null ? sdf.format(s.violationDate) : ""),
                    csv(s.officerName != null ? s.officerName : ""),
                    csv(s.officeBranch != null ? s.officeBranch : ""),
                    csv(s.recordStatus != null ? s.recordStatus : s.paymentStatus));
            }
        }
    }

    private static String csv(String v) {
        if (v == null) return "";
        String clean = v.replace("\"", "\"\"");
        return "\"" + clean + "\"";
    }
}

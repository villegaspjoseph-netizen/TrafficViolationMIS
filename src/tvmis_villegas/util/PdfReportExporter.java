package tvmis_villegas.util;

import java.io.File;
import java.io.IOException;
import java.util.List;
import tvmis_villegas.dao.ViolationSummary;

/**
 * Polymorphic PDF report export implementation.
 */
public class PdfReportExporter implements ReportExporter {

    @Override
    public String getFormatName() {
        return "PDF Document (*.pdf)";
    }

    @Override
    public String getFileExtension() {
        return "pdf";
    }

    @Override
    public void export(File destination, String title, String subtitle, List<ViolationSummary> records) throws IOException {
        PDFGenerator.exportApprehensionReportPdf(destination, title, subtitle, records);
    }
}

package tvmis_villegas.util;

import java.io.File;
import java.io.IOException;
import java.util.List;
import tvmis_villegas.dao.ViolationSummary;

/**
 * Strategy interface for exporting TVMIS reports (polymorphic export formats).
 */
public interface ReportExporter {
    String getFormatName();
    String getFileExtension();
    void export(File destination, String title, String subtitle, List<ViolationSummary> records) throws IOException;
}

package tvmis_villegas.service;

import java.io.File;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.util.ReportExporter;

/**
 * Centralized Records & Reports service supporting filtering, analytics, and
 * polymorphic report exporting.
 */
public interface ReportService {
    List<ViolationSummary> searchRecords(String keyword, Timestamp fromDate, Timestamp toDate,
                                         String violationType, String officeName,
                                         Integer personnelId, String status);
    List<Object[]> getTopViolationTypes(int limit);
    List<Object[]> getViolationsByOffice();
    List<Object[]> getViolationsByStatus();
    int countTotalTops();
    int countTotalApprehensions();
    int countActiveApprehensions();
    int countSettledApprehensions();
    int countArchivedApprehensions();
    void exportReport(ReportExporter exporter, File destination, String title,
                      String subtitle, List<ViolationSummary> records) throws IOException;
}

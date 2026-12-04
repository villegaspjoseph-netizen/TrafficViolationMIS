package tvmis_villegas.service;

import java.io.File;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.dao.ReportDao;
import tvmis_villegas.dao.ViolationDao;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.Session;
import tvmis_villegas.util.ReportExporter;

public class ReportServiceImpl implements ReportService {

    private final ViolationDao violationDao;
    private final ReportDao reportDao;

    public ReportServiceImpl(ViolationDao violationDao, ReportDao reportDao) {
        this.violationDao = violationDao;
        this.reportDao = reportDao;
    }

    @Override
    public List<ViolationSummary> searchRecords(String keyword, Timestamp fromDate, Timestamp toDate,
                                                String violationType, String officeName,
                                                Integer personnelId, String status) {
        Session s = Session.getInstance();
        Integer scopedPersonnelId = personnelId;
        // Regular enforcement agents see their own apprehensions unless Administrator or Regional Personnel
        if (s.isLoggedIn() && s.isAgent() && !s.isAdministrator() && !s.isRegionalPersonnel()) {
            scopedPersonnelId = s.getPersonnelId();
        }
        return violationDao.filterWithDetails(keyword, fromDate, toDate, violationType, officeName, scopedPersonnelId, status);
    }

    @Override
    public List<Object[]> getTopViolationTypes(int limit) {
        return reportDao.getTopViolationTypes(limit);
    }

    @Override
    public List<Object[]> getViolationsByOffice() {
        return reportDao.getViolationsByOffice();
    }

    @Override
    public List<Object[]> getViolationsByStatus() {
        return reportDao.getViolationsByStatus();
    }

    @Override public int countTotalTops() { return reportDao.countTotalTops(); }
    @Override public int countTotalApprehensions() { return reportDao.countTotalApprehensions(); }
    @Override public int countActiveApprehensions() { return reportDao.countActiveApprehensions(); }
    @Override public int countSettledApprehensions() { return reportDao.countSettledApprehensions(); }
    @Override public int countArchivedApprehensions() { return reportDao.countArchivedApprehensions(); }

    @Override
    public void exportReport(ReportExporter exporter, File destination, String title,
                             String subtitle, List<ViolationSummary> records) throws IOException {
        exporter.export(destination, title, subtitle, records);
    }
}

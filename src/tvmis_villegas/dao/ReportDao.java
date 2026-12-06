package tvmis_villegas.dao;

import java.util.List;

public interface ReportDao {
    List<Object[]> getTopViolationTypes(int limit);
    List<Object[]> getViolationsByOffice();
    List<Object[]> getViolationsByStatus();
    int countTotalTops();
    int countTotalApprehensions();
    int countActiveApprehensions();
    int countSettledApprehensions();
    int countArchivedApprehensions();
}

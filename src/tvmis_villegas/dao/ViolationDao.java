package tvmis_villegas.dao;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.model.Violation;

public interface ViolationDao extends CrudOperations<Violation> {
    List<Violation> findAll();
    Violation findById(Integer id);
    List<Violation> findUnpaid();
    List<Violation> search(String keyword);
    int countPriorViolations(int violatorId, int violationTypeId);
    Double getApplicableFine(int violationTypeId, int offenseNumber);
    String getFineLegalReference(int violationTypeId);
    List<ViolationSummary> findAllWithDetails();
    List<ViolationSummary> searchWithDetails(String keyword);
    List<ViolationSummary> filterWithDetails(String keyword, Timestamp fromDate, Timestamp toDate,
                                             String violationTypeDesc, String officeName,
                                             Integer personnelId, String status);
    boolean save(Violation violation);
    boolean update(Violation violation);
    boolean setPaymentStatus(int violationId, String status);
    boolean isPaid(int violationId);
    boolean delete(Integer id);
    boolean hasLinkedTopOrArchive(int violationId);
    boolean setArchivedStatus(int violationId, String status);
    int getArchivedViolationsCount();
    void logActivity(int personnelId, String action, String tableName, int recordId,
                     String oldValues, String newValues);
}

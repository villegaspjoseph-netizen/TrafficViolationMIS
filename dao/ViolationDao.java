package tvmis_villegas.dao;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.model.Violation;

public interface ViolationDao {
    List<Violation> findAll();
    Violation findById(Integer id);
    List<Violation> findUnpaid();
    List<Violation> search(String keyword);
    boolean save(Violation violation);
    boolean update(Violation violation);
    boolean setPaymentStatus(int violationId, String status);
    boolean isPaid(int violationId);
    void logActivity(int personnelId, String action, String tableName, int recordId,
                     String oldValues, String newValues);
}

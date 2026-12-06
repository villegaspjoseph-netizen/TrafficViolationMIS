package tvmis_villegas.service;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.Violation;

public interface ViolationService {
    List<Violation> findAll();
    Violation findById(int id);
    List<Violation> findUnpaid();
    List<Violation> search(String keyword);
    List<ViolationSummary> findAllWithDetails();
    List<ViolationSummary> searchWithDetails(String keyword);
    boolean save(int violatorId, Integer vehicleId, int personnelId, int violationTypeId,
                 Timestamp violationDate, String location, String description, double fineAmount);
    boolean update(int id, int violatorId, Integer vehicleId, int personnelId,
                   int violationTypeId, Timestamp violationDate, String location,
                   String description, double fineAmount);
    boolean setPaymentStatus(int violationId, String status);
    boolean isPaid(int violationId);
    boolean delete(int id);
    boolean setArchivedStatus(int violationId, String status);
    int getArchivedViolationsCount();
    int countPriorViolations(int violatorId, int violationTypeId);
    Double getApplicableFine(int violationTypeId, int offenseNumber);
}

package tvmis_villegas.service;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.dao.ViolationSummary;

/**
 * Facade service for recording, updating, and deleting traffic apprehensions
 * with automatic offense/fine computation and personnel auto-population.
 */
public interface ApprehensionService {
    List<ViolationSummary> listAll();
    boolean recordApprehension(int violatorId, Integer vehicleId, int violationTypeId,
                               Timestamp date, String location, String remarks);
    boolean updateApprehension(int apprehensionId, int violatorId, Integer vehicleId, int violationTypeId,
                               int offenseNumber, Timestamp date, String location, String remarks);
    boolean deleteEligibleApprehension(int apprehensionId);
}

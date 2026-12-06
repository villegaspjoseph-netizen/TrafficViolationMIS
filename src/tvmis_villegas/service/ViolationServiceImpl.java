package tvmis_villegas.service;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.dao.ViolationDao;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.Violation;

public class ViolationServiceImpl implements ViolationService {

    private final ViolationDao dao;

    public ViolationServiceImpl(ViolationDao dao) { this.dao = dao; }

    @Override public List<Violation> findAll() { return dao.findAll(); }
    @Override public Violation findById(int id) { return dao.findById(id); }
    @Override public List<Violation> findUnpaid() { return dao.findUnpaid(); }
    @Override public List<Violation> search(String keyword) { return dao.search(keyword); }

    @Override public List<ViolationSummary> findAllWithDetails() { return dao.findAllWithDetails(); }

    @Override public List<ViolationSummary> searchWithDetails(String keyword) {
        return dao.searchWithDetails(keyword);
    }

    @Override
    public boolean save(int violatorId, Integer vehicleId, int personnelId, int violationTypeId,
                        Timestamp violationDate, String location, String description,
                        double fineAmount) {
        // Offense-tier fine: first/second/third offense from violation_fines,
        // falling back to fixed_fine, then to the flat violation_types fine.
        int offenseNumber = dao.countPriorViolations(violatorId, violationTypeId) + 1;
        Double tierFine = dao.getApplicableFine(violationTypeId, offenseNumber);
        double chargedFine = (tierFine != null) ? tierFine : fineAmount;

        Violation v = new Violation();
        v.setViolatorId(violatorId);
        v.setVehicleId(vehicleId);
        v.setPersonnelId(personnelId);
        v.setViolationTypeId(violationTypeId);
        v.setViolationDate(violationDate != null ? violationDate : new Timestamp(System.currentTimeMillis()));
        v.setViolationLocation(location != null ? location.trim() : "");
        v.setDescription(description != null ? description.trim() : "");
        v.setFineAmount(chargedFine);
        v.setPaymentStatus("UNPAID");
        return dao.save(v);
    }

    @Override
    public boolean update(int id, int violatorId, Integer vehicleId, int personnelId,
                          int violationTypeId, Timestamp violationDate, String location,
                          String description, double fineAmount) {
        Violation v = new Violation();
        v.setViolationId(id);
        v.setViolatorId(violatorId);
        v.setVehicleId(vehicleId);
        v.setPersonnelId(personnelId);
        v.setViolationTypeId(violationTypeId);
        v.setViolationDate(violationDate);
        v.setViolationLocation(location != null ? location.trim() : "");
        v.setDescription(description != null ? description.trim() : "");
        v.setFineAmount(fineAmount);
        return dao.update(v);
    }

    @Override public boolean setPaymentStatus(int violationId, String status) {
        return dao.setPaymentStatus(violationId, status);
    }
    @Override public boolean isPaid(int violationId) { return dao.isPaid(violationId); }
    @Override public boolean delete(int id) { return dao.delete(id); }
    @Override public int countPriorViolations(int violatorId, int violationTypeId) {
        return dao.countPriorViolations(violatorId, violationTypeId);
    }
    @Override public Double getApplicableFine(int violationTypeId, int offenseNumber) {
        return dao.getApplicableFine(violationTypeId, offenseNumber);
    }
    @Override public boolean setArchivedStatus(int violationId, String status) {
        return dao.setArchivedStatus(violationId, status);
    }
    @Override public int getArchivedViolationsCount() {
        return dao.getArchivedViolationsCount();
    }
}

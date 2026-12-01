package tvmis_villegas.service;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.dao.ViolationDao;
import tvmis_villegas.model.Violation;

public class ViolationServiceImpl implements ViolationService {

    private final ViolationDao dao;

    public ViolationServiceImpl(ViolationDao dao) { this.dao = dao; }

    @Override public List<Violation> findAll() { return dao.findAll(); }
    @Override public Violation findById(int id) { return dao.findById(id); }
    @Override public List<Violation> findUnpaid() { return dao.findUnpaid(); }
    @Override public List<Violation> search(String keyword) { return dao.search(keyword); }

    @Override
    public boolean save(int violatorId, Integer vehicleId, int personnelId, int violationTypeId,
                        Timestamp violationDate, String location, String description,
                        double fineAmount) {
        Violation v = new Violation();
        v.setViolatorId(violatorId);
        v.setVehicleId(vehicleId);
        v.setPersonnelId(personnelId);
        v.setViolationTypeId(violationTypeId);
        v.setViolationDate(violationDate != null ? violationDate : new Timestamp(System.currentTimeMillis()));
        v.setViolationLocation(location != null ? location.trim() : "");
        v.setDescription(description != null ? description.trim() : "");
        v.setFineAmount(fineAmount);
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
}

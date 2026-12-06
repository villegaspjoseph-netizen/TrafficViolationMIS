package tvmis_villegas.service;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.dao.ViolationDao;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.Violation;

public class ApprehensionServiceImpl implements ApprehensionService {

    private final ViolationDao violationDao;
    private final FineCalculationService fineService;
    private final ActivityLogService auditService;

    public ApprehensionServiceImpl(ViolationDao violationDao, FineCalculationService fineService,
                                   ActivityLogService auditService) {
        this.violationDao = violationDao;
        this.fineService = fineService;
        this.auditService = auditService;
    }

    @Override
    public List<ViolationSummary> listAll() {
        return violationDao.findAllWithDetails();
    }

    @Override
    public boolean recordApprehension(int violatorId, Integer vehicleId, int violationTypeId,
                                      Timestamp date, String location, String remarks) {
        AuthorizationService.requireApprehensionPrivilege("recording traffic apprehension");
        Session s = Session.getInstance();
        int personnelId = s.isLoggedIn() ? s.getPersonnelId() : 1;

        FineCalculationService.FineCalculationResult calc = fineService.calculate(violatorId, violationTypeId);
        Violation v = new Violation();
        v.setViolatorId(violatorId);
        v.setVehicleId(vehicleId);
        v.setPersonnelId(personnelId);
        v.setViolationTypeId(violationTypeId);
        v.setOfficeId(s.getOfficeId() > 0 ? s.getOfficeId() : null);
        v.setOffenseNumber(calc.offenseNumber);
        v.setViolationDate(date != null ? date : new Timestamp(System.currentTimeMillis()));
        v.setViolationLocation(location);
        v.setDescription(remarks);
        v.setFineAmount(calc.fineAmount);
        v.setPaymentStatus("UNPAID");
        v.setRecordStatus("ACTIVE");
        v.setOfficeBranch(s.getOfficeName());
        v.setDistrict(s.getDistrict());

        boolean ok = violationDao.save(v);
        if (ok) {
            auditService.log(personnelId, "CREATE_APPREHENSION", "violations", v.getViolationId(), null,
                "Recorded apprehension #" + v.getViolationId() + " (Offense #" + calc.offenseNumber
                + ", Fine PHP " + String.format("%.2f", calc.fineAmount) + ")");
        }
        return ok;
    }

    @Override
    public boolean updateApprehension(int apprehensionId, int violatorId, Integer vehicleId, int violationTypeId,
                                      int offenseNumber, Timestamp date, String location, String remarks) {
        AuthorizationService.requireApprehensionPrivilege("updating traffic apprehension");
        Session s = Session.getInstance();
        Violation existing = violationDao.findById(apprehensionId);
        if (existing == null) return false;
        // Regular users can only update their own unissued apprehensions unless admin
        if (s.isLoggedIn() && !s.isAdministrator() && existing.getPersonnelId() != s.getPersonnelId()) {
            throw new SecurityException("You may only update apprehension records you encoded.");
        }

        FineCalculationService.FineCalculationResult calc = fineService.calculateForOffense(violationTypeId, offenseNumber);
        existing.setViolatorId(violatorId);
        existing.setVehicleId(vehicleId);
        existing.setViolationTypeId(violationTypeId);
        existing.setOffenseNumber(calc.offenseNumber);
        existing.setViolationDate(date);
        existing.setViolationLocation(location);
        existing.setDescription(remarks);
        existing.setFineAmount(calc.fineAmount);

        boolean ok = violationDao.update(existing);
        if (ok) {
            int pid = s.isLoggedIn() ? s.getPersonnelId() : existing.getPersonnelId();
            auditService.log(pid, "UPDATE_APPREHENSION", "violations", apprehensionId, null,
                "Updated apprehension #" + apprehensionId);
        }
        return ok;
    }

    @Override
    public boolean deleteEligibleApprehension(int apprehensionId) {
        AuthorizationService.requireApprehensionPrivilege("deleting eligible apprehension");
        Session s = Session.getInstance();
        Violation existing = violationDao.findById(apprehensionId);
        if (existing == null) return false;
        if (s.isLoggedIn() && !s.isAdministrator() && existing.getPersonnelId() != s.getPersonnelId()) {
            throw new SecurityException("Only Administrator or the encoding officer may delete eligible unissued records.");
        }
        if (violationDao.hasLinkedTopOrArchive(apprehensionId)) {
            return false;
        }
        boolean ok = violationDao.delete(apprehensionId);
        if (ok) {
            int pid = s.isLoggedIn() ? s.getPersonnelId() : existing.getPersonnelId();
            auditService.log(pid, "DELETE_APPREHENSION", "violations", apprehensionId, null,
                "Deleted eligible apprehension #" + apprehensionId);
        }
        return ok;
    }
}

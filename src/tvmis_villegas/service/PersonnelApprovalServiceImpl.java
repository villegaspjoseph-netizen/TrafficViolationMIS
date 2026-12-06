package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.PersonnelApprovalDAO;
import tvmis_villegas.dao.PersonnelApprovalDAOImpl;
import tvmis_villegas.model.PersonnelRegistration;
import tvmis_villegas.region.RegionXiService;
import tvmis_villegas.region.RegistrationResult;

/**
 * Implementation of {@link PersonnelApprovalService}.
 * Read operations go through {@link PersonnelApprovalDAOImpl}.
 * Write operations delegate to {@link RegionXiService} which handles
 * database transactions and foreign-key consistency.
 */
public class PersonnelApprovalServiceImpl implements PersonnelApprovalService {

    private final PersonnelApprovalDAO dao;

    public PersonnelApprovalServiceImpl() {
        this.dao = new PersonnelApprovalDAOImpl();
    }

    public PersonnelApprovalServiceImpl(PersonnelApprovalDAO dao) {
        this.dao = dao;
    }

    @Override
    public List<PersonnelRegistration> findAllRegistrations() {
        try {
            return dao.findAll();
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return java.util.Collections.emptyList();
        }
    }

    @Override
    public List<PersonnelRegistration> findRegistrationsByStatus(String status) {
        try {
            return dao.findByStatus(status);
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return java.util.Collections.emptyList();
        }
    }

    @Override
    public List<PersonnelRegistration> searchRegistrations(String keyword) {
        try {
            return dao.search(keyword);
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return java.util.Collections.emptyList();
        }
    }

    @Override
    public List<PersonnelRegistration> findRegistrationsByStatusAndSearch(String status, String keyword) {
        try {
            return dao.findByStatusAndSearch(status, keyword);
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return java.util.Collections.emptyList();
        }
    }

    @Override
    public List<String> findAllPositions() {
        try {
            return dao.findAllPositions();
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return java.util.Collections.emptyList();
        }
    }

    @Override
    public List<String> findAllOffices() {
        try {
            return dao.findAllOffices();
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return java.util.Collections.emptyList();
        }
    }

    @Override
    public int countPending() {
        try {
            return dao.countPending();
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return 0;
        }
    }

    @Override
    public int countApproved() {
        try {
            return dao.countApproved();
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return 0;
        }
    }

    @Override
    public int countRejected() {
        try {
            return dao.countRejected();
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return 0;
        }
    }

    @Override
    public int countTotal() {
        try {
            return dao.countTotal();
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return 0;
        }
    }

    @Override
    public PersonnelRegistration findRegistrationByRequestId(int requestId) {
        try {
            return dao.findByRequestId(requestId);
        } catch (Exception e) {
            tvmis_villegas.util.ErrorReporter.unexpected("PersonnelApprovalService", e);
            return null;
        }
    }

    @Override
    public RegistrationResult approveRegistration(int requestId, int administratorPersonnelId) {
        return RegionXiService.approve(requestId, administratorPersonnelId);
    }

    @Override
    public RegistrationResult rejectRegistration(int requestId, int administratorPersonnelId, String rejectionReason) {
        return RegionXiService.reject(requestId, administratorPersonnelId, rejectionReason);
    }

    @Override
    public RegistrationResult deactivateAccount(int requestId, int administratorPersonnelId) {
        return RegionXiService.suspend(requestId, administratorPersonnelId);
    }

    @Override
    public RegistrationResult reactivateAccount(int requestId, int administratorPersonnelId) {
        return RegionXiService.reactivate(requestId, administratorPersonnelId);
    }

    @Override
    public RegistrationResult deleteRejectedRegistration(int requestId, int administratorPersonnelId) {
        return RegionXiService.deleteRejected(requestId, administratorPersonnelId);
    }
}

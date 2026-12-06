package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.PersonnelRegistration;
import tvmis_villegas.region.RegistrationResult;

/**
 * Business logic service for personnel registration approval.
 * Coordinates between the DAO (read operations) and RegionXiService
 * (write operations with transactions).
 */
public interface PersonnelApprovalService {

    List<PersonnelRegistration> findAllRegistrations();

    List<PersonnelRegistration> findRegistrationsByStatus(String status);

    List<PersonnelRegistration> searchRegistrations(String keyword);

    List<PersonnelRegistration> findRegistrationsByStatusAndSearch(String status, String keyword);

    List<String> findAllPositions();

    List<String> findAllOffices();

    int countPending();

    int countApproved();

    int countRejected();

    int countTotal();

    PersonnelRegistration findRegistrationByRequestId(int requestId);

    /** Approves a pending registration. Returns success/failure result. */
    RegistrationResult approveRegistration(int requestId, int administratorPersonnelId);

    /** Rejects a pending registration with a reason. */
    RegistrationResult rejectRegistration(int requestId, int administratorPersonnelId, String rejectionReason);

    /** Deactivates (suspends) an approved account. */
    RegistrationResult deactivateAccount(int requestId, int administratorPersonnelId);

    /** Reactivates a deactivated account. */
    RegistrationResult reactivateAccount(int requestId, int administratorPersonnelId);

    /** Deletes a rejected registration request. */
    RegistrationResult deleteRejectedRegistration(int requestId, int administratorPersonnelId);
}

package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.RegistrationDocument;

public interface RegistrationDocumentService {
    List<RegistrationDocument> findAll();
    List<RegistrationDocument> findByPersonnelId(int personnelId);
    boolean create(RegistrationDocument doc);
    boolean updateStatus(int documentId, String status, Integer verifiedBy);
}

package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.DigitalTop;

public interface DigitalTopDao extends CrudOperations<DigitalTop> {
    DigitalTop findByApprehensionId(int apprehensionId);
    DigitalTop findByTopNumber(String topNumber);
    List<DigitalTop> findAll();
    boolean saveWithPermit(DigitalTop top, tvmis_villegas.model.TopPermit permit, String violationCode, String violationDesc);
    boolean updateStatusByApprehension(int apprehensionId, String newStatus);
    boolean updateDocumentPath(int topId, String documentPath);
    String generateNextTopNumber();
}

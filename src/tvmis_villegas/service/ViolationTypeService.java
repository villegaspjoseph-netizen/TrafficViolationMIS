package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.ViolationType;

public interface ViolationTypeService {
    List<ViolationType> findAll();
    List<ViolationType> findActive();
    ViolationType findById(int id);
    double getFineAmount(int violationTypeId);
    boolean save(String violationCode, String description, double fineAmount);
    boolean update(int id, String violationCode, String description, double fineAmount,
                   boolean active);
    boolean delete(int id);
}

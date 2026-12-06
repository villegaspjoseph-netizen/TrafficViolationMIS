package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.ViolationType;

public interface ViolationTypeDao {
    List<ViolationType> findAll();
    List<ViolationType> findActive();
    ViolationType findById(Integer id);
    double getFineAmount(int violationTypeId);
    boolean save(ViolationType violationType);
    boolean update(ViolationType violationType);
    boolean delete(int id);
}

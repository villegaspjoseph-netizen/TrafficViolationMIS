package tvmis_villegas.dao;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.model.TopPermit;

public interface TopPermitDao {
    boolean save(TopPermit permit);
    TopPermit findById(Integer id);
    TopPermit findByPermitNumber(String permitNumber);
    List<TopPermit> findAll();
    List<TopPermit> search(String keyword);
    boolean update(TopPermit permit);
    boolean delete(Integer id);
    boolean saveViolations(int topPermitId, List<String> violationCodes);
    boolean deleteViolations(int topPermitId);
    List<Object[]> listViolationTypes();
    List<Object[]> listViolations(int topPermitId);
}

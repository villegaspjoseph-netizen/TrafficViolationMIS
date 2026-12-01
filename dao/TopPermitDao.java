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
}

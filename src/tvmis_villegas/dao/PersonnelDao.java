package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.Personnel;

public interface PersonnelDao extends CrudOperations<Personnel> {
    List<Personnel> findAll();
    Personnel findById(Integer id);
    List<Personnel> search(String keyword);
    boolean save(Personnel personnel);
    boolean update(Personnel personnel);
}

package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.Personnel;

public interface PersonnelService {
    List<Personnel> findAll();
    Personnel findById(int id);
    List<Personnel> search(String keyword);
    boolean save(String fullName, String contactNumber, String address, String position);
    boolean update(int id, String fullName, String contactNumber, String address,
                   String position);

    /**
     * Loads a paginated page of personnel from a single JOINed query.
     */
    List<Personnel> findAll(int offset, int pageSize, String keyword, String status);

    /**
     * Returns the total count of personnel matching the search/filter criteria.
     */
    int count(String keyword, String status);

    boolean save(Personnel personnel);
    boolean update(Personnel personnel);
}

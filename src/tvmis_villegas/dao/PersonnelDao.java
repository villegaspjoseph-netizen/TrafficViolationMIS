package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.Personnel;

public interface PersonnelDao extends CrudOperations<Personnel> {
    List<Personnel> findAll();
    Personnel findById(Integer id);
    List<Personnel> search(String keyword);
    boolean save(Personnel personnel);
    boolean update(Personnel personnel);
    boolean delete(Integer id);

    /**
     * Permanently removes a personnel record and all related rows
     * (users, employees, user_accounts) in a single transaction.
     * Returns false if the personnel cannot be deleted (e.g. has
     * apprehension/violation records).
     */
    boolean hardDelete(Integer id);

    /**
     * Loads a paginated page of personnel from a single JOINed query.
     *
     * @param offset   zero-based row offset
     * @param pageSize maximum rows to return
     * @param keyword  optional search term (null/empty = no filter)
     * @param status   optional account status filter (null/"All" = no filter)
     * @param region   optional region filter (null/"All" = no filter)
     * @param district optional district filter (null/"All" = no filter)
     */
    List<Personnel> findAll(int offset, int pageSize, String keyword, String status,
                            String region, String district);

    /**
     * Returns the total count of personnel matching the same search/filter
     * criteria, used for pagination page-count calculation.
     */
    int count(String keyword, String status);

    /**
     * Returns the total count of personnel matching the same search/filter
     * criteria including region and district filters.
     */
    int count(String keyword, String status, String region, String district);
}

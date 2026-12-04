package tvmis_villegas.dao;

import java.util.List;

/**
 * Generic CRUD contract demonstrating abstraction across all entity DAOs.
 */
public interface CrudOperations<T> {
    boolean save(T object);
    boolean update(T object);
    boolean delete(int id);
    T getById(int id);
    List<T> getAll();
}

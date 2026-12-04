package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.util.ErrorReporter;

/**
 * Abstract base DAO providing shared connection + resource cleanup and
 * implementing {@link CrudOperations} for polymorphic data access.
 */
public abstract class GenericDao<T, ID> implements CrudOperations<T> {

    protected Connection conn() throws SQLException {
        return DatabaseConnection.getConnection();
    }

    protected void close(java.lang.AutoCloseable... resources) {
        for (java.lang.AutoCloseable r : resources) {
            if (r != null) {
                try { r.close(); } catch (Exception e) { ErrorReporter.close(r.getClass().getSimpleName(), e); }
            }
        }
    }

    public abstract List<T> findAll();
    public abstract T findById(ID id);
    @Override
    public abstract boolean save(T entity);
    @Override
    public abstract boolean update(T entity);
    public abstract boolean delete(ID id);

    @Override
    @SuppressWarnings("unchecked")
    public boolean delete(int id) {
        return delete((ID) Integer.valueOf(id));
    }

    @Override
    @SuppressWarnings("unchecked")
    public T getById(int id) {
        return findById((ID) Integer.valueOf(id));
    }

    @Override
    public List<T> getAll() {
        return findAll();
    }
}

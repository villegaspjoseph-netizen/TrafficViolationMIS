package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.util.ErrorReporter;

/**
 * Abstract base DAO providing shared connection + resource cleanup.
 * Inheritance is used here only to share common JDBC boilerplate,
 * not to model domain relationships.
 */
public abstract class GenericDao<T, ID> {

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
    public abstract boolean save(T entity);
    public abstract boolean update(T entity);
    public abstract boolean delete(ID id);
}

package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import tvmis_villegas.db.DatabaseConnection;

/**
 * Base data access object providing a shared connection helper.
 */
public class BaseDAO {

    protected Connection conn() throws SQLException {
        return DatabaseConnection.getConnection();
    }

    protected void close(java.lang.AutoCloseable... resources) {
        for (java.lang.AutoCloseable r : resources) {
            if (r != null) {
                try { r.close(); } catch (Exception ignored) {}
            }
        }
    }
}

package tvmis_villegas.util;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Centralized error reporting so exceptions are never silently swallowed.
 * DAOs and UI panels route caught exceptions here instead of bare
 * printStackTrace() or empty catch blocks.
 */
public final class ErrorReporter {

    private static final Logger LOG = Logger.getLogger(ErrorReporter.class.getName());

    private ErrorReporter() {
        // utility class
    }

    /** Log a SQLException with the operation and (optional) SQL that caused it. */
    public static void sql(String operation, String sql, SQLException e) {
        LOG.log(Level.WARNING, "SQL error during {0}: {1}", new Object[] { operation, sql == null ? "<none>" : sql });
        LOG.log(Level.WARNING, "  -> {0}", e.getMessage());
        e.printStackTrace();
    }

    /** Log a SQLException with the operation that caused it. */
    public static void sql(String operation, SQLException e) {
        sql(operation, null, e);
    }

    /** Log a failure while closing a JDBC resource. */
    public static void close(String resource, Throwable e) {
        LOG.log(Level.WARNING, "Failed to close {0}: {1}", new Object[] { resource, e.getMessage() });
    }

    /** Log an unexpected (non-SQL) error with context. */
    public static void unexpected(String context, Throwable e) {
        LOG.log(Level.WARNING, "Unexpected error in {0}: {1}", new Object[] { context, e.getMessage() });
    }
}

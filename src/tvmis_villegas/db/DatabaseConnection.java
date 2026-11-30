package tvmis_villegas.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Single, reusable database connection point for the whole TVMIS application.
 *
 * Connection configuration (preserved as required by the project spec):
 *   URL   : jdbc:mysql://localhost:3306/lto_system?useSSL=false
 *   User  : root
 *   Pass  : (configure below)
 *
 * Also bootstraps a default Administrator account (admin / admin123) on first
 * run so the system can be used immediately after importing the schema.
 */
public class DatabaseConnection {

    private static final String URL      = "jdbc:mysql://localhost:3306/lto_system"
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER     = "root";
    private static final String PASSWORD = "060324";

    private static Connection connection = null;
    private static boolean schemaChecked = false;

    private DatabaseConnection() {
        // utility class
    }

    /**
     * Returns a shared Connection, lazily creating it.
     */
    public static Connection getConnection() throws SQLException {
        if (connection == null || !connection.isValid(2)) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException e) {
                throw new SQLException("MySQL JDBC driver not found on classpath.", e);
            }
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            ensureSchema(connection);
        }
        return connection;
    }

    /**
     * Brings an existing lto_system database up to date with the columns the
     * registration form needs. Fresh imports of db/tvmis_schema.sql already
     * contain these columns; this keeps older databases working without a
     * manual ALTER TABLE.
     */
    private static void ensureSchema(Connection conn) {
        if (schemaChecked) {
            return;
        }
        try {
            addColumnIfMissing(conn, "personnel", "employee_id", "VARCHAR(30) NULL UNIQUE");
            addColumnIfMissing(conn, "personnel", "email", "VARCHAR(100) NULL");
            addColumnIfMissing(conn, "personnel", "office_branch", "VARCHAR(100) NULL");

            // Some existing installs have an older activity_logs shape
            // (log_id, user_id, action, details). The DAO writes the richer
            // audit columns, so add them when they are absent.
            addColumnIfMissing(conn, "activity_logs", "personnel_id", "INT NULL");
            addColumnIfMissing(conn, "activity_logs", "table_name", "VARCHAR(50) NULL");
            addColumnIfMissing(conn, "activity_logs", "record_id", "INT NULL");
            addColumnIfMissing(conn, "activity_logs", "old_values", "TEXT NULL");
            addColumnIfMissing(conn, "activity_logs", "new_values", "TEXT NULL");
            schemaChecked = true;
        } catch (SQLException e) {
            System.err.println("[Schema] Could not verify personnel columns: " + e.getMessage());
        }
    }

    private static void addColumnIfMissing(Connection conn, String table, String column, String definition)
            throws SQLException {
        String check = "SELECT COUNT(*) FROM information_schema.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
        try (PreparedStatement ps = conn.prepareStatement(check)) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return;
                }
            }
        }
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            System.out.println("[Schema] Added column " + table + "." + column);
        }
    }

    /**
     * Closes the shared connection (used on application shutdown).
     */
    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
            connection = null;
        }
    }

    /**
     * Seed a default admin if the users table is empty. Password is hashed at
     * runtime so no plaintext ever lands in SQL.
     */
    public static void bootstrapDefaultAdmin() throws Exception {
        java.sql.Connection conn = getConnection();
        java.util.List<String> usernames = new java.util.ArrayList<>();
        try (java.sql.Statement st = conn.createStatement();
             java.sql.ResultSet rs = st.executeQuery("SELECT username FROM users")) {
            while (rs.next()) {
                usernames.add(rs.getString(1));
            }
        }
        if (!usernames.isEmpty()) {
            return; // already seeded
        }

        tvmis_villegas.security.PasswordHasher hasher = new tvmis_villegas.security.PasswordHasher();
        String salt = hasher.generateSalt();
        String hash = hasher.hashPassword("admin123", salt);

        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO personnel (full_name, contact_number, address, position) " +
                "VALUES (?, ?, ?, ?)", java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "System Administrator");
            ps.setString(2, "09123456789");
            ps.setString(3, "LTO Central Office");
            ps.setString(4, "Administrator");
            ps.executeUpdate();
            try (java.sql.ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                int personnelId = keys.getInt(1);

                int roleId = 1; // Administrator role (inserted by schema)
                try (java.sql.PreparedStatement ps2 = conn.prepareStatement(
                        "INSERT INTO users (personnel_id, username, password_hash, role_id, is_active) " +
                        "VALUES (?, ?, ?, ?, 1)")) {
                    ps2.setInt(1, personnelId);
                    ps2.setString(2, "admin");
                    ps2.setString(3, hash);
                    ps2.setInt(4, roleId);
                    ps2.executeUpdate();
                }
            }
        }

        // audit log (non-fatal: a logging problem must not undo a successful seed)
        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO activity_logs (personnel_id, action, table_name, new_values) " +
                "VALUES (1, 'SEED_DEFAULT_ADMIN', 'users', 'Default administrator account created')")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[Bootstrap] Audit log skipped: " + e.getMessage());
        }

        System.out.println("[Bootstrap] Default admin created: admin / admin123");
    }
}

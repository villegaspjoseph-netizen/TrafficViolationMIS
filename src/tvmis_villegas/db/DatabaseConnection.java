package tvmis_villegas.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import tvmis_villegas.util.ErrorReporter;

/**
 * Single, reusable database connection point.
 * Uses encapsulated DbConfig instead of public static password fields.
 */
public class DatabaseConnection {

    private static DbConfig config = DbConfig.load();
    private static Connection connection = null;

    private DatabaseConnection() {
        // utility class
    }

    /**
     * Allows swapping configuration (e.g., for testing or production).
     * Abstraction boundary: callers don't need to know URL/user/pass.
     */
    public static void setConfig(DbConfig config) {
        DatabaseConnection.config = config;
        connection = null; // force reconnect with new config
    }

    public static DbConfig getConfig() {
        return config;
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found on classpath.", e);
        }
        // Return a fresh connection per call. DAOs use try-with-resources to close
        // their own connection, which avoids concurrent threads closing a shared
        // connection out from under each other (e.g. SwingWorker background threads).
        return DriverManager.getConnection(config.getUrl(), config.getUser(), config.getPassword());
    }

    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                ErrorReporter.close("shared Connection", e);
            }
            connection = null;
        }
    }

    public static void bootstrapDefaultAdmin() throws Exception {
        java.sql.Connection conn = getConnection();
        // Ensure the exclusive LTO Region XI tables and database guards exist
        // before any login or registration work starts.
        tvmis_villegas.region.RegionXiSchema.ensure(conn);
        tvmis_villegas.region.SystemPromptMigration.ensure(conn);
        java.util.List<String> usernames = new java.util.ArrayList<>();
        try (java.sql.Statement st = conn.createStatement();
             java.sql.ResultSet rs = st.executeQuery("SELECT username FROM users")) {
            while (rs.next()) {
                usernames.add(rs.getString(1));
            }
        }
        if (!usernames.isEmpty()) {
            repairBlankAdminPassword(conn);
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

        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO activity_logs (personnel_id, action, table_name, new_values) " +
                "VALUES (1, 'SEED_DEFAULT_ADMIN', 'users', 'Default administrator account created')")) {
            ps.executeUpdate();
        }

        System.out.println("[Bootstrap] Default admin created: admin / admin123");
    }

    /**
     * Repairs an administrator account whose password hash is missing or
     * malformed (which makes sign-in impossible). Only runs when there is no
     * usable hash, so a deliberately changed password is never overwritten.
     */
    private static void repairBlankAdminPassword(java.sql.Connection conn) throws SQLException {
        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT user_id, password_hash FROM users WHERE username = 'admin'")) {
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return;
                }
                String stored = rs.getString(2);
                if (stored != null && stored.split(":").length == 3) {
                    return; // valid hash, leave it alone
                }
                int userId = rs.getInt(1);
                tvmis_villegas.security.PasswordHasher hasher = new tvmis_villegas.security.PasswordHasher();
                String hash = hasher.hashPassword("admin123", hasher.generateSalt());
                try (java.sql.PreparedStatement fix = conn.prepareStatement(
                        "UPDATE users SET password_hash = ?, is_active = 1 WHERE user_id = ?")) {
                    fix.setString(1, hash);
                    fix.setInt(2, userId);
                    fix.executeUpdate();
                }
                System.out.println("[Bootstrap] Repaired admin password: admin / admin123");
            }
        }
    }
}

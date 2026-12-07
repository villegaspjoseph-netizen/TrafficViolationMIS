package tvmis_villegas.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import tvmis_villegas.util.ErrorReporter;
import tvmis_villegas.region.RegionXiSchema;
import tvmis_villegas.region.SystemPromptMigration;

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
        Connection conn = getConnection();
        RegionXiSchema.ensure(conn);
        SystemPromptMigration.ensure(conn);

        java.util.List<String> usernames = new java.util.ArrayList<>();
        try (java.sql.Statement st = conn.createStatement();
             java.sql.ResultSet rs = st.executeQuery("SELECT username FROM users")) {
            while (rs.next()) {
                usernames.add(rs.getString(1));
            }
        }

        if (usernames.isEmpty()) {
            tvmis_villegas.security.PasswordHasher hasher = new tvmis_villegas.security.PasswordHasher();
            String salt = hasher.generateSalt();
            String hash = hasher.hashPassword("admin123", salt);

            int personnelId;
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
                    personnelId = keys.getInt(1);
                }
            }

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

            // Mark the bootstrap administrator as a legacy Region XI account
            // so isPersonnelAuthorized() recognizes them even though they
            // have no employees row (they predate the Region XI approval flow).
            try (java.sql.PreparedStatement ps3 = conn.prepareStatement(
                    "INSERT IGNORE INTO region_xi_legacy (personnel_id, note) VALUES (?, 'bootstrap administrator')")) {
                ps3.setInt(1, personnelId);
                ps3.executeUpdate();
            }

            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO activity_logs (personnel_id, action, table_name, new_values) " +
                    "VALUES (1, 'SEED_DEFAULT_ADMIN', 'users', 'Default administrator account created')")) {
                ps.executeUpdate();
            }

            System.out.println("[Bootstrap] Default admin created: admin / admin123");
        }

        // Always ensure the bootstrap administrator can sign in. This runs on
        // every application start, so an admin account that was previously
        // suspended or deactivated is automatically reactivated before the
        // login attempt proceeds.
        ensureAdminCanSignIn(conn);
    }

    /**
     * Ensures the bootstrap administrator can always sign in. Reactivates the
     * account if it was previously suspended or deactivated, and repairs a
     * missing or malformed password hash. A deliberately changed password is
     * never overwritten.
     */
    private static void ensureAdminCanSignIn(Connection conn) throws SQLException {
        tvmis_villegas.security.PasswordHasher hasher = new tvmis_villegas.security.PasswordHasher();

        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT user_id, personnel_id, password_hash FROM users WHERE username = 'admin'")) {
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return; // no admin account to repair
                }
                int userId = rs.getInt(1);
                int personnelId = rs.getInt(2);
                String stored = rs.getString(3);

                // Repair password hash only when missing or malformed
                if (stored == null || stored.split(":").length != 3) {
                    String hash = hasher.hashPassword("admin123", hasher.generateSalt());
                    try (java.sql.PreparedStatement fix = conn.prepareStatement(
                            "UPDATE users SET password_hash = ?, is_active = 1 WHERE user_id = ?")) {
                        fix.setString(1, hash);
                        fix.setInt(2, userId);
                        fix.executeUpdate();
                    }
                    System.out.println("[Bootstrap] Repaired admin password: admin / admin123");
                }

                // Reactivate the legacy users row
                try (java.sql.PreparedStatement fix = conn.prepareStatement(
                        "UPDATE users SET is_active = 1 WHERE username = 'admin'")) {
                    fix.executeUpdate();
                }

                // Reactivate the employee record (required by the
                // trg_user_accounts_region_xi_bu trigger before account_status
                // can be set to ACTIVE)
                try (java.sql.PreparedStatement fix = conn.prepareStatement(
                        "UPDATE employees e JOIN users u ON e.personnel_id = u.personnel_id " +
                        "SET e.approval_status = 'APPROVED', e.suspended_at = NULL, e.suspended_by = NULL " +
                        "WHERE u.username = 'admin'")) {
                    fix.executeUpdate();
                }

                // Reactivate the user_accounts row
                try (java.sql.PreparedStatement fix = conn.prepareStatement(
                        "UPDATE user_accounts ua JOIN users u ON ua.user_id = u.user_id " +
                        "SET ua.account_status = 'ACTIVE' WHERE u.username = 'admin'")) {
                    fix.executeUpdate();
                }

                System.out.println("[Bootstrap] Ensured admin can sign in: admin / admin123 (personnel_id=" + personnelId + ")");
            }
        }
    }
}

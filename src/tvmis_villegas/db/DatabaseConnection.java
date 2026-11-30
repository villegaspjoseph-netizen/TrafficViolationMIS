package tvmis_villegas.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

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

    private static final String URL      = "jdbc:mysql://localhost:3306/lto_system?useSSL=false";
    private static final String USER     = "root";
    private static final String PASSWORD = "060324";

    private static Connection connection = null;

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
        }
        return connection;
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

        // audit log
        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO activity_logs (personnel_id, action, table_name, new_values) " +
                "VALUES (1, 'SEED_DEFAULT_ADMIN', 'users', 'Default administrator account created')")) {
            ps.executeUpdate();
        }

        System.out.println("[Bootstrap] Default admin created: admin / admin123");
    }
}

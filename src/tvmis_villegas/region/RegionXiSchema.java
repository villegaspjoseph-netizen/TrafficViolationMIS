package tvmis_villegas.region;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates and seeds the LTO Region XI tables:
 *
 * <ul>
 *   <li>{@code regions} — the one authorized region (Region XI – Davao Region)</li>
 *   <li>{@code lto_offices} — the nine authorized offices, each linked to a region</li>
 *   <li>{@code employees} — personnel details, office and approval status</li>
 *   <li>{@code user_accounts} — credentials and account approval status</li>
 * </ul>
 *
 * <p>The bootstrap is idempotent: it is safe to run on every start, and it
 * leaves the existing {@code personnel} / {@code users} tables untouched apart
 * from adding the legacy columns that older databases may be missing.</p>
 *
 * <p>Database triggers enforce the same restriction for direct SQL access,
 * not only for the Java UI: an office must belong to Region XI, an employee
 * must belong to a Region XI office, and a new user account always starts as
 * PENDING until an administrator approves it.</p>
 */
public final class RegionXiSchema {

    /** Region code stored in {@code regions.region_code}. */
    public static final String REGION_CODE = "XI";

    /** Official display name stored in {@code regions.region_name}. */
    public static final String REGION_NAME = "REGION XI \u2013 DAVAO REGION";

    /** The nine authorized LTO Region XI offices and their DB-backed location. */
    private static final String[][] OFFICES = {
        {"LTO Davao City North",              "Davao del Sur",    "Davao City"},
        {"LTO Davao City South",              "Davao del Sur",    "Davao City"},
        {"LTO Digos District Office",         "Davao del Sur",    "Digos City"},
        {"LTO Davao de Oro District Office",  "Davao de Oro",     "Nabunturan"},
        {"LTO Tagum District Office",         "Davao del Norte",  "Tagum City"},
        {"LTO Panabo District Office",        "Davao del Norte",  "Panabo City"},
        {"LTO Samal District Office",         "Davao del Norte",  "Island Garden City of Samal"},
        {"LTO Malita District Office",        "Davao Occidental", "Malita"},
        {"LTO Mati District Office",          "Davao Oriental",   "Mati City"}
    };

    private RegionXiSchema() {
        // utility class
    }

    /** Creates the Region XI tables, seeds them, and installs the guards. */
    public static synchronized void ensure(Connection conn) throws SQLException {
        boolean autoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(true);

            // Existing accounts from before Region XI enforcement are recorded
            // once, so they keep working while any personnel created later must
            // go through the Region XI approval flow.
            boolean migrateLegacyAccounts = !tableExists(conn, "region_xi_legacy");

            createTables(conn);
            cleanupUnusedTables(conn);
            ensureLegacyColumns(conn);
            seedRegion(conn);
            seedOffices(conn);
            seedProvinces(conn);
            seedMunicipalities(conn);
            seedBarangays(conn);
            seedRoles(conn);
            seedSamplePersonnel(conn);
            if (migrateLegacyAccounts) {
                markExistingPersonnelAsLegacy(conn);
            }
            createTriggers(conn);
        } finally {
            try {
                conn.setAutoCommit(autoCommit);
            } catch (SQLException ignored) {
                // The connection is still usable; nothing else to do.
            }
        }
    }

    private static void createTables(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS regions ("
                + " region_id INT AUTO_INCREMENT PRIMARY KEY,"
                + " region_code VARCHAR(10) NOT NULL UNIQUE,"
                + " region_name VARCHAR(100) NOT NULL UNIQUE,"
                + " is_active TINYINT(1) NOT NULL DEFAULT 1,"
                + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS lto_offices ("
                + " office_id INT AUTO_INCREMENT PRIMARY KEY,"
                + " region_id INT NOT NULL,"
                + " office_name VARCHAR(100) NOT NULL UNIQUE,"
                + " province VARCHAR(100) NOT NULL,"
                + " city_municipality VARCHAR(100) NOT NULL,"
                + " is_active TINYINT(1) NOT NULL DEFAULT 1,"
                + " is_authorized TINYINT(1) NOT NULL DEFAULT 0,"
                + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
                + " CONSTRAINT fk_lto_offices_region FOREIGN KEY (region_id)"
                + "   REFERENCES regions(region_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS provinces ("
                + " province_id INT AUTO_INCREMENT PRIMARY KEY,"
                + " region_id INT NOT NULL,"
                + " province_name VARCHAR(100) NOT NULL UNIQUE,"
                + " is_active TINYINT(1) NOT NULL DEFAULT 1,"
                + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
                + " CONSTRAINT fk_provinces_region FOREIGN KEY (region_id)"
                + "   REFERENCES regions(region_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS municipalities ("
                + " municipality_id INT AUTO_INCREMENT PRIMARY KEY,"
                + " province_id INT NOT NULL,"
                + " municipality_name VARCHAR(100) NOT NULL,"
                + " is_active TINYINT(1) NOT NULL DEFAULT 1,"
                + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
                + " CONSTRAINT fk_municipalities_province FOREIGN KEY (province_id)"
                + "   REFERENCES provinces(province_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS barangays ("
                + " barangay_id INT AUTO_INCREMENT PRIMARY KEY,"
                + " municipality_id INT NOT NULL,"
                + " barangay_name VARCHAR(100) NOT NULL,"
                + " is_active TINYINT(1) NOT NULL DEFAULT 1,"
                + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
                + " CONSTRAINT fk_barangays_municipality FOREIGN KEY (municipality_id)"
                + "   REFERENCES municipalities(municipality_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS login_history ("
                + " login_id INT AUTO_INCREMENT PRIMARY KEY,"
                + " user_id INT NULL,"
                + " attempted_username VARCHAR(50) NOT NULL,"
                + " status VARCHAR(20) NOT NULL,"
                + " login_time DATETIME DEFAULT CURRENT_TIMESTAMP,"
                + " logout_time DATETIME NULL,"
                + " CONSTRAINT fk_login_history_user FOREIGN KEY (user_id)"
                + "   REFERENCES users(user_id) ON DELETE SET NULL"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS employees ("
                + " employee_id INT AUTO_INCREMENT PRIMARY KEY,"
                + " personnel_id INT NULL UNIQUE,"
                + " employee_number VARCHAR(30) NOT NULL UNIQUE,"
                + " full_name VARCHAR(100) NOT NULL,"
                + " position VARCHAR(100) NOT NULL,"
                + " office_id INT NOT NULL,"
                + " email VARCHAR(100) NOT NULL UNIQUE,"
                + " contact_number VARCHAR(20) NOT NULL,"
                + " approval_status ENUM('PENDING','APPROVED','REJECTED','SUSPENDED') NOT NULL DEFAULT 'PENDING',"
                + " approved_at DATETIME NULL,"
                + " approved_by INT NULL,"
                + " suspended_at DATETIME NULL,"
                + " suspended_by INT NULL,"
                + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
                + " CONSTRAINT fk_employees_personnel FOREIGN KEY (personnel_id)"
                + "   REFERENCES personnel(personnel_id) ON DELETE SET NULL,"
                + " CONSTRAINT fk_employees_office FOREIGN KEY (office_id)"
                + "   REFERENCES lto_offices(office_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS user_accounts ("
                + " account_id INT AUTO_INCREMENT PRIMARY KEY,"
                + " employee_id INT NOT NULL UNIQUE,"
                + " user_id INT NULL UNIQUE,"
                + " username VARCHAR(50) NOT NULL UNIQUE,"
                + " password_hash VARCHAR(255) NOT NULL,"
                + " role_id INT NOT NULL,"
                + " account_status ENUM('PENDING','ACTIVE','INACTIVE','REJECTED')"
                + "   NOT NULL DEFAULT 'PENDING',"
                + " approved_at DATETIME NULL,"
                + " approved_by INT NULL,"
                + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
                + " CONSTRAINT fk_user_accounts_employee FOREIGN KEY (employee_id)"
                + "   REFERENCES employees(employee_id) ON DELETE CASCADE,"
                + " CONSTRAINT fk_user_accounts_user FOREIGN KEY (user_id)"
                + "   REFERENCES users(user_id) ON DELETE SET NULL,"
                + " CONSTRAINT fk_user_accounts_role FOREIGN KEY (role_id)"
                + "   REFERENCES roles(role_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS region_xi_legacy ("
                + " personnel_id INT PRIMARY KEY,"
                + " marked_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
                + " note VARCHAR(100),"
                + " CONSTRAINT fk_region_xi_legacy_personnel FOREIGN KEY (personnel_id)"
                + "   REFERENCES personnel(personnel_id) ON DELETE CASCADE"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        }
    }

    /**
     * Removes database objects that are no longer used by the application:
     * drops the {@code districts} table (its FK from {@code lto_offices} is
     * removed first) since location data is now captured as plain VARCHAR text
     * on the {@code personnel} table instead of via cascading dropdowns.
     */
    private static void cleanupUnusedTables(Connection conn) throws SQLException {
        try {
            // Remove the foreign key constraint from lto_offices -> districts
            try (Statement st = conn.createStatement()) {
                st.executeUpdate(
                    "ALTER TABLE lto_offices DROP FOREIGN KEY fk_lto_offices_district");
            } catch (SQLException ignored) {
                // Constraint may already be gone.
            }
            // Remove the now-unused district_id column from lto_offices
            // (the district VARCHAR column on lto_offices is still used)
            try {
                if (columnExists(conn, "lto_offices", "district_id")) {
                    try (Statement st = conn.createStatement()) {
                        st.executeUpdate("ALTER TABLE lto_offices DROP COLUMN district_id");
                    }
                }
            } catch (SQLException ignored) {}
        } catch (Exception ignored) {}

        // Drop the unused districts table if it still exists
        if (tableExists(conn, "districts")) {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("DROP TABLE districts");
            } catch (SQLException ignored) {}
        }
    }

    private static boolean tableExists(Connection conn, String table) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.tables "
                + "WHERE table_schema = DATABASE() AND table_name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /**
     * One-time migration: every account that already exists when the Region XI
     * tables are introduced is marked as a legacy account. New personnel must
     * instead be approved through {@code employees}/{@code user_accounts}.
     */
    private static void markExistingPersonnelAsLegacy(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(
                "INSERT IGNORE INTO region_xi_legacy (personnel_id, note) "
                + "SELECT personnel_id, 'legacy account migrated to Region XI' FROM personnel");
        }
    }

    /**
     * Older databases may not have the registration columns that the original
     * project added by hand. Add them without touching existing data.
     */
    private static void ensureLegacyColumns(Connection conn) throws SQLException {
        addColumnIfMissing(conn, "personnel", "employee_id", "VARCHAR(30) NULL");
        addColumnIfMissing(conn, "personnel", "email", "VARCHAR(100) NULL");
        addColumnIfMissing(conn, "personnel", "office_branch", "VARCHAR(100) NULL");
        addColumnIfMissing(conn, "personnel", "last_login", "DATETIME NULL");
        addColumnIfMissing(conn, "users", "is_active", "TINYINT(1) NOT NULL DEFAULT 1");
        addColumnIfMissing(conn, "lto_offices", "is_authorized",
                "TINYINT(1) NOT NULL DEFAULT 0");
        addColumnIfMissing(conn, "employees", "rejection_reason", "VARCHAR(500) NULL");
        addColumnIfMissing(conn, "employees", "suspended_at", "DATETIME NULL");
        addColumnIfMissing(conn, "employees", "suspended_by", "INT NULL");
        addUniqueIndexIfMissing(conn, "personnel", "employee_id", "uq_personnel_employee_id");

        // Address columns on personnel table — manually entered VARCHAR values
        // (replaces the old FK-based province_id / municipality_id / barangay_id)
        addColumnIfMissing(conn, "personnel", "province", "VARCHAR(100) NULL");
        addColumnIfMissing(conn, "personnel", "city_municipality", "VARCHAR(100) NULL");
        addColumnIfMissing(conn, "personnel", "barangay", "VARCHAR(100) NULL");
        addColumnIfMissing(conn, "personnel", "zip_code", "VARCHAR(10) NULL");

        // Add SUSPENDED to the user_accounts account_status enum if missing
        try {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                     "SELECT COLUMN_TYPE FROM information_schema.columns "
                     + "WHERE table_schema = DATABASE() AND table_name = 'user_accounts' "
                     + "AND column_name = 'account_status'")) {
                if (rs.next()) {
                    String colType = rs.getString(1);
                    if (colType != null && !colType.contains("SUSPENDED")) {
                        st.executeUpdate(
                            "ALTER TABLE user_accounts MODIFY COLUMN account_status "
                            + "ENUM('PENDING','ACTIVE','INACTIVE','REJECTED','SUSPENDED') "
                            + "NOT NULL DEFAULT 'PENDING'");
                    }
                }
            }
        } catch (SQLException ignored) {
            // Best-effort schema migration; existing tables already correct are left alone.
        }
    }

    private static void addColumnIfMissing(Connection conn, String table, String column,
            String definition) throws SQLException {
        if (columnExists(conn, table, column)) {
            return;
        }
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + definition);
        }
    }

    private static boolean columnExists(Connection conn, String table, String column)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.columns "
                + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static void addUniqueIndexIfMissing(Connection conn, String table, String column,
            String indexName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.statistics "
                + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ? "
                + "AND non_unique = 0";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return;
                }
            }
        }
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("ALTER TABLE `" + table + "` ADD UNIQUE KEY `"
                    + indexName + "` (`" + column + "`)");
        }
    }

    private static void seedRegion(Connection conn) throws SQLException {
        String sql = "INSERT INTO regions (region_code, region_name, is_active) VALUES (?, ?, 1) "
                + "ON DUPLICATE KEY UPDATE region_name = VALUES(region_name), is_active = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, REGION_CODE);
            ps.setString(2, REGION_NAME);
            ps.executeUpdate();
        }
    }

    private static void seedOffices(Connection conn) throws SQLException {
        int regionId = regionId(conn);
        String sql = "INSERT INTO lto_offices "
                + "(region_id, office_name, province, city_municipality, is_active, is_authorized) "
                + "VALUES (?, ?, ?, ?, 1, 1) "
                + "ON DUPLICATE KEY UPDATE region_id = VALUES(region_id), "
                + "province = VALUES(province), "
                + "city_municipality = VALUES(city_municipality), "
                + "is_active = 1, is_authorized = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String[] office : OFFICES) {
                ps.setInt(1, regionId);
                ps.setString(2, office[0]);
                ps.setString(3, office[1]);
                ps.setString(4, office[2]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Seeds Region XI provinces into the provinces table. */
    private static void seedProvinces(Connection conn) throws SQLException {
        int regionId = regionId(conn);
        String[] provinces = {
            "Davao del Sur", "Davao del Norte", "Davao de Oro",
            "Davao Occidental", "Davao Oriental"
        };
        String sql = "INSERT INTO provinces (region_id, province_name, is_active) VALUES (?, ?, 1) "
            + "ON DUPLICATE KEY UPDATE province_name = VALUES(province_name), is_active = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String p : provinces) {
                ps.setInt(1, regionId);
                ps.setString(2, p);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Seeds Davao Region cities/municipalities into the municipalities table. */
    private static void seedMunicipalities(Connection conn) throws SQLException {
        // province_id → list of municipalities
        java.util.Map<String, java.util.List<String>> data = new java.util.HashMap<>();
        data.put("Davao del Sur", java.util.Arrays.asList(
            "Davao City", "Digos City", "Santa Cruz", "Bansalan", "Magsaysay",
            "Matanao", "Kiblawan", "Sulop", "Padada", "Hagonoy"));
        data.put("Davao del Norte", java.util.Arrays.asList(
            "Tagum City", "Samal", "Panabo City", "New Corella", "San Isidro",
            "Sto. Tomas", "Kapalong", "Talaingod", "Carmen", "B.E. Dujali"));
        data.put("Davao de Oro", java.util.Arrays.asList(
            "Nabunturan", "Monkayo", "Compostela", "Montevista", "New Bataan",
            "Maragusan", "Mawab", "Macao", "Laak", "Pantukan"));
        data.put("Davao Occidental", java.util.Arrays.asList(
            "Malita", "Santa Maria", "Sarangani", "Don Marcelino", "Jose Abad Santos"));
        data.put("Davao Oriental", java.util.Arrays.asList(
            "Mati City", "Tagum City", "Lupon", "San Isidro", "Governor Generoso",
            "Banaybanay", "Cateel", "Baganga", "Cateel", "Manay"));

        for (java.util.Map.Entry<String, java.util.List<String>> entry : data.entrySet()) {
            String provinceName = entry.getKey();
            Integer provinceId = provinceIdByName(conn, provinceName);
            if (provinceId == null) continue;
            String sql = "INSERT INTO municipalities (province_id, municipality_name, is_active) VALUES (?, ?, 1) "
                + "ON DUPLICATE KEY UPDATE municipality_name = VALUES(municipality_name), is_active = 1";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (String muni : entry.getValue()) {
                    ps.setInt(1, provinceId);
                    ps.setString(2, muni);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
    }

    /** Seeds sample barangays into the barangays table. */
    private static void seedBarangays(Connection conn) throws SQLException {
        // Seed a few representative barangays per municipality for demo
        String sql = "SELECT municipality_id, municipality_name FROM municipalities WHERE is_active = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int muniId = rs.getInt("municipality_id");
                String muniName = rs.getString("municipality_name");
                String[] sampleBarangays = {"Poblacion", "Central", "Downtown", "Uptown", "Riverside"};
                String insSql = "INSERT INTO barangays (municipality_id, barangay_name, is_active) VALUES (?, ?, 1) "
                    + "ON DUPLICATE KEY UPDATE barangay_name = VALUES(barangay_name), is_active = 1";
                try (PreparedStatement ins = conn.prepareStatement(insSql)) {
                    for (String b : sampleBarangays) {
                        ins.setInt(1, muniId);
                        ins.setString(2, b + " - " + muniName);
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
            }
        }
    }

    private static Integer provinceIdByName(Connection conn, String provinceName) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT province_id FROM provinces WHERE province_name = ? AND region_id = ?")) {
            ps.setString(1, provinceName);
            ps.setInt(2, regionId(conn));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return null;
    }

    private static void seedRoles(Connection conn) throws SQLException {
        String[] roles = {"Administrator", "LTO Field Officer", "LTO Traffic Enforcer", "LTO REGIONAL PERSONNEL"};
        String sql = "INSERT INTO roles (role_name) VALUES (?) "
                + "ON DUPLICATE KEY UPDATE role_name = VALUES(role_name)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String role : roles) {
                ps.setString(1, role);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void seedSamplePersonnel(Connection conn) throws SQLException {
        int regionId = regionId(conn);

        // Get office ids for sample data
        java.util.List<Integer> officeIds = new java.util.ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT office_id FROM lto_offices WHERE region_id = " + regionId)) {
            while (rs.next()) {
                officeIds.add(rs.getInt(1));
            }
        }
        if (officeIds.isEmpty()) return;

        // Sample personnel data: (fullName, employeeNumber, position, officeIdx, email, contact, username, password, status, roleName)
        Object[][] sampleData = {
            {"Maria Santos Dela Cruz", "EMP-2024-001", "Administrator", 0, "maria.delacruz@lto.gov.ph", "09171110001", "admin", "admin123", "APPROVED", "Administrator"},
            {"Juan Reyes Aguilar", "EMP-2024-002", "LTO Field Officer", 1, "juan.aguilar@lto.gov.ph", "09171110002", "jaguilar", "password123", "APPROVED", "LTO Field Officer"},
            {"Ana Marie Castillo", "EMP-2024-003", "LTO Traffic Enforcer", 2, "ana.castillo@lto.gov.ph", "09171110003", "acastillo", "password123", "PENDING", "LTO Traffic Enforcer"},
            {"Robert Lim", "EMP-2024-004", "LTO Field Officer", 3, "robert.lim@lto.gov.ph", "09171110004", "rlim", "password123", "SUSPENDED", "LTO Field Officer"},
            {"Sheila Gomez", "EMP-2024-005", "LTO Traffic Enforcer", 4, "sheila.gomez@lto.gov.ph", "09171110005", "sgomez", "password123", "REJECTED", "LTO Traffic Enforcer"},
            {"Mark Anthony Velasco", "EMP-2024-006", "LTO REGIONAL PERSONNEL", 0, "mark.velasco@lto.gov.ph", "09171110006", "mvelasco", "password123", "APPROVED", "LTO REGIONAL PERSONNEL"},
            {"Grace Villanueva", "EMP-2024-007", "LTO Field Officer", 1, "grace.villanueva@lto.gov.ph", "09171110007", "gvillanueva", "password123", "PENDING", "LTO Field Officer"},
            {"Christian Bautista", "EMP-2024-008", "LTO Traffic Enforcer", 2, "christian.bautista@lto.gov.ph", "09171110008", "cbautista", "password123", "APPROVED", "LTO Traffic Enforcer"}
        };

        tvmis_villegas.security.PasswordHasher hasher = new tvmis_villegas.security.PasswordHasher();

        try (PreparedStatement psPersonnel = conn.prepareStatement(
                "INSERT INTO personnel (full_name, contact_number, address, position, office_branch, employee_id, email, last_login) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, NULL)", java.sql.Statement.RETURN_GENERATED_KEYS);
             PreparedStatement psEmployees = conn.prepareStatement(
                "INSERT INTO employees (personnel_id, employee_number, full_name, position, office_id, email, contact_number, approval_status, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())", java.sql.Statement.RETURN_GENERATED_KEYS);
             PreparedStatement psUsers = conn.prepareStatement(
                "INSERT INTO users (personnel_id, username, password_hash, role_id, is_active) "
                + "VALUES (?, ?, ?, ?, ?)", java.sql.Statement.RETURN_GENERATED_KEYS);
             PreparedStatement psUserAccounts = conn.prepareStatement(
                "INSERT INTO user_accounts (employee_id, user_id, username, password_hash, role_id, account_status, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, NOW())");
             PreparedStatement psCheckEmployee = conn.prepareStatement(
                "SELECT COUNT(*) FROM employees WHERE employee_number = ?")) {

            for (Object[] data : sampleData) {
                String fullName = (String) data[0];
                String employeeNumber = (String) data[1];
                String position = (String) data[2];
                int officeIdx = (Integer) data[3];
                String email = (String) data[4];
                String contact = (String) data[5];
                String username = (String) data[6];
                String password = (String) data[7];
                String status = (String) data[8];
                String roleName = (String) data[9];

                // Idempotent: skip if this employee_number already exists
                psCheckEmployee.setString(1, employeeNumber);
                try (ResultSet rs = psCheckEmployee.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        continue;
                    }
                }

                int officeId = officeIds.get(officeIdx % officeIds.size());
                String address = "LTO Region XI, Davao Region";
                boolean isActive = "APPROVED".equalsIgnoreCase(status);

                // Get role id
                int roleId = 2; // default to LTO Field Officer
                try (Statement st = conn.createStatement();
                     ResultSet rs = st.executeQuery("SELECT role_id FROM roles WHERE role_name = '" + roleName + "'")) {
                    if (rs.next()) roleId = rs.getInt(1);
                }

                // Insert personnel
                psPersonnel.setString(1, fullName);
                psPersonnel.setString(2, contact);
                psPersonnel.setString(3, address);
                psPersonnel.setString(4, position);
                psPersonnel.setString(5, "LTO Region XI");
                psPersonnel.setString(6, employeeNumber);
                psPersonnel.setString(7, email);
                psPersonnel.executeUpdate();
                try (ResultSet keys = psPersonnel.getGeneratedKeys()) {
                    keys.next();
                    int personnelId = keys.getInt(1);

                    // Insert employees
                    psEmployees.setInt(1, personnelId);
                    psEmployees.setString(2, employeeNumber);
                    psEmployees.setString(3, fullName);
                    psEmployees.setString(4, position);
                    psEmployees.setInt(5, officeId);
                    psEmployees.setString(6, email);
                    psEmployees.setString(7, contact);
                    psEmployees.setString(8, status);
                    psEmployees.executeUpdate();
                    try (ResultSet eKeys = psEmployees.getGeneratedKeys()) {
                        eKeys.next();
                        int employeeId = eKeys.getInt(1);

                        // Hash password
                        String salt = hasher.generateSalt();
                        String hash = hasher.hashPassword(password, salt);

                        // Insert users
                        psUsers.setInt(1, personnelId);
                        psUsers.setString(2, username);
                        psUsers.setString(3, hash);
                        psUsers.setInt(4, roleId);
                        psUsers.setInt(5, isActive ? 1 : 0);
                        psUsers.executeUpdate();
                        try (ResultSet uKeys = psUsers.getGeneratedKeys()) {
                            uKeys.next();
                            int userId = uKeys.getInt(1);

                            // Insert user_accounts
                            String accountStatus = "APPROVED".equalsIgnoreCase(status) ? "ACTIVE"
                                    : "REJECTED".equalsIgnoreCase(status) ? "REJECTED"
                                    : "PENDING".equalsIgnoreCase(status) ? "PENDING" : "SUSPENDED";
                            psUserAccounts.setInt(1, employeeId);
                            psUserAccounts.setInt(2, userId);
                            psUserAccounts.setString(3, username);
                            psUserAccounts.setString(4, hash);
                            psUserAccounts.setInt(5, roleId);
                            psUserAccounts.setString(6, accountStatus);
                            psUserAccounts.executeUpdate();
                        }
                    }
                }
            }
        }
    }

    private static int regionId(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT region_id FROM regions WHERE region_code = ?")) {
            ps.setString(1, REGION_CODE);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Region XI row could not be created.");
    }

    // ================= DATABASE-LEVEL GUARDS =================

    private static void createTriggers(Connection conn) throws SQLException {
        createTrigger(conn, "trg_regions_region_xi_bi",
            "CREATE TRIGGER trg_regions_region_xi_bi BEFORE INSERT ON regions "
            + "FOR EACH ROW BEGIN "
            + "  IF NEW.region_code <> 'XI' THEN "
            + "    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = "
            + "      'TVMIS is restricted to LTO Region XI (Davao Region).'; "
            + "  END IF; "
            + "END");

        createTrigger(conn, "trg_regions_region_xi_bu",
            "CREATE TRIGGER trg_regions_region_xi_bu BEFORE UPDATE ON regions "
            + "FOR EACH ROW BEGIN "
            + "  IF NEW.region_code <> 'XI' THEN "
            + "    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = "
            + "      'TVMIS is restricted to LTO Region XI (Davao Region).'; "
            + "  END IF; "
            + "END");

        createTrigger(conn, "trg_lto_offices_region_xi_bi_v2",
            "CREATE TRIGGER trg_lto_offices_region_xi_bi_v2 BEFORE INSERT ON lto_offices "
            + "FOR EACH ROW BEGIN "
            + "  IF NEW.is_authorized <> 1 OR NOT EXISTS (SELECT 1 FROM regions r "
            + "                 WHERE r.region_id = NEW.region_id AND r.region_code = 'XI') THEN "
            + "    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = "
            + "      'Only authorized LTO Region XI offices may be stored.'; "
            + "  END IF; "
            + "END");

        createTrigger(conn, "trg_lto_offices_region_xi_bu_v2",
            "CREATE TRIGGER trg_lto_offices_region_xi_bu_v2 BEFORE UPDATE ON lto_offices "
            + "FOR EACH ROW BEGIN "
            + "  IF NEW.is_authorized <> 1 OR NOT EXISTS (SELECT 1 FROM regions r "
            + "                 WHERE r.region_id = NEW.region_id AND r.region_code = 'XI') THEN "
            + "    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = "
            + "      'Only authorized LTO Region XI offices may be stored.'; "
            + "  END IF; "
            + "END");

        createTrigger(conn, "trg_employees_region_xi_bi",
            "CREATE TRIGGER trg_employees_region_xi_bi BEFORE INSERT ON employees "
            + "FOR EACH ROW BEGIN "
            + "  IF NOT EXISTS (SELECT 1 FROM lto_offices o "
            + "                 JOIN regions r ON r.region_id = o.region_id "
            + "                 WHERE o.office_id = NEW.office_id AND r.region_code = 'XI') THEN "
            + "    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = "
            + "      'Employees must be assigned to an authorized LTO Region XI office.'; "
            + "  END IF; "
            + "END");

        createTrigger(conn, "trg_employees_region_xi_bu",
            "CREATE TRIGGER trg_employees_region_xi_bu BEFORE UPDATE ON employees "
            + "FOR EACH ROW BEGIN "
            + "  IF NOT EXISTS (SELECT 1 FROM lto_offices o "
            + "                 JOIN regions r ON r.region_id = o.region_id "
            + "                 WHERE o.office_id = NEW.office_id AND r.region_code = 'XI') THEN "
            + "    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = "
            + "      'Employees must be assigned to an authorized LTO Region XI office.'; "
            + "  END IF; "
            + "END");

        createTrigger(conn, "trg_user_accounts_region_xi_bi",
            "CREATE TRIGGER trg_user_accounts_region_xi_bi BEFORE INSERT ON user_accounts "
            + "FOR EACH ROW BEGIN "
            + "  IF NOT EXISTS (SELECT 1 FROM employees e "
            + "                 JOIN lto_offices o ON o.office_id = e.office_id "
            + "                 JOIN regions r ON r.region_id = o.region_id "
            + "                 WHERE e.employee_id = NEW.employee_id AND r.region_code = 'XI') THEN "
            + "    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = "
            + "      'Accounts must belong to a Region XI employee.'; "
            + "  END IF; "
            + "  IF NEW.account_status <> 'PENDING' THEN "
            + "    SET NEW.account_status = 'PENDING'; "
            + "  END IF; "
            + "END");

        createTrigger(conn, "trg_user_accounts_region_xi_bu",
            "CREATE TRIGGER trg_user_accounts_region_xi_bu BEFORE UPDATE ON user_accounts "
            + "FOR EACH ROW BEGIN "
            + "  IF NOT EXISTS (SELECT 1 FROM employees e "
            + "                 JOIN lto_offices o ON o.office_id = e.office_id "
            + "                 JOIN regions r ON r.region_id = o.region_id "
            + "                 WHERE e.employee_id = NEW.employee_id AND r.region_code = 'XI') THEN "
            + "    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = "
            + "      'Accounts must belong to a Region XI employee.'; "
            + "  END IF; "
            + "  IF NEW.account_status = 'ACTIVE' AND NOT EXISTS ("
            + "       SELECT 1 FROM employees e "
            + "       WHERE e.employee_id = NEW.employee_id "
            + "         AND e.approval_status = 'APPROVED') THEN "
            + "    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = "
            + "      'Account cannot be activated before administrator approval.'; "
            + "  END IF; "
            + "END");
    }

    private static void createTrigger(Connection conn, String name, String ddl) throws SQLException {
        if (triggerExists(conn, name)) {
            return;
        }
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(ddl);
        }
    }

    private static boolean triggerExists(Connection conn, String name) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.triggers "
                + "WHERE trigger_schema = DATABASE() AND trigger_name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}

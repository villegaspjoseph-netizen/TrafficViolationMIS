package tvmis_villegas.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import tvmis_villegas.security.PasswordHasher;

/**
 * TVMIS database seeder — automatically populates the {@code lto_system}
 * database with sample LTO Region XI personnel, users, employees, user
 * accounts, violators and vehicles.
 *
 * <p>Every insert uses a parameterized query and every password is hashed with
 * {@link PasswordHasher}, matching the application's security practices. New
 * user accounts are created as {@code PENDING} (inactive) and employees as
 * {@code PENDING} approval, exactly as the registration flow in
 * {@link tvmis_villegas.region.RegionXiService} does. An administrator must
 * approve them from Personnel Management before they can sign in. The bootstrap
 * administrator created by {@link DatabaseConnection#bootstrapDefaultAdmin()}
 * ({@code admin} / {@code admin123}) remains the account that can log in
 * immediately and approve the seeded accounts.</p>
 *
 * <p>The seeder is idempotent: it resolves roles and offices by name and skips
 * records whose unique key (employee number, email, username, license number,
 * plate number) already exists, so it can be run repeatedly without duplicating
 * data.</p>
 *
 * <h3>Build and run</h3>
 * <pre>
 * javac -cp "lib/mysql-connector-j-8.4.0.jar;src" src/tvmis_villegas/db/DatabaseSeeder.java -d classes
 * java -cp "classes;lib/mysql-connector-j-8.4.0.jar" tvmis_villegas.db.DatabaseSeeder
 * </pre>
 *
 * @author Claude Code
 */
public class DatabaseSeeder {

    private static final PasswordHasher HASHER = new PasswordHasher();
    private static final String DEFAULT_PASSWORD = "LtoRegionXI2026!";

    // ------------------------------------------------------------------
    // Seed data: personnel
    // (fullName, employeeId, email, contact, office, position,
    //  province, city, barangay, zip)
    // ------------------------------------------------------------------
    private static final Object[][] PERSONNEL = {
        {"Maria Santos", "EMP-2026-001", "maria.santos@lto.gov.ph", "+63 912 345 6789",
            "LTO Davao City North", "Administrator", "Davao del Sur", "Davao City", "Poblacion", "8000"},
        {"Juan Dela Cruz", "EMP-2026-002", "juan.delacruz@lto.gov.ph", "+63 915 234 5678",
            "LTO Davao City South", "LTO Field Officer", "Davao del Sur", "Davao City", "Bucana", "8000"},
        {"Ana Reyes", "EMP-2026-003", "ana.reyes@lto.gov.ph", "+63 917 345 6789",
            "LTO Digos District Office", "LTO Traffic Enforcer", "Davao del Sur", "Digos City", "Poblacion", "8002"},
        {"Pedro Lim", "EMP-2026-004", "pedro.lim@lto.gov.ph", "+63 918 456 7890",
            "LTO Davao de Oro District Office", "LTO Field Officer", "Davao de Oro", "Nabunturan", "Poblacion", "8806"},
        {"Grace Tan", "EMP-2026-005", "grace.tan@lto.gov.ph", "+63 919 567 8901",
            "LTO Tagum District Office", "LTO Traffic Enforcer", "Davao del Norte", "Tagum City", "Poblacion", "8100"},
        {"Ricky Gomez", "EMP-2026-006", "ricky.gomez@lto.gov.ph", "+63 920 678 9012",
            "LTO Panabo District Office", "LTO Field Officer", "Davao del Norte", "Panabo City", "Poblacion", "8105"},
        {"Leah Castro", "EMP-2026-007", "leah.castro@lto.gov.ph", "+63 921 789 0123",
            "LTO Samal District Office", "LTO Traffic Enforcer", "Davao del Norte", "Island Garden City of Samal", "Poblacion", "8116"},
        {"Marco Dizon", "EMP-2026-008", "marco.dizon@lto.gov.ph", "+63 922 890 1234",
            "LTO Malita District Office", "LTO Field Officer", "Davao Occidental", "Malita", "Poblacion", "8009"},
        {"Tessie Moreno", "EMP-2026-009", "tessie.moreno@lto.gov.ph", "+63 923 901 2345",
            "LTO Mati District Office", "LTO Traffic Enforcer", "Davao Oriental", "Mati City", "Poblacion", "8200"},
        {"Arnold Yu", "EMP-2026-010", "arnold.yu@lto.gov.ph", "+63 924 012 3456",
            "LTO Davao City North", "Administrator", "Davao del Sur", "Davao City", "Buhangin", "8000"},
        {"Sheila Padilla", "EMP-2026-011", "sheila.padilla@lto.gov.ph", "+63 925 123 4567",
            "LTO Davao City South", "LTO Field Officer", "Davao del Sur", "Davao City", "Matina", "8000"},
        {"Noel Bautista", "EMP-2026-012", "noel.bautista@lto.gov.ph", "+63 926 234 5678",
            "LTO Digos District Office", "LTO Traffic Enforcer", "Davao del Sur", "Digos City", "San Pedro", "8002"},
        {"Divina Flores", "EMP-2026-013", "divina.flores@lto.gov.ph", "+63 927 345 6789",
            "LTO Davao de Oro District Office", "LTO Field Officer", "Davao de Oro", "Nabunturan", "New Tubigon", "8806"},
        {"Elmer Torres", "EMP-2026-014", "elmer.torres@lto.gov.ph", "+63 928 456 7890",
            "LTO Tagum District Office", "LTO Traffic Enforcer", "Davao del Norte", "Tagum City", "Magugpo", "8100"},
        {"Joy Ramos", "EMP-2026-015", "joy.ramos@lto.gov.ph", "+63 929 567 8901",
            "LTO Panabo District Office", "LTO Field Officer", "Davao del Norte", "Panabo City", "San Francisco", "8105"},
    };

    // Seed data: violators
    // (fullName, licenseNumber, address, contact)
    private static final Object[][] VIOLATORS = {
        {"Antonio dela Cruz", "DL-2026-001", "Purok 1, Brgy. Poblacion, Davao City", "+63 912 111 2222"},
        {"Beatriz Reyes", "DL-2026-002", "Brgy. Bucana, Davao City", "+63 915 222 3333"},
        {"Carlos Mendez", "DL-2026-003", "Brgy. Poblacion, Digos City", "+63 917 333 4444"},
        {"Diana Santos", "DL-2026-004", "Brgy. Poblacion, Nabunturan", "+63 918 444 5555"},
        {"Eduardo Lim", "DL-2026-005", "Brgy. Poblacion, Tagum City", "+63 919 555 6666"},
        {"Felicia Gomez", "DL-2026-006", "Brgy. Poblacion, Panabo City", "+63 920 666 7777"},
        {"Gregorio Castro", "DL-2026-007", "Brgy. Poblacion, Samal", "+63 921 777 8888"},
        {"Helena Dizon", "DL-2026-008", "Brgy. Poblacion, Malita", "+63 922 888 9999"},
        {"Ignacio Moreno", "DL-2026-009", "Brgy. Poblacion, Mati City", "+63 923 999 0000"},
        {"Jocelyn Yu", "DL-2026-010", "Brgy. Buhangin, Davao City", "+63 924 000 1111"},
    };

    // Seed data: vehicles
    // (plateNumber, vehicleType, brand, model, color, yearModel)
    private static final Object[][] VEHICLES = {
        {"DAV-1001", "Motorcycle", "Honda", "XRM", "Red", "2019"},
        {"DAV-1002", "Tricycle", "Yamaha", "Mio", "Black", "2020"},
        {"DAV-1003", "Car", "Toyota", "Vios", "Silver", "2018"},
        {"DAV-1004", "Motorcycle", "Suzuki", "Raider", "Blue", "2021"},
        {"DAV-1005", "Car", "Mitsubishi", "Lancer", "White", "2017"},
        {"DAV-1006", "Tricycle", "Honda", "Beat", "Red", "2020"},
        {"DAV-1007", "Car", "Nissan", "Almera", "Grey", "2019"},
        {"DAV-1008", "Motorcycle", "Yamaha", "Sniper", "Black", "2022"},
        {"DAV-1009", "Car", "Toyota", "Innova", "White", "2020"},
        {"DAV-1010", "Truck", "Isuzu", "Elf", "Red", "2019"},
    };

    public static void main(String[] args) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            System.out.println("[TVMIS Seeder] Connected to " + DatabaseConnection.getConfig().getUrl());

            int seeded = seed(conn);

            System.out.println("[TVMIS Seeder] Seeding complete. " + seeded + " new row(s) inserted.");
            System.out.println("[TVMIS Seeder] New accounts are PENDING — approve them in Personnel Management.");
            System.out.println("[TVMIS Seeder] Bootstrap login: admin / admin123");
        } catch (SQLException e) {
            System.err.println("[TVMIS Seeder] Failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        } finally {
            if (conn != null) {
                try { conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    /**
     * Runs all seeding inside one transaction. Returns the number of newly
     * inserted rows.
     */
    private static int seed(Connection conn) throws SQLException {
        boolean autoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        int total = 0;
        try {
            total += ensureReferenceData(conn);
            total += seedPersonnelAndAccounts(conn);
            total += seedViolatorsAndVehicles(conn);
            conn.commit();
            return total;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            try { conn.setAutoCommit(autoCommit); } catch (SQLException ignored) {}
        }
    }

    /**
     * Ensures the Region XI reference data (roles, region, offices) exists so
     * the seeder works on a fresh database as well. Idempotent.
     */
    private static int ensureReferenceData(Connection conn) throws SQLException {
        int inserted = 0;

        // Roles
        String[][] roles = {
            {"Administrator", "Full access to the system"},
            {"LTO Field Officer", "Register violators and vehicles; record violations; generate Digital T.O.P.s"},
            {"LTO Traffic Enforcer", "Encode apprehension information; record violations; generate T.O.P.s subject to authorization"},
            {"LTO REGIONAL PERSONNEL", "Access records per assigned permissions; manage assigned administrative functions"},
        };
        for (String[] r : roles) {
            inserted += insertIgnore(conn,
                "INSERT IGNORE INTO roles (role_name, description) VALUES (?, ?)",
                r[0], r[1]);
        }

        // Region XI (the only region TVMIS serves)
        inserted += insertIgnore(conn,
            "INSERT IGNORE INTO regions (region_code, region_name) VALUES ('XI', 'REGION XI – DAVAO REGION')");

        // LTO offices (Region XI, authorized)
        String[][] offices = {
            {"LTO Davao City North", "Davao del Sur", "Davao City"},
            {"LTO Davao City South", "Davao del Sur", "Davao City"},
            {"LTO Digos District Office", "Davao del Sur", "Digos City"},
            {"LTO Davao de Oro District Office", "Davao de Oro", "Nabunturan"},
            {"LTO Tagum District Office", "Davao del Norte", "Tagum City"},
            {"LTO Panabo District Office", "Davao del Norte", "Panabo City"},
            {"LTO Samal District Office", "Davao del Norte", "Island Garden City of Samal"},
            {"LTO Malita District Office", "Davao Occidental", "Malita"},
            {"LTO Mati District Office", "Davao Oriental", "Mati City"},
        };
        Integer regionId = selectOneInt(conn,
            "SELECT region_id FROM regions WHERE region_code = 'XI'", new Object[0]);
        if (regionId == null) {
            throw new SQLException("Region XI is missing from the database.");
        }
        for (String[] o : offices) {
            inserted += insertIgnore(conn,
                "INSERT IGNORE INTO lto_offices (region_id, office_name, province, city_municipality, is_authorized) VALUES (?, ?, ?, ?, 1)",
                regionId, o[0], o[1], o[2]);
        }

        // Standard violation types (idempotent)
        String[][] violations = {
            {"LTO-01", "Driving Without License", "3000.00", "Republic Act No. 4136"},
            {"LTO-02", "Reckless Driving", "2000.00", "Republic Act No. 4136"},
            {"LTO-03", "Helmet Violation", "1500.00", "Republic Act No. 4136"},
            {"LTO-04", "Unregistered Motor Vehicle", "10000.00", "Republic Act No. 4136"},
            {"LTO-05", "Traffic Signs Violation", "1000.00", "Republic Act No. 4136"},
            {"LTO-06", "Illegal Parking", "1000.00", "Republic Act No. 4136"},
            {"LTO-07", "Seatbelt Violation", "1000.00", "Republic Act No. 4136"},
            {"LTO-08", "Colorum", "6000.00", "Republic Act No. 4136"},
            {"LTO-09", "No OR/CR", "1000.00", "Republic Act No. 4136"},
        };
        for (String[] v : violations) {
            inserted += insertIgnore(conn,
                "INSERT IGNORE INTO violation_types (violation_code, description, fine_amount, legal_reference) VALUES (?, ?, ?, ?)",
                v[0], v[1], v[2], v[3]);
        }

        return inserted;
    }

    /**
     * Seeds personnel, users, employees and user_accounts as one linked chain
     * per person. Idempotent.
     */
    private static int seedPersonnelAndAccounts(Connection conn) throws SQLException {
        int inserted = 0;
        String passwordHash = HASHER.hashPassword(DEFAULT_PASSWORD);

        for (Object[] p : PERSONNEL) {
            String fullName = (String) p[0];
            String employeeId = (String) p[1];
            String email = (String) p[2];
            String contact = (String) p[3];
            String officeName = (String) p[4];
            String position = (String) p[5];
            String province = (String) p[6];
            String city = (String) p[7];
            String barangay = (String) p[8];
            String zip = (String) p[9];

            Integer officeId = resolveOfficeId(conn, officeName);
            if (officeId == null) {
                System.out.println("[TVMIS Seeder] Skipping " + fullName
                    + ": office not found — " + officeName);
                continue;
            }
            Integer roleId = resolveRoleId(conn, position);
            if (roleId == null) {
                System.out.println("[TVMIS Seeder] Skipping " + fullName
                    + ": role not found — " + position);
                continue;
            }

            // personnel (1 row per person)
            Integer personnelId = getOrInsertPersonnel(conn, fullName, employeeId, email, contact,
                officeName, province, city, barangay, zip, position);
            if (personnelId == null) {
                continue; // duplicate, already present
            }
            inserted++;

            // users (login account, inactive until approved)
            String username = deriveUsername(fullName);
            getOrInsertUser(conn, personnelId, username, passwordHash, roleId, 0);
            inserted++;

            // employees (Region XI approval record)
            Integer employeeRecordId = getOrInsertEmployee(conn, personnelId, employeeId, fullName, position,
                officeId, email, contact);
            if (employeeRecordId == null) {
                continue;
            }
            inserted++;

            // user_accounts (credentials + approval workflow)
            getOrInsertUserAccount(conn, employeeRecordId, personnelId, username, passwordHash, roleId);
            inserted++;

            // Audit trail
            logActivity(conn, personnelId, "SEED_PERSONNEL", "personnel", personnelId,
                null, "Seeded LTO Region XI personnel: " + fullName);
        }
        return inserted;
    }

    /**
     * Seeds sample violators and vehicles. Idempotent.
     */
    private static int seedViolatorsAndVehicles(Connection conn) throws SQLException {
        int inserted = 0;
        for (int i = 0; i < VIOLATORS.length; i++) {
            Object[] v = VIOLATORS[i];
            String fullName = (String) v[0];
            String licenseNumber = (String) v[1];
            String address = (String) v[2];
            String contact = (String) v[3];

            Integer violatorId = getOrInsertViolator(conn, fullName, licenseNumber, address, contact);
            if (violatorId == null) {
                continue;
            }
            inserted++;

            Object[] veh = VEHICLES[i];
            Integer vehicleId = getOrInsertVehicle(conn, violatorId, (String) veh[0], (String) veh[1],
                (String) veh[2], (String) veh[3], (String) veh[4], (String) veh[5]);
            if (vehicleId == null) {
                continue;
            }
            inserted++;
        }
        return inserted;
    }

    /* ---------------------------------------------------------------- *
     *  get-or-insert helpers (idempotent)                              *
     * ---------------------------------------------------------------- */

    private static Integer getOrInsertPersonnel(Connection conn, String fullName, String employeeId,
            String email, String contact, String officeBranch, String province, String city,
            String barangay, String zip, String position) throws SQLException {
        Integer existing = selectOneInt(conn,
            "SELECT personnel_id FROM personnel WHERE employee_id = ?", employeeId);
        if (existing != null) {
            return existing;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO personnel (full_name, employee_id, email, contact_number, office_branch, " +
                "address, position, province, city_municipality, barangay, zip_code) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName);
            ps.setString(2, employeeId);
            ps.setString(3, email);
            ps.setString(4, contact);
            ps.setString(5, officeBranch);
            ps.setString(6, province + ", " + city + ", " + barangay + (zip != null ? ", " + zip : ""));
            ps.setString(7, position);
            ps.setString(8, province);
            ps.setString(9, city);
            ps.setString(10, barangay);
            ps.setString(11, zip);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    private static Integer getOrInsertUser(Connection conn, int personnelId, String username,
            String passwordHash, int roleId, int isActive) throws SQLException {
        Integer existing = selectOneInt(conn, "SELECT user_id FROM users WHERE username = ?", username);
        if (existing != null) {
            return existing;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO users (personnel_id, username, password_hash, role_id, is_active) " +
                "VALUES (?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, personnelId);
            ps.setString(2, username);
            ps.setString(3, passwordHash);
            ps.setInt(4, roleId);
            ps.setInt(5, isActive);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    private static Integer getOrInsertEmployee(Connection conn, int personnelId, String employeeNumber,
            String fullName, String position, int officeId, String email, String contact)
            throws SQLException {
        Integer existing = selectOneInt(conn,
            "SELECT employee_id FROM employees WHERE employee_number = ?", employeeNumber);
        if (existing != null) {
            return existing;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO employees (personnel_id, employee_number, full_name, position, office_id, " +
                "email, contact_number, approval_status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING')", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, personnelId);
            ps.setString(2, employeeNumber);
            ps.setString(3, fullName);
            ps.setString(4, position);
            ps.setInt(5, officeId);
            ps.setString(6, email);
            ps.setString(7, contact);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    private static void getOrInsertUserAccount(Connection conn, int employeeId, int personnelId,
            String username, String passwordHash, int roleId) throws SQLException {
        Integer existing = selectOneInt(conn,
            "SELECT account_id FROM user_accounts WHERE username = ?", username);
        if (existing != null) {
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO user_accounts (employee_id, user_id, username, password_hash, role_id, account_status) " +
                "VALUES (?, NULL, ?, ?, ?, 'PENDING')")) {
            ps.setInt(1, employeeId);
            ps.setString(2, username);
            ps.setString(3, passwordHash);
            ps.setInt(4, roleId);
            ps.executeUpdate();
        }
        // Link the user_accounts row to its users row (kept NULL on insert so the
        // trigger's PENDING default is honored; set user_id afterwards).
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE user_accounts SET user_id = ? WHERE employee_id = ? AND user_id IS NULL")) {
            ps.setInt(1, personnelId > 0 ? findUserIdByPersonnel(conn, personnelId) : 0);
            ps.setInt(2, employeeId);
            ps.executeUpdate();
        }
    }

    private static Integer getOrInsertViolator(Connection conn, String fullName, String licenseNumber,
            String address, String contact) throws SQLException {
        Integer existing = selectOneInt(conn,
            "SELECT violator_id FROM violators WHERE license_number = ?", licenseNumber);
        if (existing != null) {
            return existing;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO violators (full_name, license_number, address, contact_number) " +
                "VALUES (?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName);
            ps.setString(2, licenseNumber);
            ps.setString(3, address);
            ps.setString(4, contact);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    private static Integer getOrInsertVehicle(Connection conn, int violatorId, String plateNumber,
            String vehicleType, String brand, String model, String color, String yearModel)
            throws SQLException {
        Integer existing = selectOneInt(conn,
            "SELECT vehicle_id FROM vehicles WHERE plate_number = ?", plateNumber);
        if (existing != null) {
            return existing;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO vehicles (violator_id, plate_number, vehicle_type, brand, model, color, year_model) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, violatorId);
            ps.setString(2, plateNumber);
            ps.setString(3, vehicleType);
            ps.setString(4, brand);
            ps.setString(5, model);
            ps.setString(6, color);
            ps.setString(7, yearModel);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    /* ---------------------------------------------------------------- *
     *  resolvers                                                       *
     * ---------------------------------------------------------------- */

    private static Integer resolveRoleId(Connection conn, String roleName) throws SQLException {
        return selectOneInt(conn, "SELECT role_id FROM roles WHERE role_name = ?", roleName);
    }

    private static Integer resolveOfficeId(Connection conn, String officeName) throws SQLException {
        return selectOneInt(conn,
            "SELECT o.office_id FROM lto_offices o JOIN regions r ON r.region_id = o.region_id " +
            "WHERE o.office_name = ? AND r.region_code = 'XI'", officeName);
    }

    private static int findUserIdByPersonnel(Connection conn, int personnelId) throws SQLException {
        return selectOneInt(conn, "SELECT user_id FROM users WHERE personnel_id = ?", personnelId);
    }

    /* ---------------------------------------------------------------- *
     *  utilities                                                       *
     * ---------------------------------------------------------------- */

    /** Executes an {@code INSERT IGNORE} and returns the affected row count. */
    private static int insertIgnore(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return ps.executeUpdate();
        }
    }

    /** Returns the first column of the first row, or {@code null} when empty. */
    private static Integer selectOneInt(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return null;
    }

    private static int generatedId(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
        }
        throw new SQLException("The database did not return a generated id.");
    }

    /** Derives a lowercase username from a full name. */
    private static String deriveUsername(String fullName) {
        String base = fullName.toLowerCase().replaceAll("[^a-z0-9]+", "");
        return base;
    }

    private static void logActivity(Connection conn, int personnelId, String action, String tableName,
            int recordId, String oldValues, String newValues) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO activity_logs (personnel_id, action, table_name, record_id, old_values, new_values) " +
                "VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setInt(1, personnelId);
            ps.setString(2, action);
            ps.setString(3, tableName);
            ps.setInt(4, recordId);
            ps.setString(5, oldValues);
            ps.setString(6, newValues);
            ps.executeUpdate();
        }
    }
}

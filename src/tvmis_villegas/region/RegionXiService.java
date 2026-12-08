package tvmis_villegas.region;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.security.PasswordHasher;
import tvmis_villegas.util.ErrorReporter;

/**
 * Backend for the exclusive LTO Region XI registration system.
 *
 * <p>Every office, province and city value used by the registration frame is
 * read from the database. The registration itself is one transaction across
 * the legacy {@code personnel}/{@code users} tables and the new
 * {@code employees}/{@code user_accounts} tables, so a half-created account
 * can never be left behind.</p>
 *
 * <p>New accounts are always created as PENDING. An administrator activates
 * them from Settings → Pending Registrations. Until then, login is blocked by
 * both {@code users.is_active = 0} and {@code user_accounts.account_status}.</p>
 */
public final class RegionXiService {

    /** Value stored in {@code regions.region_code}. */
    public static final String REGION_CODE = RegionXiSchema.REGION_CODE;

    private static final String DEFAULT_ROLE = "LTO Field Officer";
    private static final PasswordHasher HASHER = new PasswordHasher();

    private static volatile boolean schemaChecked;

    private RegionXiService() {
        // utility class
    }

    /** Ensures the Region XI schema exists. Safe to call repeatedly. */
    public static synchronized void ensureSchema() throws SQLException {
        if (schemaChecked) {
            return;
        }
        RegionXiSchema.ensure(DatabaseConnection.getConnection());
        schemaChecked = true;
    }

    // ================= READ =================

    /** The official region name, read from the database. */
    public static String regionName() throws SQLException {
        ensureSchema();
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(
                "SELECT region_name FROM regions WHERE region_code = ?")) {
            ps.setString(1, REGION_CODE);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        }
        return RegionXiSchema.REGION_NAME;
    }

    /** All active authorized Region XI offices, ordered for the dropdown. */
    public static List<LtoOffice> listOffices() throws SQLException {
        ensureSchema();
        List<LtoOffice> offices = new ArrayList<>();
        String sql = "SELECT o.office_id, o.region_id, o.office_name, o.province, "
                + "o.city_municipality, o.is_active, r.region_code, r.region_name "
                + "FROM lto_offices o JOIN regions r ON r.region_id = o.region_id "
                + "WHERE r.region_code = ? AND o.is_active = 1 "
                + "ORDER BY o.office_name";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, REGION_CODE);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    offices.add(mapOffice(rs));
                }
            }
        }
        return offices;
    }

    // ================= ADDRESS LOADERS (Province / Municipality / Barangay) =================

    /** All active provinces in Region XI, ordered by name. */
    public static List<String> listProvinces() throws SQLException {
        ensureSchema();
        List<String> provinces = new ArrayList<>();
        String sql = "SELECT p.province_name FROM provinces p "
                + "JOIN regions r ON r.region_id = p.region_id "
                + "WHERE r.region_code = ? AND p.is_active = 1 ORDER BY p.province_name";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, REGION_CODE);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) provinces.add(rs.getString(1));
            }
        }
        return provinces;
    }

    /** Province id by name within Region XI. Returns 0 if not found. */
    public static int provinceIdByName(String provinceName) throws SQLException {
        if (provinceName == null || provinceName.trim().isEmpty()) return 0;
        ensureSchema();
        String sql = "SELECT p.province_id FROM provinces p "
            + "JOIN regions r ON r.region_id = p.region_id "
            + "WHERE p.province_name = ? AND r.region_code = ? AND p.is_active = 1 LIMIT 1";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, provinceName.trim());
            ps.setString(2, REGION_CODE);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    /** All active municipalities for a given province id, ordered by name. */
    public static List<String> listMunicipalities(int provinceId) throws SQLException {
        if (provinceId <= 0) return java.util.Collections.emptyList();
        ensureSchema();
        List<String> municipalities = new ArrayList<>();
        String sql = "SELECT municipality_name FROM municipalities WHERE province_id = ? AND is_active = 1 ORDER BY municipality_name";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, provinceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) municipalities.add(rs.getString(1));
            }
        }
        return municipalities;
    }

    /** Municipality id by name within a province. Returns 0 if not found. */
    public static int municipalityIdByName(int provinceId, String municipalityName) throws SQLException {
        if (municipalityName == null || municipalityName.trim().isEmpty()) return 0;
        ensureSchema();
        String sql = "SELECT municipality_id FROM municipalities WHERE province_id = ? AND municipality_name = ? AND is_active = 1 LIMIT 1";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, provinceId);
            ps.setString(2, municipalityName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    /** All active barangays for a given municipality id, ordered by name. */
    public static List<String> listBarangays(int municipalityId) throws SQLException {
        if (municipalityId <= 0) return java.util.Collections.emptyList();
        ensureSchema();
        List<String> barangays = new ArrayList<>();
        String sql = "SELECT barangay_name FROM barangays WHERE municipality_id = ? AND is_active = 1 ORDER BY barangay_name";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, municipalityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) barangays.add(rs.getString(1));
            }
        }
        return barangays;
    }

    /** Barangay id by name within a municipality. Returns 0 if not found. */
    public static int barangayIdByName(int municipalityId, String barangayName) throws SQLException {
        if (barangayName == null || barangayName.trim().isEmpty()) return 0;
        ensureSchema();
        String sql = "SELECT barangay_id FROM barangays WHERE municipality_id = ? AND barangay_name = ? AND is_active = 1 LIMIT 1";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, municipalityId);
            ps.setString(2, barangayName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    /** Finds an office by its database id, or {@code null}. */
    public static LtoOffice findOffice(int officeId) throws SQLException {
        ensureSchema();
        return findOffice(DatabaseConnection.getConnection(), officeId);
    }

    private static LtoOffice findOffice(Connection conn, int officeId) throws SQLException {
        String sql = "SELECT o.office_id, o.region_id, o.office_name, o.province, "
                + "o.city_municipality, o.is_active, r.region_code, r.region_name "
                + "FROM lto_offices o JOIN regions r ON r.region_id = o.region_id "
                + "WHERE o.office_id = ? AND r.region_code = ? AND o.is_active = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, officeId);
            ps.setString(2, REGION_CODE);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapOffice(rs);
                }
            }
        }
        return null;
    }

    private static LtoOffice mapOffice(ResultSet rs) throws SQLException {
        LtoOffice office = new LtoOffice();
        office.setOfficeId(rs.getInt("office_id"));
        office.setRegionId(rs.getInt("region_id"));
        office.setOfficeName(rs.getString("office_name"));
        office.setProvince(rs.getString("province"));
        office.setCityMunicipality(rs.getString("city_municipality"));
        office.setActive(rs.getInt("is_active") == 1);
        office.setRegionCode(rs.getString("region_code"));
        office.setRegionName(rs.getString("region_name"));
        return office;
    }

    /**
     * Returns the approval state for a username: PENDING, ACTIVE, INACTIVE,
     * REJECTED, or {@code null} when the username does not exist.
     */
    public static String accountStatus(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        try {
            ensureSchema();
            String sql = "SELECT ua.account_status, u.is_active FROM users u "
                    + "LEFT JOIN user_accounts ua ON ua.user_id = u.user_id "
                    + "WHERE u.username = ?";
            try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
                ps.setString(1, username.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String status = rs.getString(1);
                        boolean active = rs.getInt(2) == 1;
                        if (status != null) {
                            if ("ACTIVE".equalsIgnoreCase(status) && !active) {
                                return "INACTIVE";
                            }
                            return status;
                        }
                        return active ? "ACTIVE" : "INACTIVE";
                    }
                }
            }
        } catch (SQLException e) {
            ErrorReporter.unexpected("UI", e);
        }
        return null;
    }

    /**
     * Backend authorization check used after a password match. New accounts
     * must have an APPROVED employee row at a Region XI office. Legacy
     * accounts (the bootstrap administrator and pre-existing demo users)
     * have no employee row and remain valid, preserving existing logins.
     */
    public static boolean isPersonnelAuthorized(int personnelId) {
        if (personnelId <= 0) {
            return false;
        }
        try {
            ensureSchema();
            Connection conn = DatabaseConnection.getConnection();
            String approved = "SELECT 1 FROM employees e "
                    + "JOIN lto_offices o ON o.office_id = e.office_id "
                    + "JOIN regions r ON r.region_id = o.region_id "
                    + "WHERE e.personnel_id = ? AND e.approval_status = 'APPROVED' "
                    + "AND r.region_code = ?";
            try (PreparedStatement ps = conn.prepareStatement(approved)) {
                ps.setInt(1, personnelId);
                ps.setString(2, REGION_CODE);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return true;
                    }
                }
            }
            String legacy = "SELECT 1 FROM region_xi_legacy l "
                    + "WHERE l.personnel_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(legacy)) {
                ps.setInt(1, personnelId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            ErrorReporter.unexpected("UI", e);
            return false;
        }
    }

    /**
     * Region XI details for one personnel row, used by Employee Management.
     * Returns {@code null} for legacy personnel that have no employee record.
     */
    public static String[] employeeSummary(int personnelId) {
        try {
            ensureSchema();
            String sql = "SELECT e.employee_number, o.office_name, o.province, "
                    + "o.city_municipality, e.approval_status "
                    + "FROM employees e JOIN lto_offices o ON o.office_id = e.office_id "
                    + "JOIN regions r ON r.region_id = o.region_id "
                    + "WHERE e.personnel_id = ? AND r.region_code = ?";
            try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
                ps.setInt(1, personnelId);
                ps.setString(2, REGION_CODE);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return new String[]{
                            rs.getString(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getString(5)
                        };
                    }
                }
            }
        } catch (SQLException e) {
            ErrorReporter.unexpected("UI", e);
        }
        return null;
    }

    // ================= REGISTRATION =================

    /**
     * Validates and submits one registration with manually entered address fields.
     * Province, city/municipality, and barangay are stored as plain VARCHAR text
     * (no cascading dropdowns, no foreign key lookups). Zip code is a free-text field.
     */
    public static synchronized RegistrationResult register(String fullName, String employeeNumber,
            String position, int officeId, String email, String contactNumber,
            String username, String password, String confirmPassword,
            String province, String cityMunicipality, String barangay, String zipCode) {

        String inputError = validateInput(fullName, employeeNumber, position, officeId, email,
                contactNumber, username, password, confirmPassword,
                province, cityMunicipality, barangay);
        if (inputError != null) {
            return RegistrationResult.fail(inputError);
        }

        Connection conn = null;
        boolean autoCommit = true;
        try {
            ensureSchema();
            conn = DatabaseConnection.getConnection();
            autoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            LtoOffice office = findOffice(conn, officeId);
            if (office == null) {
                conn.rollback();
                return RegistrationResult.fail(
                    "The selected office is not an authorized LTO Region XI office.");
            }

            String duplicate = firstDuplicate(conn, employeeNumber, email, username);
            if (duplicate != null) {
                conn.rollback();
                return RegistrationResult.fail(duplicate);
            }

            int roleId = defaultRoleId(conn);
            String passwordHash = HASHER.hashPassword(password);
            String address = province + ", " + cityMunicipality + ", " + barangay
                + (zipCode != null && !zipCode.isEmpty() ? ", " + zipCode : "");

            int personnelId = insertPersonnel(conn, fullName, employeeNumber, email,
                    contactNumber, office, address, position,
                    province, cityMunicipality, barangay, zipCode);
            int userId = insertLegacyUser(conn, personnelId, username, passwordHash, roleId);
            int employeeId = insertEmployee(conn, personnelId, employeeNumber, fullName,
                    position, office, email, contactNumber);
            insertUserAccount(conn, employeeId, userId, username, passwordHash, roleId);

            conn.commit();
            return RegistrationResult.ok(
                "Registration submitted successfully.\n\n"
                + "Your account is pending administrator approval. "
                + "You will be able to sign in after an LTO Region XI administrator approves it.");
        } catch (SQLException e) {
            rollbackQuietly(conn);
            return RegistrationResult.fail(friendly(e));
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(autoCommit);
                } catch (SQLException ignored) {
                    // Keep the shared connection usable.
                }
            }
        }
    }

    private static String validateInput(String fullName, String employeeNumber, String position,
            int officeId, String email, String contactNumber, String username,
            String password, String confirmPassword,
            String province, String cityMunicipality, String barangay) {
        if (isBlank(fullName)) return "Full Name is required.";
        if (fullName.trim().length() < 3) return "Please enter the complete Full Name.";
        if (isBlank(employeeNumber)) return "Employee ID Number is required.";
        if (!employeeNumber.trim().matches("^[A-Za-z0-9._-]{3,30}$")) {
            return "Employee ID Number may contain letters, numbers, dots, dashes and underscores only.";
        }
        if (isBlank(position)) return "Position / Designation is required.";
        if (officeId <= 0) return "Please select an authorized LTO Region XI Office / Branch.";
        if (isBlank(email)) return "Email Address is required.";
        if (!email.trim().matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            return "Please enter a valid email address.";
        }
        if (isBlank(contactNumber)) return "Contact Number is required.";
        if (!contactNumber.trim().matches("^[0-9+()\\-\\s]{7,20}$")) {
            return "Please enter a valid contact number.";
        }
        if (isBlank(username)) return "Username is required.";
        if (!username.trim().matches("^[A-Za-z0-9._-]{4,30}$")) {
            return "Username must be 4-30 characters and use letters, numbers, dots, dashes or underscores.";
        }
        if (password == null || password.isEmpty()) return "Password is required.";
        if (password.length() < 8) return "Password must be at least 8 characters.";
        if (!password.equals(confirmPassword)) return "Password and Confirm Password do not match.";
        if (isBlank(province)) return "Province is required.";
        if (isBlank(cityMunicipality)) return "City / Municipality is required.";
        if (isBlank(barangay)) return "Barangay is required.";
        return null;
    }

    private static String firstDuplicate(Connection conn, String employeeNumber,
            String email, String username) throws SQLException {
        String personnel = "SELECT "
                + "(SELECT COUNT(*) FROM employees WHERE employee_number = ?) "
                + "+ (SELECT COUNT(*) FROM personnel WHERE employee_id = ?)";
        try (PreparedStatement ps = conn.prepareStatement(personnel)) {
            ps.setString(1, employeeNumber.trim());
            ps.setString(2, employeeNumber.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return "Employee ID Number is already registered.";
                }
            }
        }

        String mail = "SELECT "
                + "(SELECT COUNT(*) FROM employees WHERE email = ?) "
                + "+ (SELECT COUNT(*) FROM personnel WHERE email = ?)";
        try (PreparedStatement ps = conn.prepareStatement(mail)) {
            ps.setString(1, email.trim());
            ps.setString(2, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return "Email Address is already registered.";
                }
            }
        }

        String account = "SELECT "
                + "(SELECT COUNT(*) FROM user_accounts WHERE username = ?) "
                + "+ (SELECT COUNT(*) FROM users WHERE username = ?)";
        try (PreparedStatement ps = conn.prepareStatement(account)) {
            ps.setString(1, username.trim());
            ps.setString(2, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return "Username is already taken. Please choose another.";
                }
            }
        }
        return null;
    }

    private static int defaultRoleId(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT role_id FROM roles WHERE role_name = ?")) {
            ps.setString(1, DEFAULT_ROLE);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT role_id FROM roles WHERE role_name <> 'Administrator' "
                + "ORDER BY role_id LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 2;
    }

    private static int insertPersonnel(Connection conn, String fullName, String employeeNumber,
            String email, String contactNumber, LtoOffice office, String address,
            String position, String province, String cityMunicipality, String barangay,
            String zipCode) throws SQLException {
        String sql = "INSERT INTO personnel "
                + "(full_name, employee_id, email, contact_number, office_branch, address, position, "
                + "province, city_municipality, barangay, zip_code) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName.trim());
            ps.setString(2, employeeNumber.trim());
            ps.setString(3, email.trim());
            ps.setString(4, contactNumber.trim());
            ps.setString(5, office.getOfficeName());
            ps.setString(6, address);
            ps.setString(7, position.trim());
            ps.setString(8, province.trim());
            ps.setString(9, cityMunicipality.trim());
            ps.setString(10, barangay.trim());
            ps.setString(11, zipCode != null ? zipCode.trim() : "");
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    private static int insertLegacyUser(Connection conn, int personnelId, String username,
            String passwordHash, int roleId) throws SQLException {
        String sql = "INSERT INTO users "
                + "(personnel_id, username, password_hash, role_id, is_active) "
                + "VALUES (?, ?, ?, ?, 0)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, personnelId);
            ps.setString(2, username.trim());
            ps.setString(3, passwordHash);
            ps.setInt(4, roleId);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    private static int insertEmployee(Connection conn, int personnelId, String employeeNumber,
            String fullName, String position, LtoOffice office, String email,
            String contactNumber) throws SQLException {
        String sql = "INSERT INTO employees "
                + "(personnel_id, employee_number, full_name, position, office_id, email, "
                + "contact_number, approval_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, personnelId);
            ps.setString(2, employeeNumber.trim());
            ps.setString(3, fullName.trim());
            ps.setString(4, position.trim());
            ps.setInt(5, office.getOfficeId());
            ps.setString(6, email.trim());
            ps.setString(7, contactNumber.trim());
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    private static void insertUserAccount(Connection conn, int employeeId, int userId,
            String username, String passwordHash, int roleId) throws SQLException {
        String sql = "INSERT INTO user_accounts "
                + "(employee_id, user_id, username, password_hash, role_id, account_status) "
                + "VALUES (?, ?, ?, ?, ?, 'PENDING')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            ps.setInt(2, userId);
            ps.setString(3, username.trim());
            ps.setString(4, passwordHash);
            ps.setInt(5, roleId);
            ps.executeUpdate();
        }
    }

    private static int generatedId(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
        }
        throw new SQLException("The database did not return a generated id.");
    }

    // ================= ADMINISTRATOR APPROVAL =================

    /** Registrations waiting for administrator approval. */
    public static List<PendingAccount> listPendingAccounts() throws SQLException {
        ensureSchema();
        List<PendingAccount> list = new ArrayList<>();
        String sql = "SELECT ua.account_id, ua.employee_id, e.employee_number, e.full_name, "
                + "e.position, o.office_name, o.province, o.city_municipality, e.email, "
                + "e.contact_number, ua.username, ua.account_status, ua.created_at "
                + "FROM user_accounts ua "
                + "JOIN employees e ON e.employee_id = ua.employee_id "
                + "JOIN lto_offices o ON o.office_id = e.office_id "
                + "JOIN regions r ON r.region_id = o.region_id "
                + "WHERE ua.account_status = 'PENDING' AND e.approval_status = 'PENDING' "
                + "AND r.region_code = ? ORDER BY ua.created_at DESC";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, REGION_CODE);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PendingAccount account = new PendingAccount();
                    account.setAccountId(rs.getInt("account_id"));
                    account.setEmployeeId(rs.getInt("employee_id"));
                    account.setEmployeeNumber(rs.getString("employee_number"));
                    account.setFullName(rs.getString("full_name"));
                    account.setPosition(rs.getString("position"));
                    account.setOfficeName(rs.getString("office_name"));
                    account.setProvince(rs.getString("province"));
                    account.setCityMunicipality(rs.getString("city_municipality"));
                    account.setEmail(rs.getString("email"));
                    account.setContactNumber(rs.getString("contact_number"));
                    account.setUsername(rs.getString("username"));
                    account.setStatus(rs.getString("account_status"));
                    account.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(account);
                }
            }
        }
        return list;
    }

    /** Approves a pending registration, enabling sign-in for that account. */
    public static synchronized RegistrationResult approve(int accountId, int administratorPersonnelId) {
        return decide(accountId, administratorPersonnelId, true);
    }

    /** Rejects a pending registration without deleting the audit trail. */
    public static synchronized RegistrationResult reject(int accountId,
            int administratorPersonnelId, String rejectionReason) {
        return decide(accountId, administratorPersonnelId, false, rejectionReason);
    }

    /** Suspends an active personnel account (blocks sign-in, preserves record). */
    public static synchronized RegistrationResult suspend(int accountId,
            int administratorPersonnelId) {
        return setAccountStatus(accountId, administratorPersonnelId, "SUSPENDED");
    }

    /** Reactivates a suspended account (restores sign-in). */
    public static synchronized RegistrationResult reactivate(int accountId,
            int administratorPersonnelId) {
        return setAccountStatus(accountId, administratorPersonnelId, "ACTIVE");
    }

    /** Permanently deletes a rejected registration request (audit trail preserved via activity log). */
    public static synchronized RegistrationResult deleteRejected(int accountId,
            int administratorPersonnelId) {
        Connection conn = null;
        boolean autoCommit = true;
        try {
            ensureSchema();
            conn = DatabaseConnection.getConnection();
            autoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            int employeeId;
            String username;
            String sql = "SELECT employee_id, username, account_status FROM user_accounts "
                    + "WHERE account_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return RegistrationResult.fail(
                            "This account no longer exists. Refresh the list.");
                    }
                    employeeId = rs.getInt(1);
                    username = rs.getString(2);
                    if (!"REJECTED".equalsIgnoreCase(rs.getString(3))) {
                        conn.rollback();
                        return RegistrationResult.fail(
                            "Only rejected requests can be deleted.");
                    }
                }
            }

            if (!employeeIsRegionXi(conn, employeeId)) {
                conn.rollback();
                return RegistrationResult.fail(
                    "This account is outside LTO Region XI and cannot be deleted.");
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM user_accounts WHERE account_id = ?")) {
                ps.setInt(1, accountId);
                ps.executeUpdate();
            }

            conn.commit();

            // Audit log
            try {
                tvmis_villegas.service.ServiceFactory.getActivityLogService().log(
                    administratorPersonnelId,
                    "DELETE_REGISTRATION",
                    "user_accounts", accountId, null,
                    "Deleted REJECTED registration for personnel " + username);
            } catch (Exception ignored) {
            }

            return RegistrationResult.ok(
                "Rejected registration request deleted.");
        } catch (SQLException e) {
            rollbackQuietly(conn);
            return RegistrationResult.fail(friendly(e));
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(autoCommit);
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private static RegistrationResult setAccountStatus(int accountId,
            int administratorPersonnelId, String newStatus) {
        Connection conn = null;
        boolean autoCommit = true;
        try {
            ensureSchema();
            conn = DatabaseConnection.getConnection();
            autoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            int employeeId;
            String username;
            String currentStatus;
            String sql = "SELECT employee_id, username, account_status FROM user_accounts "
                    + "WHERE account_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return RegistrationResult.fail(
                            "This account no longer exists. Refresh the list.");
                    }
                    employeeId = rs.getInt(1);
                    username = rs.getString(2);
                    currentStatus = rs.getString(3);
                }
            }

            if (!employeeIsRegionXi(conn, employeeId)) {
                conn.rollback();
                return RegistrationResult.fail(
                    "This account is outside LTO Region XI and cannot be modified.");
            }

            if ("SUSPENDED".equalsIgnoreCase(newStatus)
                && "SUSPENDED".equalsIgnoreCase(currentStatus)) {
                conn.rollback();
                return RegistrationResult.fail(
                    "This account is already suspended.");
            }
            if ("ACTIVE".equalsIgnoreCase(newStatus)
                && !"SUSPENDED".equalsIgnoreCase(currentStatus)) {
                conn.rollback();
                return RegistrationResult.fail(
                    "Only suspended accounts can be reactivated.");
            }

            // Reactivate: employees must be APPROVED before user_accounts becomes ACTIVE,
            // otherwise the DB trigger trg_user_accounts_region_xi_bu rejects the change
            // ("Account cannot be activated before administrator approval.").
            if ("ACTIVE".equalsIgnoreCase(newStatus)
                    && "SUSPENDED".equalsIgnoreCase(currentStatus)) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE employees SET approval_status = 'APPROVED', "
                        + "suspended_at = NULL, suspended_by = NULL "
                        + "WHERE employee_id = ?")) {
                    ps.setInt(1, employeeId);
                    ps.executeUpdate();
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE user_accounts SET account_status = ? WHERE account_id = ?")) {
                ps.setString(1, newStatus);
                ps.setInt(2, accountId);
                ps.executeUpdate();
            }

            int isActive = "ACTIVE".equalsIgnoreCase(newStatus) ? 1 : 0;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE users SET is_active = ? WHERE username = ?")) {
                ps.setInt(1, isActive);
                ps.setString(2, username);
                ps.executeUpdate();
            }

            if ("SUSPENDED".equalsIgnoreCase(newStatus)) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE employees SET approval_status = 'SUSPENDED', "
                        + "suspended_at = NOW(), suspended_by = ? "
                        + "WHERE employee_id = ?")) {
                    ps.setInt(1, administratorPersonnelId);
                    ps.setInt(2, employeeId);
                    ps.executeUpdate();
                }
            }

            conn.commit();

            try {
                tvmis_villegas.service.ServiceFactory.getActivityLogService().log(
                    administratorPersonnelId,
                    "SUSPENDED".equalsIgnoreCase(newStatus) ? "SUSPEND_ACCOUNT" : "REACTIVATE_ACCOUNT",
                    "user_accounts", accountId, null,
                    currentStatus + " → " + newStatus + " for personnel " + username);
            } catch (Exception ignored) {
            }

            return RegistrationResult.ok(
                "SUSPENDED".equalsIgnoreCase(newStatus)
                    ? "Account suspended. The personnel can no longer sign in."
                    : "Account reactivated. The personnel can now sign in.");
        } catch (SQLException e) {
            rollbackQuietly(conn);
            return RegistrationResult.fail(friendly(e));
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(autoCommit);
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private static RegistrationResult decide(int accountId, int administratorPersonnelId,
            boolean approve) {
        return decide(accountId, administratorPersonnelId, approve, null);
    }

    private static RegistrationResult decide(int accountId, int administratorPersonnelId,
            boolean approve, String rejectionReason) {
        Connection conn = null;
        boolean autoCommit = true;
        try {
            ensureSchema();
            conn = DatabaseConnection.getConnection();
            autoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            int employeeId;
            String username;
            String sql = "SELECT employee_id, username FROM user_accounts "
                    + "WHERE account_id = ? AND account_status = 'PENDING'";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return RegistrationResult.fail(
                            "This registration is no longer pending. Refresh the list.");
                    }
                    employeeId = rs.getInt(1);
                    username = rs.getString(2);
                }
            }

            if (!employeeIsRegionXi(conn, employeeId)) {
                conn.rollback();
                return RegistrationResult.fail(
                    "This registration is outside LTO Region XI and cannot be approved.");
            }

            String employeeStatus = approve ? "APPROVED" : "REJECTED";
            if (approve) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE employees SET approval_status = ?, approved_at = NOW(), "
                        + "approved_by = ? WHERE employee_id = ? AND approval_status = 'PENDING'")) {
                    ps.setString(1, employeeStatus);
                    ps.setInt(2, administratorPersonnelId);
                    ps.setInt(3, employeeId);
                    if (ps.executeUpdate() == 0) {
                        conn.rollback();
                        return RegistrationResult.fail(
                            "This registration is no longer pending. Refresh the list.");
                    }
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE employees SET approval_status = ?, approved_at = NOW(), "
                        + "approved_by = ?, rejection_reason = ? "
                        + "WHERE employee_id = ? AND approval_status = 'PENDING'")) {
                    ps.setString(1, employeeStatus);
                    ps.setInt(2, administratorPersonnelId);
                    ps.setString(3, rejectionReason == null ? "" : rejectionReason);
                    ps.setInt(4, employeeId);
                    if (ps.executeUpdate() == 0) {
                        conn.rollback();
                        return RegistrationResult.fail(
                            "This registration is no longer pending. Refresh the list.");
                    }
                }
            }

            String accountStatus = approve ? "ACTIVE" : "REJECTED";
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE user_accounts SET account_status = ?, approved_at = NOW(), "
                    + "approved_by = ? WHERE account_id = ?")) {
                ps.setString(1, accountStatus);
                ps.setInt(2, administratorPersonnelId);
                ps.setInt(3, accountId);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE users SET is_active = ? WHERE username = ?")) {
                ps.setInt(1, approve ? 1 : 0);
                ps.setString(2, username);
                ps.executeUpdate();
            }

            conn.commit();

            // Audit log
            try {
                tvmis_villegas.service.ServiceFactory.getActivityLogService().log(
                    administratorPersonnelId,
                    approve ? "APPROVE_REGISTRATION" : "REJECT_REGISTRATION",
                    "user_accounts", accountId, null,
                    (approve ? "PENDING → ACTIVE"
                        : "PENDING → REJECTED. Reason: " + (rejectionReason == null ? "" : rejectionReason)));
            } catch (Exception ignored) {
                // Audit log must not block approval/rejection.
            }

            return RegistrationResult.ok(approve
                ? "Registration approved. The employee can now sign in."
                : "Registration rejected. The account remains disabled.");
        } catch (SQLException e) {
            rollbackQuietly(conn);
            return RegistrationResult.fail(friendly(e));
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(autoCommit);
                } catch (SQLException ignored) {
                    // Keep the shared connection usable.
                }
            }
        }
    }

    private static boolean employeeIsRegionXi(Connection conn, int employeeId) throws SQLException {
        String sql = "SELECT 1 FROM employees e "
                + "JOIN lto_offices o ON o.office_id = e.office_id "
                + "JOIN regions r ON r.region_id = o.region_id "
                + "WHERE e.employee_id = ? AND r.region_code = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            ps.setString(2, REGION_CODE);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ================= HELPERS =================

    private static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // Nothing else can be done here.
            }
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String friendly(SQLException e) {
        String message = e.getMessage() == null ? "" : e.getMessage();
        if (e.getErrorCode() == 1062) {
            String lower = message.toLowerCase();
            if (lower.contains("employee_number") || lower.contains("employee_id")) {
                return "Employee ID Number is already registered.";
            }
            if (lower.contains("email")) {
                return "Email Address is already registered.";
            }
            if (lower.contains("username")) {
                return "Username is already taken. Please choose another.";
            }
            return "A record with these details already exists.";
        }
        if (e.getErrorCode() == 1644) {
            return message;
        }
        return "Registration failed: " + message;
    }
}

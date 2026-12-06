package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.util.ErrorReporter;

/**
 * Data access for {@link Personnel} records.
 *
 * <p><b>Single-query design:</b> {@link #findAll(int, int, String, String)} and
 * {@link #count(String, String)} use one JOINed SQL statement that loads every
 * column needed by the grid in a single round trip — personnel, employee,
 * office, region, user, role, and user_accounts data together. This replaces
 * the previous N+1 pattern where the UI issued one query per row to enrich
 * office, username, status, registration date, and last login.</p>
 *
 * <p>Account status source of truth is {@code user_accounts.account_status}.
 * For legacy accounts that have no {@code user_accounts} row, the status falls
 * back to {@code users.is_active} (1 → ACTIVE, 0 → INACTIVE).</p>
 */
public class PersonnelDaoImpl extends GenericDao<Personnel, Integer> implements PersonnelDao {

    /**
     * Base SELECT joining all tables needed for the personnel grid. Every
     * column used by {@link tvmis_villegas.ui.PersonnelManagementPanel} is
     * projected here so the UI never issues per-row enrichment queries.
     */
    private static final String BASE_SELECT =
        "SELECT p.personnel_id, p.full_name, p.contact_number, p.address, p.position, " +
        "       p.employee_id, p.email, p.office_branch, p.last_login, " +
        "       p.province_id, p.municipality_id, p.barangay_id, p.zip_code, " +
        "       pv.province_name, muni.municipality_name, brgy.barangay_name, " +
        "       e.employee_number, e.office_id, e.approval_status AS emp_status, " +
        "       o.office_name, o.district, " +
        "       r.region_name, " +
        "       u.username, u.is_active AS legacy_active, u.created_at AS legacy_created, " +
        "       ua.account_status, ua.created_at AS reg_date, " +
        "       rl.role_name " +
        "FROM personnel p " +
        "LEFT JOIN provinces pv ON pv.province_id = p.province_id " +
        "LEFT JOIN municipalities muni ON muni.municipality_id = p.municipality_id " +
        "LEFT JOIN barangays brgy ON brgy.barangay_id = p.barangay_id " +
        "LEFT JOIN employees e ON e.personnel_id = p.personnel_id " +
        "LEFT JOIN lto_offices o ON o.office_id = e.office_id " +
        "LEFT JOIN regions r ON r.region_id = o.region_id " +
        "LEFT JOIN users u ON u.personnel_id = p.personnel_id " +
        "LEFT JOIN roles rl ON rl.role_id = u.role_id " +
        "LEFT JOIN user_accounts ua ON ua.user_id = u.user_id ";

    /**
     * WHERE clause fragment applied to both the data and count queries.
     * Supports optional keyword search across full_name, employee_number,
     * username, and position; and optional account-status filter derived from
     * user_accounts.account_status with legacy users.is_active fallback.
     */
    private static final String WHERE_FRAGMENT = "WHERE 1=1 ";

    @Override
    public List<Personnel> findAll() {
        return findAll(0, Integer.MAX_VALUE, null, null, null, null);
    }

    /**
     * Loads a page of personnel from a single JOINed query.
     *
     * @param offset   zero-based row offset for pagination
     * @param pageSize maximum number of rows to return
     * @param keyword  optional search term (matched against full_name,
     *                 employee_number, username, position); null or empty = no filter
     * @param status   optional account status filter
     *                 (PENDING, ACTIVE, INACTIVE, REJECTED, SUSPENDED);
     *                 null or "All" = no filter
     */
    public List<Personnel> findAll(int offset, int pageSize,
                                   String keyword, String status) {
        return findAll(offset, pageSize, keyword, status, null, null);
    }

    /**
     * Loads a page of personnel with optional region and district filters.
     */
    @Override
    public List<Personnel> findAll(int offset, int pageSize,
                                   String keyword, String status,
                                   String region, String district) {
        List<Personnel> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<Object> params = new ArrayList<>();

        sql.append(WHERE_FRAGMENT);

        // Keyword search
        if (keyword != null && !keyword.isEmpty()) {
            sql.append("AND (p.full_name LIKE ? OR e.employee_number LIKE ? ")
               .append("OR u.username LIKE ? OR p.position LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like); params.add(like); params.add(like); params.add(like);
        }

        // Status filter
        if (status != null && !"All".equalsIgnoreCase(status)) {
            if ("PENDING".equalsIgnoreCase(status)
                || "REJECTED".equalsIgnoreCase(status)
                || "SUSPENDED".equalsIgnoreCase(status)) {
                sql.append("AND ua.account_status = ? ");
                params.add(status.toUpperCase());
            } else if ("ACTIVE".equalsIgnoreCase(status)) {
                sql.append("AND (ua.account_status = 'ACTIVE' ")
                   .append("OR (ua.account_id IS NULL AND u.is_active = 1)) ");
            } else if ("INACTIVE".equalsIgnoreCase(status)) {
                sql.append("AND (ua.account_status = 'INACTIVE' ")
                   .append("OR (ua.account_id IS NULL AND u.is_active = 0)) ");
            }
        }

        // Region filter
        if (region != null && !"All".equalsIgnoreCase(region)) {
            sql.append("AND r.region_name = ? ");
            params.add(region);
        }

        // District filter
        if (district != null && !"All".equalsIgnoreCase(district)) {
            sql.append("AND o.district = ? ");
            params.add(district);
        }

        sql.append("ORDER BY p.personnel_id DESC ");
        sql.append("LIMIT ?, ?");
        params.add(offset);
        params.add(pageSize);

        try (Connection conn = conn();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int i = 1;
            for (Object p : params) {
                ps.setObject(i++, p);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            ErrorReporter.sql("DAO", e);
        }
        return list;
    }

    /**
     * Returns the total number of personnel matching the same search/filter
     * criteria as {@link #findAll(int, int, String, String)}. Used for
     * pagination page-count calculation.
     */
    public int count(String keyword, String status) {
        return count(keyword, status, null, null);
    }

    /**
     * Returns the total count including region and district filters.
     */
    @Override
    public int count(String keyword, String status, String region, String district) {
        StringBuilder sql = new StringBuilder(
            "SELECT COUNT(*) FROM personnel p " +
            "LEFT JOIN employees e ON e.personnel_id = p.personnel_id " +
            "LEFT JOIN lto_offices o ON o.office_id = e.office_id " +
            "LEFT JOIN regions r ON r.region_id = o.region_id " +
            "LEFT JOIN users u ON u.personnel_id = p.personnel_id " +
            "LEFT JOIN roles rl ON rl.role_id = u.role_id " +
            "LEFT JOIN user_accounts ua ON ua.user_id = u.user_id ");
        List<Object> params = new ArrayList<>();

        sql.append(WHERE_FRAGMENT);

        if (keyword != null && !keyword.isEmpty()) {
            sql.append("AND (p.full_name LIKE ? OR e.employee_number LIKE ? ")
               .append("OR u.username LIKE ? OR p.position LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like); params.add(like); params.add(like); params.add(like);
        }

        if (status != null && !"All".equalsIgnoreCase(status)) {
            if ("PENDING".equalsIgnoreCase(status)
                || "REJECTED".equalsIgnoreCase(status)
                || "SUSPENDED".equalsIgnoreCase(status)) {
                sql.append("AND ua.account_status = ? ");
                params.add(status.toUpperCase());
            } else if ("ACTIVE".equalsIgnoreCase(status)) {
                sql.append("AND (ua.account_status = 'ACTIVE' ")
                   .append("OR (ua.account_id IS NULL AND u.is_active = 1)) ");
            } else if ("INACTIVE".equalsIgnoreCase(status)) {
                sql.append("AND (ua.account_status = 'INACTIVE' ")
                   .append("OR (ua.account_id IS NULL AND u.is_active = 0)) ");
            }
        }

        if (region != null && !"All".equalsIgnoreCase(region)) {
            sql.append("AND r.region_name = ? ");
            params.add(region);
        }

        if (district != null && !"All".equalsIgnoreCase(district)) {
            sql.append("AND o.district = ? ");
            params.add(district);
        }

        try (Connection conn = conn();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int i = 1;
            for (Object p : params) {
                ps.setObject(i++, p);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            ErrorReporter.sql("DAO", e);
        }
        return 0;
    }

    @Override
    public Personnel findById(Integer id) {
        List<Personnel> list = findAll(0, 1, null, null, null, null);
        for (Personnel p : list) {
            if (p.getPersonnelId() == id) return p;
        }
        return null;
    }

    @Override
    public List<Personnel> search(String keyword) {
        return findAll(0, Integer.MAX_VALUE, keyword, null, null, null);
    }

    @Override
    public boolean save(Personnel personnel) {
        String sql = "INSERT INTO personnel (full_name, contact_number, address, position, " +
                     "office_branch, employee_id, email, last_login) VALUES (?,?,?,?,?,?,?,?)";
        try (Connection conn = conn();
             PreparedStatement ps = conn.prepareStatement(sql,
                     PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, personnel.getFullName());
            ps.setString(2, personnel.getContactNumber());
            ps.setString(3, personnel.getAddress());
            ps.setString(4, personnel.getPosition());
            ps.setString(5, personnel.getOfficeName());
            String empNo = personnel.getEmployeeNumber();
            if (empNo == null || empNo.isEmpty()) ps.setNull(6, java.sql.Types.VARCHAR);
            else ps.setString(6, empNo);
            String email = personnel.getEmail();
            if (email == null || email.isEmpty()) ps.setNull(7, java.sql.Types.VARCHAR);
            else ps.setString(7, email);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) personnel.setPersonnelId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) {
            ErrorReporter.sql("DAO", e);
            return false;
        }
    }

    @Override
    public boolean update(Personnel personnel) {
        String sql = "UPDATE personnel SET full_name=?, contact_number=?, address=?, " +
                     "position=?, office_branch=?, employee_id=?, email=? WHERE personnel_id=?";
        try (Connection conn = conn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, personnel.getFullName());
            ps.setString(2, personnel.getContactNumber());
            ps.setString(3, personnel.getAddress());
            ps.setString(4, personnel.getPosition());
            ps.setString(5, personnel.getOfficeName());
            String empNo = personnel.getEmployeeNumber();
            if (empNo == null || empNo.isEmpty()) ps.setNull(6, java.sql.Types.VARCHAR);
            else ps.setString(6, empNo);
            String email = personnel.getEmail();
            if (email == null || email.isEmpty()) ps.setNull(7, java.sql.Types.VARCHAR);
            else ps.setString(7, email);
            ps.setInt(8, personnel.getPersonnelId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            ErrorReporter.sql("DAO", e);
            return false;
        }
    }

    /**
     * Deactivates a personnel account by setting
     * {@code user_accounts.account_status = 'INACTIVE'} (preferred over the
     * legacy {@code users.is_active = 0} flip). Falls back to the legacy flag
     * when no {@code user_accounts} row exists for the personnel.
     */
    @Override
    public boolean delete(Integer id) {
        // First try the modern path: deactivate via user_accounts
        String sql = "UPDATE user_accounts ua " +
                     "JOIN employees e ON e.employee_id = ua.employee_id " +
                     "SET ua.account_status = 'INACTIVE' " +
                     "WHERE e.personnel_id = ?";
        try (Connection conn = conn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            if (rows > 0) return true;
        } catch (SQLException e) {
            ErrorReporter.sql("DAO", e);
            return false;
        }

        // Fallback: legacy users table (accounts without user_accounts row)
        try (Connection conn = conn();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE users SET is_active = 0 WHERE personnel_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            ErrorReporter.sql("DAO", e);
            return false;
        }
    }

    /**
     * Permanently deletes a personnel record and all related rows in a single
     * transaction. Order of deletion respects foreign key constraints:
     * user_accounts → users → employees → personnel.
     *
     * <p>Refuses to delete if the personnel has violation/apprehension records.</p>
     */
    @Override
    public boolean hardDelete(Integer id) {
        Connection conn = null;
        boolean autoCommit = true;
        try {
            conn = conn();
            autoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            // Guard: refuse if this personnel has violation records
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM violations WHERE personnel_id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        conn.rollback();
                        return false;
                    }
                }
            }

            // Get linked user_id and employee_id before cascading deletes
            Integer userId = null;
            Integer employeeId = null;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT u.user_id, e.employee_id FROM personnel p " +
                    "LEFT JOIN users u ON u.personnel_id = p.personnel_id " +
                    "LEFT JOIN employees e ON e.personnel_id = p.personnel_id " +
                    "WHERE p.personnel_id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        if (!rs.wasNull()) userId = rs.getInt(1);
                        if (!rs.wasNull()) employeeId = rs.getInt(2);
                    }
                }
            }

            // Delete user_accounts (references employee and user)
            if (employeeId != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM user_accounts WHERE employee_id = ?")) {
                    ps.setInt(1, employeeId);
                    ps.executeUpdate();
                }
            }

            // Delete users row
            if (userId != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM users WHERE user_id = ?")) {
                    ps.setInt(1, userId);
                    ps.executeUpdate();
                }
            } else {
                // Users without user_accounts but linked to personnel
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM users WHERE personnel_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
            }

            // Delete employees row (personnel_id → SET NULL on activity_logs, but
            // we delete the row directly here)
            if (employeeId != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM employees WHERE employee_id = ?")) {
                    ps.setInt(1, employeeId);
                    ps.executeUpdate();
                }
            }

            // Finally delete the personnel row
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM personnel WHERE personnel_id = ?")) {
                ps.setInt(1, id);
                int rows = ps.executeUpdate();
                conn.commit();
                return rows > 0;
            }
        } catch (SQLException e) {
            rollbackQuietly(conn);
            ErrorReporter.sql("DAO", e);
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(autoCommit); } catch (SQLException ignored) {}
            }
        }
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ignored) {}
        }
    }

    private Personnel map(ResultSet rs) throws SQLException {
        Personnel p = new Personnel();
        p.setPersonnelId(rs.getInt("personnel_id"));
        p.setFullName(rs.getString("full_name"));
        p.setContactNumber(rs.getString("contact_number"));
        p.setAddress(rs.getString("address"));
        p.setPosition(rs.getString("position"));
        String empNum = rs.getString("employee_number");
        if (empNum == null) empNum = rs.getString("employee_id");
        p.setEmployeeNumber(empNum);
        p.setEmail(rs.getString("email"));
        int officeId = rs.getInt("office_id");
        if (!rs.wasNull()) p.setOfficeId(officeId);
        String officeName = rs.getString("office_name");
        if (officeName == null || officeName.isBlank()) {
            officeName = rs.getString("office_branch");
        }
        p.setOfficeName(officeName);
        p.setDistrict(rs.getString("district"));
        p.setRegion(rs.getString("region_name"));
        p.setRoleName(rs.getString("role_name"));

        // Address fields
        Integer provId = rs.getInt("province_id");
        if (!rs.wasNull()) p.setProvinceId(provId);
        Integer munId = rs.getInt("municipality_id");
        if (!rs.wasNull()) p.setMunicipalityId(munId);
        Integer brgyId = rs.getInt("barangay_id");
        if (!rs.wasNull()) p.setBarangayId(brgyId);
        p.setZipCode(rs.getString("zip_code"));
        p.setProvinceName(rs.getString("province_name"));
        p.setMunicipalityName(rs.getString("municipality_name"));
        p.setBarangayName(rs.getString("barangay_name"));

        // Account status: source of truth is user_accounts.account_status,
        // with legacy users.is_active fallback.
        String uaStatus = rs.getString("account_status");
        if (uaStatus != null && !uaStatus.isBlank()) {
            p.setAccountStatus(uaStatus);
        } else {
            Boolean legacyActive = rs.getBoolean("legacy_active");
            if (rs.wasNull()) {
                p.setAccountStatus("—");
            } else {
                p.setAccountStatus(legacyActive ? "ACTIVE" : "INACTIVE");
            }
        }

        java.sql.Timestamp regDate = rs.getTimestamp("reg_date");
        if (regDate == null) {
            regDate = rs.getTimestamp("legacy_created");
        }
        p.setRegistrationDate(regDate == null ? null : regDate.toLocalDateTime());

        java.sql.Timestamp lastLogin = rs.getTimestamp("last_login");
        p.setLastLogin(lastLogin == null ? null : lastLogin.toLocalDateTime());

        return p;
    }
}

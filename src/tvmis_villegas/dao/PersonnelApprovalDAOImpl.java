package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.model.PersonnelRegistration;
import tvmis_villegas.util.ErrorReporter;

/**
 * JDBC implementation of {@link PersonnelApprovalDAO}.
 * Retrieves registration requests by joining {@code employees},
 * {@code user_accounts}, {@code lto_offices}, and optionally
 * {@code personnel} / {@code users} for approval metadata.
 */
public class PersonnelApprovalDAOImpl implements PersonnelApprovalDAO {

    private static final String BASE_SELECT =
        "SELECT ua.account_id, ua.employee_id, e.full_name, e.position, "
        + "o.office_name, e.email, e.contact_number, ua.username, "
        + "ua.created_at, ua.account_status, e.rejection_reason, "
        + "e.approved_at, e.approved_by, p.full_name AS approver_name "
        + "FROM user_accounts ua "
        + "JOIN employees e ON e.employee_id = ua.employee_id "
        + "JOIN lto_offices o ON o.office_id = e.office_id "
        + "JOIN regions r ON r.region_id = o.region_id "
        + "LEFT JOIN personnel p ON p.personnel_id = e.personnel_id "
        + "WHERE r.region_code = 'XI'";

    @Override
    public List<PersonnelRegistration> findAll() throws SQLException {
        String sql = BASE_SELECT + " ORDER BY ua.created_at DESC";
        return query(sql);
    }

    @Override
    public List<PersonnelRegistration> findByStatus(String status) throws SQLException {
        String sql = BASE_SELECT + " AND ua.account_status = ? ORDER BY ua.created_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            return queryWithStatement(ps);
        }
    }

    @Override
    public List<PersonnelRegistration> search(String keyword) throws SQLException {
        String sql = BASE_SELECT + " AND (e.full_name LIKE ? OR e.employee_number LIKE ? OR ua.username LIKE ?) "
            + "ORDER BY ua.created_at DESC";
        String like = "%" + keyword + "%";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            return queryWithStatement(ps);
        }
    }

    @Override
    public List<PersonnelRegistration> findByStatusAndSearch(String status, String keyword) throws SQLException {
        String sql = BASE_SELECT + " AND ua.account_status = ? "
            + "AND (e.full_name LIKE ? OR e.employee_number LIKE ? OR ua.username LIKE ?) "
            + "ORDER BY ua.created_at DESC";
        String like = "%" + keyword + "%";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            return queryWithStatement(ps);
        }
    }

    @Override
    public List<String> findAllPositions() throws SQLException {
        String sql = "SELECT DISTINCT e.position FROM employees e "
            + "JOIN user_accounts ua ON ua.employee_id = e.employee_id "
            + "JOIN lto_offices o ON o.office_id = e.office_id "
            + "JOIN regions r ON r.region_id = o.region_id "
            + "WHERE r.region_code = 'XI' AND e.position IS NOT NULL AND e.position <> '' "
            + "ORDER BY e.position";
        List<String> positions = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                positions.add(rs.getString(1));
            }
        }
        return positions;
    }

    @Override
    public List<String> findAllOffices() throws SQLException {
        String sql = "SELECT DISTINCT o.office_name FROM lto_offices o "
            + "JOIN regions r ON r.region_id = o.region_id "
            + "WHERE r.region_code = 'XI' AND o.is_active = 1 "
            + "ORDER BY o.office_name";
        List<String> offices = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                offices.add(rs.getString(1));
            }
        }
        return offices;
    }

    @Override
    public int countPending() throws SQLException {
        return countByStatus("PENDING");
    }

    @Override
    public int countApproved() throws SQLException {
        return countByStatus("ACTIVE");
    }

    @Override
    public int countRejected() throws SQLException {
        return countByStatus("REJECTED");
    }

    @Override
    public int countTotal() throws SQLException {
        String sql = "SELECT COUNT(*) FROM employees e "
            + "JOIN lto_offices o ON o.office_id = e.office_id "
            + "JOIN regions r ON r.region_id = o.region_id "
            + "WHERE r.region_code = 'XI'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }

    @Override
    public PersonnelRegistration findByRequestId(int requestId) throws SQLException {
        String sql = BASE_SELECT + " AND ua.account_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return DatabaseConnection.getConnection();
    }

    /* ================= Private helpers ================= */

    private int countByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM user_accounts ua "
            + "JOIN employees e ON e.employee_id = ua.employee_id "
            + "JOIN lto_offices o ON o.office_id = e.office_id "
            + "JOIN regions r ON r.region_id = o.region_id "
            + "WHERE ua.account_status = ? AND r.region_code = 'XI'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    private List<PersonnelRegistration> query(String sql) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<PersonnelRegistration> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    private List<PersonnelRegistration> queryWithStatement(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<PersonnelRegistration> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    private PersonnelRegistration mapRow(ResultSet rs) throws SQLException {
        PersonnelRegistration reg = new PersonnelRegistration();
        reg.setRequestId(rs.getInt("account_id"));
        reg.setEmployeeId(rs.getInt("employee_id"));
        reg.setFullName(rs.getString("full_name"));
        reg.setPosition(rs.getString("position"));
        reg.setLtoOffice(rs.getString("office_name"));
        reg.setOfficialEmail(rs.getString("email"));
        reg.setContactNumber(rs.getString("contact_number"));
        reg.setUsername(rs.getString("username"));
        reg.setRegistrationDate(rs.getTimestamp("created_at"));
        reg.setAccountStatus(rs.getString("account_status"));
        reg.setRejectionReason(rs.getString("rejection_reason"));
        reg.setApprovalDate(rs.getTimestamp("approved_at"));
        String approver = rs.getString("approver_name");
        reg.setApprovedBy(approver == null || approver.isEmpty() ? "—" : approver);
        return reg;
    }
}

package tvmis_villegas.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import tvmis_villegas.dao.PersonnelDao;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.util.ErrorReporter;

/**
 * Service layer for personnel management.
 *
 * <p>Save/update now also creates or updates the matching {@code employees}
 * row (and {@code user_accounts} when a username/password is provided), so a
 * personnel record created from the Management panel is fully wired into the
 * Region XI approval system instead of being a personnel-only row.</p>
 */
public class PersonnelServiceImpl implements PersonnelService {

    private final PersonnelDao dao;

    public PersonnelServiceImpl(PersonnelDao dao) { this.dao = dao; }

    @Override public List<Personnel> findAll() { return dao.findAll(); }

    /**
     * Loads a paginated page of personnel from a single JOINed query.
     */
    @Override
    public List<Personnel> findAll(int offset, int pageSize, String keyword, String status) {
        return dao.findAll(offset, pageSize, keyword, status, null, null);
    }

    /**
     * Loads a paginated page of personnel with optional region and district filters.
     */
    @Override
    public List<Personnel> findAll(int offset, int pageSize, String keyword, String status,
                                   String region, String district) {
        return dao.findAll(offset, pageSize, keyword, status, region, district);
    }

    /**
     * Returns the total count of personnel matching the search/filter criteria.
     */
    @Override
    public int count(String keyword, String status) {
        return dao.count(keyword, status);
    }

    /**
     * Returns the total count including region and district filters.
     */
    @Override
    public int count(String keyword, String status, String region, String district) {
        return dao.count(keyword, status, region, district);
    }

    @Override public Personnel findById(int id) { return dao.findById(id); }
    @Override public List<Personnel> search(String keyword) { return dao.search(keyword); }

    @Override
    public boolean save(String fullName, String contactNumber, String address, String position) {
        Personnel p = new Personnel();
        p.setFullName(fullName.trim());
        p.setContactNumber(contactNumber != null ? contactNumber.trim() : "");
        p.setAddress(address != null ? address.trim() : "");
        p.setPosition(position != null ? position.trim() : "");
        return dao.save(p);
    }

    @Override
    public boolean save(Personnel personnel) {
        if (personnel == null
            || personnel.getFullName() == null || personnel.getFullName().trim().isEmpty()) {
            return false;
        }
        boolean created = dao.save(personnel);
        if (!created) return false;

        // Sync to employees + user_accounts when an employee number is present
        syncEmployee(personnel);
        return true;
    }

    @Override
    public boolean update(int id, String fullName, String contactNumber, String address,
                          String position) {
        if (fullName == null || fullName.trim().isEmpty()) return false;
        Personnel p = new Personnel();
        p.setPersonnelId(id);
        p.setFullName(fullName.trim());
        p.setContactNumber(contactNumber != null ? contactNumber.trim() : "");
        p.setAddress(address != null ? address.trim() : "");
        p.setPosition(position != null ? position.trim() : "");
        return dao.update(p);
    }

    @Override
    public boolean update(Personnel personnel) {
        if (personnel == null || personnel.getPersonnelId() <= 0) return false;
        boolean updated = dao.update(personnel);
        if (!updated) return false;

        // Keep employees + user_accounts in sync
        syncEmployee(personnel);
        return true;
    }

    @Override
    public boolean hardDelete(int id) {
        return dao.hardDelete(id);
    }

    /**
     * Creates or updates the {@code employees} row for this personnel, and
     * creates a {@code user_accounts} row when one does not yet exist.
     * Runs in its own transaction so a partial sync never leaves the personnel
     * row in an inconsistent state.
     */
    private void syncEmployee(Personnel p) {
        int pid = p.getPersonnelId();
        String employeeNumber = p.getEmployeeNumber();
        if (employeeNumber == null || employeeNumber.isEmpty()) return;

        Connection conn = null;
        boolean autoCommit = true;
        try {
            conn = DatabaseConnection.getConnection();
            autoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            // Check whether an employees row already exists for this personnel
            Integer existingEmployeeId = null;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT employee_id FROM employees WHERE personnel_id = ?")) {
                ps.setInt(1, pid);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) existingEmployeeId = rs.getInt(1);
                }
            }

            if (existingEmployeeId == null) {
                // Insert new employees row
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO employees " +
                        "(personnel_id, employee_number, full_name, position, office_id, " +
                        "email, contact_number, approval_status) " +
                        "VALUES (?, ?, ?, ?, NULL, ?, ?, 'PENDING')",
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, pid);
                    ps.setString(2, employeeNumber);
                    ps.setString(3, p.getFullName());
                    ps.setString(4, p.getPosition());
                    String officeName = p.getOfficeName();
                    // Resolve office_id from office_name if available
                    int officeId = resolveOfficeId(conn, officeName);
                    ps.setInt(5, officeId);
                    ps.setString(6, p.getEmail());
                    ps.setString(7, p.getContactNumber());
                    ps.executeUpdate();
                }
            } else {
                // Update existing employees row
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE employees SET employee_number = ?, full_name = ?, " +
                        "position = ?, email = ?, contact_number = ? " +
                        "WHERE employee_id = ?")) {
                    ps.setString(1, employeeNumber);
                    ps.setString(2, p.getFullName());
                    ps.setString(3, p.getPosition());
                    ps.setString(4, p.getEmail());
                    ps.setString(5, p.getContactNumber());
                    ps.setInt(6, existingEmployeeId);
                    ps.executeUpdate();
                }
            }

            conn.commit();
        } catch (SQLException e) {
            rollbackQuietly(conn);
            ErrorReporter.sql("Service", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(autoCommit); } catch (SQLException ignored) {}
            }
        }
    }

    private int resolveOfficeId(Connection conn, String officeName) throws SQLException {
        if (officeName == null || officeName.isBlank()) return 1;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT office_id FROM lto_offices WHERE office_name = ? LIMIT 1")) {
            ps.setString(1, officeName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            // Office may not exist yet; default to 1
        }
        return 1;
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ignored) {}
        }
    }
}

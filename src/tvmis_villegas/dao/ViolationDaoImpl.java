package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.Violation;

import tvmis_villegas.util.ErrorReporter;
public class ViolationDaoImpl extends GenericDao<Violation, Integer> implements ViolationDao {

    @Override
    public List<Violation> findAll() {
        List<Violation> list = new ArrayList<>();
        String sql = "SELECT * FROM violations ORDER BY violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public Violation findById(Integer id) {
        String sql = "SELECT * FROM violations WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public List<Violation> findUnpaid() {
        List<Violation> list = new ArrayList<>();
        String sql = "SELECT * FROM violations WHERE payment_status = 'UNPAID' ORDER BY violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public List<Violation> search(String keyword) {
        List<Violation> list = new ArrayList<>();
        String sql = "SELECT v.* FROM violations v JOIN violators vi ON v.violator_id = vi.violator_id "
            + "WHERE v.violation_id = ? OR vi.full_name LIKE ? OR vi.license_number LIKE ? ORDER BY v.violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            try { ps.setInt(1, Integer.parseInt(keyword)); } catch (NumberFormatException e) { ps.setInt(1, -1); }
            ps.setString(2, "%" + keyword + "%");
            ps.setString(3, "%" + keyword + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public int countPriorViolations(int violatorId, int violationTypeId) {
        String sql = "SELECT COUNT(*) FROM violations WHERE violator_id = ? AND violation_type_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violatorId);
            ps.setInt(2, violationTypeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return 0;
    }

    @Override
    public Double getApplicableFine(int violationTypeId, int offenseNumber) {
        String sql = "SELECT COALESCE("
            + "CASE WHEN ? <= 1 THEN first_offense_fine WHEN ? = 2 THEN second_offense_fine "
            + "ELSE third_offense_fine END, fixed_fine) "
            + "FROM violation_fines WHERE violation_type_id = ? AND is_active = 1 "
            + "AND effective_date <= CURDATE() ORDER BY effective_date DESC LIMIT 1";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, offenseNumber);
            ps.setInt(2, offenseNumber);
            ps.setInt(3, violationTypeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    if (rs.wasNull()) return null;
                    return rs.getDouble(1);
                }
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public List<ViolationSummary> findAllWithDetails() {
        List<ViolationSummary> list = new ArrayList<>();
        String sql = "SELECT v.violation_id, vi.violator_id, vi.full_name, vi.license_number, "
            + "ve.vehicle_id, ve.plate_number, ve.vehicle_type, vt.description, "
            + "(SELECT COUNT(*) FROM violations v2 "
            + " WHERE v2.violator_id = v.violator_id "
            + "   AND v2.violation_type_id = v.violation_type_id "
            + "   AND v2.violation_date <= v.violation_date) as offense_number, "
            + "v.fine_amount, v.violation_date, v.violation_location, v.payment_status "
            + "FROM violations v "
            + "JOIN violators vi ON v.violator_id = vi.violator_id "
            + "LEFT JOIN vehicles ve ON v.vehicle_id = ve.vehicle_id "
            + "JOIN violation_types vt ON v.violation_type_id = vt.violation_type_id "
            + "ORDER BY v.violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int vehicleId = rs.getInt("vehicle_id");
                if (rs.wasNull()) vehicleId = -1;
                list.add(new ViolationSummary(
                    rs.getInt("violation_id"),
                    rs.getInt("violator_id"),
                    rs.getString("full_name"),
                    rs.getString("license_number"),
                    vehicleId,
                    rs.getString("plate_number"),
                    rs.getString("vehicle_type"),
                    rs.getString("description"),
                    rs.getInt("offense_number"),
                    rs.getDouble("fine_amount"),
                    rs.getTimestamp("violation_date"),
                    rs.getString("violation_location"),
                    rs.getString("payment_status")
                ));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public List<ViolationSummary> searchWithDetails(String keyword) {
        List<ViolationSummary> list = new ArrayList<>();
        String sql = "SELECT v.violation_id, vi.violator_id, vi.full_name, vi.license_number, "
            + "ve.vehicle_id, ve.plate_number, ve.vehicle_type, vt.description, "
            + "(SELECT COUNT(*) FROM violations v2 "
            + " WHERE v2.violator_id = v.violator_id "
            + "   AND v2.violation_type_id = v.violation_type_id "
            + "   AND v2.violation_date <= v.violation_date) as offense_number, "
            + "v.fine_amount, v.violation_date, v.violation_location, v.payment_status "
            + "FROM violations v "
            + "JOIN violators vi ON v.violator_id = vi.violator_id "
            + "LEFT JOIN vehicles ve ON v.vehicle_id = ve.vehicle_id "
            + "JOIN violation_types vt ON v.violation_type_id = vt.violation_type_id "
            + "WHERE vi.full_name LIKE ? OR vi.license_number LIKE ? OR ve.plate_number LIKE ? "
            + "   OR vt.description LIKE ? OR v.violation_location LIKE ? OR v.violation_id = ? "
            + "ORDER BY v.violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            String like = "%" + keyword + "%";
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            ps.setString(5, like);
            try { ps.setInt(6, Integer.parseInt(keyword)); } catch (NumberFormatException e) { ps.setInt(6, -1); }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int vehicleId = rs.getInt("vehicle_id");
                    if (rs.wasNull()) vehicleId = -1;
                    list.add(new ViolationSummary(
                        rs.getInt("violation_id"),
                        rs.getInt("violator_id"),
                        rs.getString("full_name"),
                        rs.getString("license_number"),
                        vehicleId,
                        rs.getString("plate_number"),
                        rs.getString("vehicle_type"),
                        rs.getString("description"),
                        rs.getInt("offense_number"),
                        rs.getDouble("fine_amount"),
                        rs.getTimestamp("violation_date"),
                        rs.getString("violation_location"),
                        rs.getString("payment_status")
                    ));
                }
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public boolean save(Violation violation) {
        String sql = "INSERT INTO violations (violator_id, vehicle_id, personnel_id, violation_type_id, "
            + "violation_date, violation_location, description, fine_amount, payment_status) "
            + "VALUES (?,?,?,?,?,?,?,?,'UNPAID')";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, violation.getViolatorId());
            if (violation.getVehicleId() != null) ps.setInt(2, violation.getVehicleId());
            else ps.setNull(2, java.sql.Types.INTEGER);
            ps.setInt(3, violation.getPersonnelId());
            ps.setInt(4, violation.getViolationTypeId());
            ps.setTimestamp(5, violation.getViolationDate() != null
                ? violation.getViolationDate() : Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(6, violation.getViolationLocation());
            ps.setString(7, violation.getDescription());
            ps.setDouble(8, violation.getFineAmount());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) violation.setViolationId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean update(Violation violation) {
        String sql = "UPDATE violations SET violator_id=?, vehicle_id=?, personnel_id=?, violation_type_id=?, "
            + "violation_date=?, violation_location=?, description=?, fine_amount=? WHERE violation_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violation.getViolatorId());
            if (violation.getVehicleId() != null) ps.setInt(2, violation.getVehicleId());
            else ps.setNull(2, java.sql.Types.INTEGER);
            ps.setInt(3, violation.getPersonnelId());
            ps.setInt(4, violation.getViolationTypeId());
            ps.setTimestamp(5, violation.getViolationDate());
            ps.setString(6, violation.getViolationLocation());
            ps.setString(7, violation.getDescription());
            ps.setDouble(8, violation.getFineAmount());
            ps.setInt(9, violation.getViolationId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM violations WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean setPaymentStatus(int violationId, String status) {
        String sql = "UPDATE violations SET payment_status = ? WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, violationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean isPaid(int violationId) {
        String sql = "SELECT payment_status FROM violations WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return "PAID".equals(rs.getString("payment_status"));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return false;
    }

    @Override
    public boolean setArchivedStatus(int violationId, String status) {
        String sql = "UPDATE violations SET payment_status = ? WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, violationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public int getArchivedViolationsCount() {
        String sql = "SELECT COUNT(*) FROM violations WHERE payment_status = 'ARCHIVED'";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return 0;
    }

    @Override
    public void logActivity(int personnelId, String action, String tableName, int recordId,
                            String oldValues, String newValues) {
        String sql = "INSERT INTO activity_logs (personnel_id, action, table_name, record_id, old_values, new_values) "
            + "VALUES (?,?,?,?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            ps.setString(2, action);
            ps.setString(3, tableName);
            ps.setInt(4, recordId);
            ps.setString(5, oldValues);
            ps.setString(6, newValues);
            ps.executeUpdate();
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
    }

    private Violation map(ResultSet rs) throws SQLException {
        Violation v = new Violation();
        v.setViolationId(rs.getInt("violation_id"));
        v.setViolatorId(rs.getInt("violator_id"));
        Integer vid = rs.getInt("vehicle_id");
        v.setVehicleId(rs.wasNull() ? null : vid);
        v.setPersonnelId(rs.getInt("personnel_id"));
        v.setViolationTypeId(rs.getInt("violation_type_id"));
        v.setViolationDate(rs.getTimestamp("violation_date"));
        v.setViolationLocation(rs.getString("violation_location"));
        v.setDescription(rs.getString("description"));
        v.setFineAmount(rs.getDouble("fine_amount"));
        v.setPaymentStatus(rs.getString("payment_status"));
        return v;
    }
}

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

public class ViolationDaoImpl extends GenericDao<Violation, Integer> implements ViolationDao {

    @Override
    public List<Violation> findAll() {
        List<Violation> list = new ArrayList<>();
        String sql = "SELECT * FROM violations ORDER BY violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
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
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    @Override
    public List<Violation> findUnpaid() {
        List<Violation> list = new ArrayList<>();
        String sql = "SELECT * FROM violations WHERE payment_status = 'UNPAID' ORDER BY violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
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
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    @Override
    public boolean save(Violation violation) {
        String sql = "INSERT INTO violations (violator_id, vehicle_id, personnel_id, violation_type_id, "
            + "violation_date, violation_location, description, fine_amount, payment_status) "
            + "VALUES (?,?,?,?,?,?,?,'UNPAID')";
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
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) violation.setViolationId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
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
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM violations WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    @Override
    public boolean setPaymentStatus(int violationId, String status) {
        String sql = "UPDATE violations SET payment_status = ? WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, violationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    @Override
    public boolean isPaid(int violationId) {
        String sql = "SELECT payment_status FROM violations WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return "PAID".equals(rs.getString("payment_status"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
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
        } catch (SQLException e) { e.printStackTrace(); }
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

package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.ViolationType;

import tvmis_villegas.util.ErrorReporter;
public class ViolationTypeDaoImpl extends GenericDao<ViolationType, Integer> implements ViolationTypeDao {

    @Override
    public List<ViolationType> findAll() {
        List<ViolationType> list = new ArrayList<>();
        String sql = "SELECT * FROM violation_types ORDER BY violation_code";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public List<ViolationType> findActive() {
        List<ViolationType> list = new ArrayList<>();
        String sql = "SELECT * FROM violation_types WHERE is_active = 1 ORDER BY violation_code";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public ViolationType findById(Integer id) {
        String sql = "SELECT * FROM violation_types WHERE violation_type_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public double getFineAmount(int violationTypeId) {
        String sql = "SELECT fine_amount FROM violation_types WHERE violation_type_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationTypeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("fine_amount");
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return 0.0;
    }

    @Override
    public boolean save(ViolationType vt) {
        String sql = "INSERT INTO violation_types (violation_code, description, fine_amount, is_active) VALUES (?,?,?,1)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, vt.getViolationCode());
            ps.setString(2, vt.getDescription());
            ps.setDouble(3, vt.getFineAmount());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) vt.setViolationTypeId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean update(ViolationType vt) {
        String sql = "UPDATE violation_types SET violation_code=?, description=?, fine_amount=?, is_active=? WHERE violation_type_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vt.getViolationCode());
            ps.setString(2, vt.getDescription());
            ps.setDouble(3, vt.getFineAmount());
            ps.setBoolean(4, vt.isActive());
            ps.setInt(5, vt.getViolationTypeId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM violation_types WHERE violation_type_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    private ViolationType map(ResultSet rs) throws SQLException {
        ViolationType vt = new ViolationType();
        vt.setViolationTypeId(rs.getInt("violation_type_id"));
        vt.setViolationCode(rs.getString("violation_code"));
        vt.setDescription(rs.getString("description"));
        vt.setFineAmount(rs.getDouble("fine_amount"));
        try {
            vt.setLegalReference(rs.getString("legal_reference"));
            vt.setEffectiveDate(rs.getDate("effective_date"));
        } catch (SQLException ignored) {}
        vt.setActive(rs.getInt("is_active") == 1);
        return vt;
    }
}

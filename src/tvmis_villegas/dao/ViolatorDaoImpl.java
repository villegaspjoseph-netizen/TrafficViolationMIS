package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.Violator;
import tvmis_villegas.util.ErrorReporter;

public class ViolatorDaoImpl extends GenericDao<Violator, Integer> implements ViolatorDao {

    @Override
    public List<Violator> findAll() {
        List<Violator> list = new ArrayList<>();
        String sql = "SELECT * FROM violators ORDER BY violator_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public Violator findById(Integer id) {
        String sql = "SELECT * FROM violators WHERE violator_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public Violator findByLicense(String licenseNumber) {
        String sql = "SELECT * FROM violators WHERE license_number = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, licenseNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public List<Violator> search(String keyword) {
        List<Violator> list = new ArrayList<>();
        String sql = "SELECT * FROM violators WHERE full_name LIKE ? OR license_number LIKE ? OR address LIKE ? ORDER BY violator_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            String like = "%" + (keyword == null ? "" : keyword.trim()) + "%";
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public boolean save(Violator violator) {
        String sql = "INSERT INTO violators (full_name, license_number, address, contact_number, is_active) VALUES (?,?,?,?,1)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, violator.getFullName());
            ps.setString(2, violator.getLicenseNumber());
            ps.setString(3, violator.getAddress());
            ps.setString(4, violator.getContactNumber());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) violator.setViolatorId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean update(Violator violator) {
        String sql = "UPDATE violators SET full_name=?, license_number=?, address=?, contact_number=?, is_active=? WHERE violator_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, violator.getFullName());
            ps.setString(2, violator.getLicenseNumber());
            ps.setString(3, violator.getAddress());
            ps.setString(4, violator.getContactNumber());
            ps.setBoolean(5, violator.isActive());
            ps.setInt(6, violator.getViolatorId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        return deleteHardIfEligible(id);
    }

    @Override
    public boolean hasRelatedRecords(int id) {
        String sql = "SELECT " +
            "(SELECT COUNT(*) FROM violations WHERE violator_id = ?) + " +
            "(SELECT COUNT(*) FROM vehicles WHERE violator_id = ?) + " +
            "(SELECT COUNT(*) FROM top_records WHERE violator_id = ?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, id);
            ps.setInt(3, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return true;
    }

    @Override
    public boolean deleteHardIfEligible(int id) {
        if (hasRelatedRecords(id)) {
            return false;
        }
        String sql = "DELETE FROM violators WHERE violator_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean deactivate(int id) {
        String sql = "UPDATE violators SET is_active=0 WHERE violator_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean licenseExists(String licenseNumber, int excludeId) {
        String sql = excludeId > 0
            ? "SELECT COUNT(*) FROM violators WHERE license_number = ? AND violator_id <> ?"
            : "SELECT COUNT(*) FROM violators WHERE license_number = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, licenseNumber);
            if (excludeId > 0) ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return false;
    }

    private Violator map(ResultSet rs) throws SQLException {
        Violator v = new Violator();
        v.setViolatorId(rs.getInt("violator_id"));
        v.setFullName(rs.getString("full_name"));
        v.setLicenseNumber(rs.getString("license_number"));
        v.setAddress(rs.getString("address"));
        v.setContactNumber(rs.getString("contact_number"));
        v.setActive(rs.getInt("is_active") == 1);
        return v;
    }
}

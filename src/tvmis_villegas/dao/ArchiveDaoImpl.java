package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.Archive;

import tvmis_villegas.util.ErrorReporter;
public class ArchiveDaoImpl extends GenericDao<Archive, Integer> implements ArchiveDao {

    @Override
    public boolean archive(int violationId, int archivedBy, String reason) {
        if (isArchived(violationId)) return false;
        String sql = "INSERT INTO archives (violation_id, archived_by, reason) VALUES (?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationId);
            ps.setInt(2, archivedBy);
            ps.setString(3, reason);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean restore(int violationId, int restoredBy) {
        String sql = "UPDATE archives SET restored_at = ?, restored_by = ? WHERE violation_id = ? AND restored_at IS NULL";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(2, restoredBy);
            ps.setInt(3, violationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean isArchived(int violationId) {
        String sql = "SELECT COUNT(*) FROM archives WHERE violation_id = ? AND restored_at IS NULL";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return false;
    }

    @Override
    public List<Archive> findAll() {
        List<Archive> list = new ArrayList<>();
        String sql = "SELECT * FROM archives ORDER BY archive_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM archives WHERE archive_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean save(Archive entity) { throw new UnsupportedOperationException(); }
    @Override
    public Archive findById(Integer id) { throw new UnsupportedOperationException(); }
    @Override
    public boolean update(Archive entity) { throw new UnsupportedOperationException(); }

    private Archive map(ResultSet rs) throws SQLException {
        Archive a = new Archive();
        a.setArchiveId(rs.getInt("archive_id"));
        a.setViolationId(rs.getInt("violation_id"));
        a.setArchivedAt(rs.getTimestamp("archived_at"));
        Integer ab = rs.getInt("archived_by");
        a.setArchivedBy(rs.wasNull() ? null : ab);
        a.setReason(rs.getString("reason"));
        a.setRestoredAt(rs.getTimestamp("restored_at"));
        Integer rb = rs.getInt("restored_by");
        a.setRestoredBy(rs.wasNull() ? null : rb);
        return a;
    }
}

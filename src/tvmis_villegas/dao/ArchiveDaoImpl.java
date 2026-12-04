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
        Connection conn = null;
        try {
            conn = conn();
            conn.setAutoCommit(false);

            String sql = "INSERT INTO archives (violation_id, archived_by, reason, archive_status, archived_at, restored_at, restored_by) "
                + "VALUES (?, ?, ?, 'ARCHIVED', NOW(), NULL, NULL) "
                + "ON DUPLICATE KEY UPDATE archived_by = VALUES(archived_by), reason = VALUES(reason), "
                + "archive_status = 'ARCHIVED', archived_at = NOW(), restored_at = NULL, restored_by = NULL";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, violationId);
                ps.setInt(2, archivedBy);
                ps.setString(3, reason);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE violations SET record_status = 'ARCHIVED' WHERE violation_id = ?")) {
                ps.setInt(1, violationId);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
            ErrorReporter.sql("DAO", e);
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    @Override
    public boolean restore(int violationId, int restoredBy) {
        Connection conn = null;
        try {
            conn = conn();
            conn.setAutoCommit(false);

            String sql = "UPDATE archives SET archive_status = 'RESTORED', restored_at = ?, restored_by = ? "
                + "WHERE violation_id = ? AND (restored_at IS NULL OR archive_status = 'ARCHIVED')";
            int updated;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                ps.setInt(2, restoredBy);
                ps.setInt(3, violationId);
                updated = ps.executeUpdate();
            }
            if (updated == 0) {
                conn.rollback();
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE violations SET record_status = IF(payment_status = 'PAID', 'SETTLED', 'ACTIVE') WHERE violation_id = ?")) {
                ps.setInt(1, violationId);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
            ErrorReporter.sql("DAO", e);
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    @Override
    public boolean isArchived(int violationId) {
        String sql = "SELECT COUNT(*) FROM archives WHERE violation_id = ? AND archive_status = 'ARCHIVED' AND restored_at IS NULL";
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
        String sql = "SELECT a.*, vi.full_name AS violator_name, vi.license_number, ve.plate_number, "
            + "vt.description AS violation_desc, v.fine_amount, "
            + "pa.full_name AS archived_by_name, pr.full_name AS restored_by_name "
            + "FROM archives a "
            + "LEFT JOIN violations v ON v.violation_id = a.violation_id "
            + "LEFT JOIN violators vi ON vi.violator_id = v.violator_id "
            + "LEFT JOIN vehicles ve ON ve.vehicle_id = v.vehicle_id "
            + "LEFT JOIN violation_types vt ON vt.violation_type_id = v.violation_type_id "
            + "LEFT JOIN personnel pa ON pa.personnel_id = a.archived_by "
            + "LEFT JOIN personnel pr ON pr.personnel_id = a.restored_by "
            + "ORDER BY a.archive_id DESC";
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
    public boolean save(Archive entity) {
        return entity != null && archive(entity.getViolationId(),
            entity.getArchivedBy() != null ? entity.getArchivedBy() : 1, entity.getReason());
    }

    @Override
    public Archive findById(Integer id) {
        for (Archive a : findAll()) {
            if (a.getArchiveId() == id) return a;
        }
        return null;
    }

    @Override
    public boolean update(Archive entity) { return false; }

    private Archive map(ResultSet rs) throws SQLException {
        Archive a = new Archive();
        a.setArchiveId(rs.getInt("archive_id"));
        a.setViolationId(rs.getInt("violation_id"));
        a.setArchivedAt(rs.getTimestamp("archived_at"));
        Integer ab = rs.getInt("archived_by");
        a.setArchivedBy(rs.wasNull() ? null : ab);
        a.setReason(rs.getString("reason"));
        a.setArchiveStatus(rs.getString("archive_status"));
        a.setRestoredAt(rs.getTimestamp("restored_at"));
        Integer rb = rs.getInt("restored_by");
        a.setRestoredBy(rs.wasNull() ? null : rb);
        a.setViolatorName(rs.getString("violator_name"));
        a.setLicenseNumber(rs.getString("license_number"));
        a.setPlateNumber(rs.getString("plate_number"));
        a.setViolationDescription(rs.getString("violation_desc"));
        a.setFineAmount(rs.getDouble("fine_amount"));
        a.setArchivedByName(rs.getString("archived_by_name"));
        a.setRestoredByName(rs.getString("restored_by_name"));
        return a;
    }
}

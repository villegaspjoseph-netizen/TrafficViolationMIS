package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.ActivityLog;

public class ActivityLogDAO extends BaseDAO {

    public void log(int personnelId, String action, String tableName, Integer recordId, String oldValues, String newValues) {
        String sql = "INSERT INTO activity_logs (personnel_id, action, table_name, record_id, old_values, new_values) VALUES (?,?,?,?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            if (personnelId <= 0) ps.setNull(1, java.sql.Types.INTEGER); else ps.setInt(1, personnelId);
            ps.setString(2, action);
            ps.setString(3, tableName);
            if (recordId == null) ps.setNull(4, java.sql.Types.INTEGER); else ps.setInt(4, recordId);
            ps.setString(5, oldValues);
            ps.setString(6, newValues);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<ActivityLog> listRecent(int limit) {
        List<ActivityLog> list = new ArrayList<>();
        String sql = "SELECT * FROM activity_logs ORDER BY log_id DESC LIMIT ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    private ActivityLog map(ResultSet rs) throws SQLException {
        ActivityLog a = new ActivityLog();
        a.setLogId(rs.getInt("log_id"));
        Integer pid = rs.getInt("personnel_id");
        a.setPersonnelId(rs.wasNull() ? null : pid);
        a.setAction(rs.getString("action"));
        a.setTableName(rs.getString("table_name"));
        Integer rid = rs.getInt("record_id");
        a.setRecordId(rs.wasNull() ? null : rid);
        a.setOldValues(rs.getString("old_values"));
        a.setNewValues(rs.getString("new_values"));
        a.setCreatedAt(rs.getTimestamp("created_at"));
        return a;
    }
}

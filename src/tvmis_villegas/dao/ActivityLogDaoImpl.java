package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.model.ActivityLog;

import tvmis_villegas.util.ErrorReporter;
public class ActivityLogDaoImpl implements ActivityLogDao {

    @Override
    public void log(int personnelId, String action, String tableName, int recordId, String oldValues, String newValues) {
        String sql = "INSERT INTO activity_logs (personnel_id, action, table_name, record_id, old_values, new_values) "
            + "VALUES (?,?,?,?,?,?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            ps.setString(2, action);
            ps.setString(3, tableName);
            ps.setInt(4, recordId);
            ps.setString(5, oldValues);
            ps.setString(6, newValues);
            ps.executeUpdate();
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
    }

    @Override
    public List<ActivityLog> listRecent(int limit) {
        List<ActivityLog> list = new ArrayList<>();
        String sql = "SELECT al.*, p.full_name AS personnel_name, o.office_name AS office_name " +
            "FROM activity_logs al " +
            "LEFT JOIN personnel p ON al.personnel_id = p.personnel_id " +
            "LEFT JOIN employees e ON e.personnel_id = p.personnel_id " +
            "LEFT JOIN lto_offices o ON e.office_id = o.office_id " +
            "ORDER BY al.log_id DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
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
        a.setPersonnelName(rs.getString("personnel_name"));
        a.setOfficeBranch(rs.getString("office_name"));
        return a;
    }
}

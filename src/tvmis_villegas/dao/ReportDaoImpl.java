package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.util.ErrorReporter;

public class ReportDaoImpl implements ReportDao {

    @Override
    public List<Object[]> getTopViolationTypes(int limit) {
        List<Object[]> rows = new ArrayList<>();
        String sql = "SELECT vt.violation_code, vt.description, COUNT(v.violation_id) AS cnt, "
            + "COALESCE(SUM(v.fine_amount), 0) AS total_fine "
            + "FROM violations v "
            + "JOIN violation_types vt ON v.violation_type_id = vt.violation_type_id "
            + "GROUP BY vt.violation_type_id, vt.violation_code, vt.description "
            + "ORDER BY cnt DESC LIMIT ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{
                        rs.getString("violation_code"),
                        rs.getString("description"),
                        rs.getInt("cnt"),
                        rs.getDouble("total_fine")
                    });
                }
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return rows;
    }

    @Override
    public List<Object[]> getViolationsByOffice() {
        List<Object[]> rows = new ArrayList<>();
        String sql = "SELECT COALESCE(v.office_branch, o.office_name, 'LTO Region XI') AS office, "
            + "COUNT(v.violation_id) AS cnt, COALESCE(SUM(v.fine_amount), 0) AS total_fine "
            + "FROM violations v "
            + "LEFT JOIN lto_offices o ON v.office_id = o.office_id "
            + "GROUP BY office ORDER BY cnt DESC";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new Object[]{rs.getString("office"), rs.getInt("cnt"), rs.getDouble("total_fine")});
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return rows;
    }

    @Override
    public List<Object[]> getViolationsByStatus() {
        List<Object[]> rows = new ArrayList<>();
        String sql = "SELECT COALESCE(record_status, 'ACTIVE') AS st, COUNT(*) AS cnt, COALESCE(SUM(fine_amount),0) AS total "
            + "FROM violations GROUP BY st";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new Object[]{rs.getString("st"), rs.getInt("cnt"), rs.getDouble("total")});
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return rows;
    }

    @Override public int countTotalTops() { return countScalar("SELECT COUNT(*) FROM top_records"); }
    @Override public int countTotalApprehensions() { return countScalar("SELECT COUNT(*) FROM violations"); }
    @Override public int countActiveApprehensions() { return countScalar("SELECT COUNT(*) FROM violations WHERE COALESCE(record_status,'ACTIVE') = 'ACTIVE'"); }
    @Override public int countSettledApprehensions() { return countScalar("SELECT COUNT(*) FROM violations WHERE record_status = 'SETTLED' OR payment_status = 'PAID'"); }
    @Override public int countArchivedApprehensions() { return countScalar("SELECT COUNT(*) FROM violations WHERE record_status = 'ARCHIVED'"); }

    private int countScalar(String sql) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return 0;
    }
}

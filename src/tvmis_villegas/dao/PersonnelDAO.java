package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.Personnel;

public class PersonnelDAO extends BaseDAO {

    public List<Personnel> listAll() {
        List<Personnel> list = new ArrayList<>();
        String sql = "SELECT * FROM personnel ORDER BY personnel_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public Personnel findById(int id) {
        String sql = "SELECT * FROM personnel WHERE personnel_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Personnel> search(String keyword) {
        List<Personnel> list = new ArrayList<>();
        String sql = "SELECT * FROM personnel WHERE full_name LIKE ? OR position LIKE ? ORDER BY personnel_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            ps.setString(2, "%" + keyword + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    /**
     * Returns the next personnel_id, used to suggest a human-readable Employee ID.
     */
    public int nextId() {
        String sql = "SELECT COALESCE(MAX(personnel_id), 0) + 1 FROM personnel";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 1;
    }

    public boolean create(Personnel p) {
        String sql = "INSERT INTO personnel "
                + "(full_name, employee_id, email, contact_number, office_branch, address, position) "
                + "VALUES (?,?,?,?,?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getFullName());
            ps.setString(2, p.getEmployeeId());
            ps.setString(3, p.getEmail());
            ps.setString(4, p.getContactNumber());
            ps.setString(5, p.getOfficeBranch());
            ps.setString(6, p.getAddress());
            ps.setString(7, p.getPosition());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) { if (keys.next()) p.setPersonnelId(keys.getInt(1)); }
            }
            return rows > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean update(Personnel p) {
        // COALESCE keeps the stored employee id / email / office when a caller
        // (for example the Personnel panel) does not supply them.
        String sql = "UPDATE personnel SET full_name=?, contact_number=?, address=?, position=?, "
                + "employee_id=COALESCE(?, employee_id), email=COALESCE(?, email), "
                + "office_branch=COALESCE(?, office_branch) WHERE personnel_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getFullName());
            ps.setString(2, p.getContactNumber());
            ps.setString(3, p.getAddress());
            ps.setString(4, p.getPosition());
            ps.setString(5, p.getEmployeeId());
            ps.setString(6, p.getEmail());
            ps.setString(7, p.getOfficeBranch());
            ps.setInt(8, p.getPersonnelId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    private Personnel map(ResultSet rs) throws SQLException {
        Personnel p = new Personnel();
        p.setPersonnelId(rs.getInt("personnel_id"));
        p.setFullName(rs.getString("full_name"));
        p.setEmployeeId(rs.getString("employee_id"));
        p.setEmail(rs.getString("email"));
        p.setContactNumber(rs.getString("contact_number"));
        p.setOfficeBranch(rs.getString("office_branch"));
        p.setAddress(rs.getString("address"));
        p.setPosition(rs.getString("position"));
        return p;
    }
}

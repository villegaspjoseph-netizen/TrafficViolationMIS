package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.Personnel;

import tvmis_villegas.util.ErrorReporter;
public class PersonnelDaoImpl extends GenericDao<Personnel, Integer> implements PersonnelDao {

    @Override
    public List<Personnel> findAll() {
        List<Personnel> list = new ArrayList<>();
        String sql = "SELECT * FROM personnel ORDER BY personnel_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public Personnel findById(Integer id) {
        String sql = "SELECT * FROM personnel WHERE personnel_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public List<Personnel> search(String keyword) {
        List<Personnel> list = new ArrayList<>();
        String sql = "SELECT * FROM personnel WHERE full_name LIKE ? OR position LIKE ? ORDER BY personnel_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            ps.setString(2, "%" + keyword + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public boolean save(Personnel personnel) {
        String sql = "INSERT INTO personnel (full_name, contact_number, address, position) VALUES (?,?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, personnel.getFullName());
            ps.setString(2, personnel.getContactNumber());
            ps.setString(3, personnel.getAddress());
            ps.setString(4, personnel.getPosition());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) personnel.setPersonnelId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean update(Personnel personnel) {
        String sql = "UPDATE personnel SET full_name=?, contact_number=?, address=?, position=? WHERE personnel_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, personnel.getFullName());
            ps.setString(2, personnel.getContactNumber());
            ps.setString(3, personnel.getAddress());
            ps.setString(4, personnel.getPosition());
            ps.setInt(5, personnel.getPersonnelId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM personnel WHERE personnel_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    private Personnel map(ResultSet rs) throws SQLException {
        Personnel p = new Personnel();
        p.setPersonnelId(rs.getInt("personnel_id"));
        p.setFullName(rs.getString("full_name"));
        p.setContactNumber(rs.getString("contact_number"));
        p.setAddress(rs.getString("address"));
        p.setPosition(rs.getString("position"));
        return p;
    }
}

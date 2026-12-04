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

    private static final String BASE_SELECT =
        "SELECT p.*, e.employee_number, e.office_id, o.office_name, o.district, "
        + "r.region_name, rl.role_name, COALESCE(ua.account_status, IF(u.is_active=1,'ACTIVE','INACTIVE')) AS account_status "
        + "FROM personnel p "
        + "LEFT JOIN employees e ON e.personnel_id = p.personnel_id "
        + "LEFT JOIN lto_offices o ON o.office_id = e.office_id "
        + "LEFT JOIN regions r ON r.region_id = o.region_id "
        + "LEFT JOIN users u ON u.personnel_id = p.personnel_id "
        + "LEFT JOIN roles rl ON rl.role_id = u.role_id "
        + "LEFT JOIN user_accounts ua ON ua.user_id = u.user_id ";

    @Override
    public List<Personnel> findAll() {
        List<Personnel> list = new ArrayList<>();
        String sql = BASE_SELECT + " ORDER BY p.personnel_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public Personnel findById(Integer id) {
        String sql = BASE_SELECT + " WHERE p.personnel_id = ?";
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
        String sql = BASE_SELECT
            + " WHERE p.full_name LIKE ? OR p.position LIKE ? OR p.office_branch LIKE ? OR e.employee_number LIKE ? "
            + " ORDER BY p.personnel_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            String like = "%" + (keyword == null ? "" : keyword.trim()) + "%";
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public boolean save(Personnel personnel) {
        String sql = "INSERT INTO personnel (full_name, contact_number, address, position, office_branch, employee_id, email) VALUES (?,?,?,?,?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, personnel.getFullName());
            ps.setString(2, personnel.getContactNumber());
            ps.setString(3, personnel.getAddress());
            ps.setString(4, personnel.getPosition());
            ps.setString(5, personnel.getOfficeName());
            String empNo = personnel.getEmployeeNumber();
            if (empNo == null || empNo.isEmpty()) ps.setNull(6, java.sql.Types.VARCHAR);
            else ps.setString(6, empNo);
            String email = personnel.getEmail();
            if (email == null || email.isEmpty()) ps.setNull(7, java.sql.Types.VARCHAR);
            else ps.setString(7, email);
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
        String sql = "UPDATE personnel SET full_name=?, contact_number=?, address=?, position=?, office_branch=? WHERE personnel_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, personnel.getFullName());
            ps.setString(2, personnel.getContactNumber());
            ps.setString(3, personnel.getAddress());
            ps.setString(4, personnel.getPosition());
            ps.setString(5, personnel.getOfficeName());
            ps.setInt(6, personnel.getPersonnelId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "UPDATE users SET is_active = 0 WHERE personnel_id = ?";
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
        String empNum = rs.getString("employee_number");
        if (empNum == null) empNum = rs.getString("employee_id");
        p.setEmployeeNumber(empNum);
        p.setEmail(rs.getString("email"));
        int officeId = rs.getInt("office_id");
        if (!rs.wasNull()) p.setOfficeId(officeId);
        String officeName = rs.getString("office_name");
        if (officeName == null || officeName.isBlank()) officeName = rs.getString("office_branch");
        p.setOfficeName(officeName);
        p.setDistrict(rs.getString("district"));
        p.setRegion(rs.getString("region_name"));
        p.setRoleName(rs.getString("role_name"));
        p.setAccountStatus(rs.getString("account_status"));
        return p;
    }
}

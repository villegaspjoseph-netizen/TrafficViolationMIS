package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.security.PasswordHasher;

/**
 * Data access for authentication and user accounts.
 */
public class UserDAO extends BaseDAO {

    private final PasswordHasher hasher = new PasswordHasher();

    public int[] authenticate(String username, String plainPassword) {
        String sql = "SELECT u.user_id, u.personnel_id, u.password_hash, p.full_name, r.role_name " +
                     "FROM users u " +
                     "JOIN personnel p ON u.personnel_id = p.personnel_id " +
                     "JOIN roles r ON u.role_id = r.role_id " +
                     "WHERE u.username = ? AND u.is_active = 1";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    if (hasher.verify(plainPassword, storedHash)) {
                        return new int[] {
                            rs.getInt("user_id"),
                            rs.getInt("personnel_id")
                        };
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }


    public String getRoleName(int userId) {
        String sql = "SELECT r.role_name FROM users u JOIN roles r ON u.role_id = r.role_id WHERE u.user_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("role_name");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }


    public String getFullName(int personnelId) {
        String sql = "SELECT full_name FROM personnel WHERE personnel_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("full_name");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }


    public boolean usernameExists(String username) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }


    public boolean createUser(int personnelId, String username, String plainPassword, int roleId) {
        String hash = hasher.hashPassword(plainPassword);
        String sql = "INSERT INTO users (personnel_id, username, password_hash, role_id, is_active) " +
                     "VALUES (?, ?, ?, ?, 1)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            ps.setString(2, username);
            ps.setString(3, hash);
            ps.setInt(4, roleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }


    public boolean updatePassword(int userId, String newPlainPassword) {
        String hash = hasher.hashPassword(newPlainPassword);
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }


    public boolean setActive(int userId, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE user_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }


    public boolean setRole(int userId, int roleId) {
        String sql = "UPDATE users SET role_id = ? WHERE user_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roleId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }


    public int getRoleIdByUsername(String username) {
        String sql = "SELECT r.role_id FROM users u JOIN roles r ON u.role_id = r.role_id WHERE u.username = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("role_id");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return -1;
    }


    public boolean verifyPassword(int userId, String plainPassword) {
        String sql = "SELECT password_hash FROM users WHERE user_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new PasswordHasher().verify(plainPassword, rs.getString("password_hash"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public int getUserIdByPersonnel(int personnelId) {
        String sql = "SELECT user_id FROM users WHERE personnel_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("user_id");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return -1;
    }

    public boolean isActiveByPersonnel(int personnelId) {
        String sql = "SELECT is_active FROM users WHERE personnel_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("is_active") == 1;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

}

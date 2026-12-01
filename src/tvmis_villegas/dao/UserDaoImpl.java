package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.security.PasswordHasher;

public class UserDaoImpl implements UserDao {

    private final PasswordHasher hasher = new PasswordHasher();

    @Override
    public java.util.Optional<Integer[]> authenticate(String username, String plainPassword) {
        String sql = "SELECT u.user_id, u.personnel_id, u.password_hash, p.full_name, r.role_name "
            + "FROM users u JOIN personnel p ON u.personnel_id = p.personnel_id "
            + "JOIN roles r ON u.role_id = r.role_id WHERE u.username = ? AND u.is_active = 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    if (hasher.verify(plainPassword, storedHash)) {
                        return java.util.Optional.of(new Integer[]{
                            rs.getInt("user_id"), rs.getInt("personnel_id")
                        });
                    }
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return java.util.Optional.empty();
    }

    @Override
    public boolean usernameExists(String username) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    @Override
    public boolean createUser(int personnelId, String username, String plainPassword, int roleId) {
        String hash = hasher.hashPassword(plainPassword);
        String sql = "INSERT INTO users (personnel_id, username, password_hash, role_id, is_active) "
            + "VALUES (?, ?, ?, ?, 1)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            ps.setString(2, username);
            ps.setString(3, hash);
            ps.setInt(4, roleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    @Override
    public boolean updatePassword(int userId, String newPlainPassword) {
        String hash = hasher.hashPassword(newPlainPassword);
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    @Override
    public boolean setActive(int userId, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    @Override
    public boolean setRole(int userId, int roleId) {
        String sql = "UPDATE users SET role_id = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roleId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    @Override
    public String getRoleName(int userId) {
        String sql = "SELECT r.role_name FROM users u JOIN roles r ON u.role_id = r.role_id WHERE u.user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("role_name");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    @Override
    public String getFullName(int personnelId) {
        String sql = "SELECT full_name FROM personnel WHERE personnel_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("full_name");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    @Override
    public int getUserIdByPersonnel(int personnelId) {
        String sql = "SELECT user_id FROM users WHERE personnel_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("user_id");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return -1;
    }

    @Override
    public boolean isActiveByPersonnel(int personnelId) {
        String sql = "SELECT is_active FROM users WHERE personnel_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("is_active") == 1;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    @Override
    public int getRoleIdByUsername(String username) {
        String sql = "SELECT r.role_id FROM users u JOIN roles r ON u.role_id = r.role_id WHERE u.username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("role_id");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return -1;
    }

    @Override
    public boolean verifyPassword(int userId, String plainPassword) {
        String sql = "SELECT password_hash FROM users WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new PasswordHasher().verify(plainPassword, rs.getString("password_hash"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }
}

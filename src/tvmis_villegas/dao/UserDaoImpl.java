package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.security.PasswordHasher;

import tvmis_villegas.util.ErrorReporter;
public class UserDaoImpl implements UserDao {

    private final PasswordHasher hasher = new PasswordHasher();

    @Override
    public java.util.Optional<Integer[]> authenticate(String username, String plainPassword) {
        // Region XI is enforced at the authentication boundary as well as in
        // the registration frame: an account that has a Region XI employee
        // record must be ACTIVE and belong to an office of Region XI. Legacy
        // accounts (bootstrap administrator and older demo users) have no
        // user_accounts row and continue to work unchanged.
        String sql = "SELECT u.user_id, u.personnel_id, u.password_hash, p.full_name, "
            + "r.role_name, ua.account_status, reg.region_code "
            + "FROM users u JOIN personnel p ON u.personnel_id = p.personnel_id "
            + "JOIN roles r ON u.role_id = r.role_id "
            + "LEFT JOIN user_accounts ua ON ua.user_id = u.user_id "
            + "LEFT JOIN employees e ON e.employee_id = ua.employee_id "
            + "LEFT JOIN lto_offices o ON o.office_id = e.office_id "
            + "LEFT JOIN regions reg ON reg.region_id = o.region_id "
            + "WHERE u.username = ? AND u.is_active = 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String accountStatus = rs.getString("account_status");
                    String regionCode = rs.getString("region_code");
                    if (accountStatus != null) {
                        boolean activeAccount = "ACTIVE".equalsIgnoreCase(accountStatus);
                        boolean regionXi = "XI".equalsIgnoreCase(regionCode);
                        if (!activeAccount || !regionXi) {
                            return java.util.Optional.empty();
                        }
                    }
                    String storedHash = rs.getString("password_hash");
                    if (hasher.verify(plainPassword, storedHash)) {
                        return java.util.Optional.of(new Integer[]{
                            rs.getInt("user_id"), rs.getInt("personnel_id")
                        });
                    }
                }
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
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
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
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
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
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
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean setActive(int userId, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean setRole(int userId, int roleId) {
        String sql = "UPDATE users SET role_id = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roleId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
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
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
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
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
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
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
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
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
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
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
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
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return false;
    }
}

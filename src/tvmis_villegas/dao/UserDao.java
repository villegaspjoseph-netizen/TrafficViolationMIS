package tvmis_villegas.dao;

import java.util.Optional;

public interface UserDao {
    Optional<Integer[]> authenticate(String username, String plainPassword);
    boolean usernameExists(String username);
    boolean createUser(int personnelId, String username, String plainPassword, int roleId);
    boolean updatePassword(int userId, String newPlainPassword);
    boolean setActive(int userId, boolean active);
    boolean setRole(int userId, int roleId);
    String getRoleName(int userId);
    String getFullName(int personnelId);
    int getUserIdByPersonnel(int personnelId);
    boolean isActiveByPersonnel(int personnelId);
    int getRoleIdByUsername(String username);
    boolean verifyPassword(int userId, String plainPassword);
}

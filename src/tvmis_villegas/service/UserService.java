package tvmis_villegas.service;

import java.util.Optional;

public interface UserService {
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
    boolean verifyPassword(int userId, String plainPassword);
    int getRoleIdByUsername(String username);
}

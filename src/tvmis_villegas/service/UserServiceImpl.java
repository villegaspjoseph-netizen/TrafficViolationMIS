package tvmis_villegas.service;

import java.util.Optional;
import tvmis_villegas.dao.UserDao;

public class UserServiceImpl implements UserService {

    private final UserDao dao;

    public UserServiceImpl(UserDao dao) { this.dao = dao; }

    @Override public Optional<Integer[]> authenticate(String username, String plainPassword) {
        return dao.authenticate(username, plainPassword);
    }
    @Override public boolean usernameExists(String username) { return dao.usernameExists(username); }
    @Override public boolean createUser(int personnelId, String username, String plainPassword,
                                        int roleId) {
        if (username == null || username.trim().isEmpty()
            || plainPassword == null || plainPassword.isEmpty()) {
            return false;
        }
        if (dao.usernameExists(username.trim())) return false;
        return dao.createUser(personnelId, username.trim(), plainPassword, roleId);
    }
    @Override public boolean updatePassword(int userId, String newPlainPassword) {
        if (newPlainPassword == null || newPlainPassword.isEmpty()) return false;
        return dao.updatePassword(userId, newPlainPassword);
    }
    @Override public boolean setActive(int userId, boolean active) { return dao.setActive(userId, active); }
    @Override public boolean setRole(int userId, int roleId) { return dao.setRole(userId, roleId); }
    @Override public String getRoleName(int userId) { return dao.getRoleName(userId); }
    @Override public String getFullName(int personnelId) { return dao.getFullName(personnelId); }
    @Override public int getUserIdByPersonnel(int personnelId) { return dao.getUserIdByPersonnel(personnelId); }
    @Override public boolean isActiveByPersonnel(int personnelId) { return dao.isActiveByPersonnel(personnelId); }
    @Override public int getRoleIdByUsername(String username) { return dao.getRoleIdByUsername(username); }
    @Override public boolean verifyPassword(int userId, String plainPassword) {
        return dao.verifyPassword(userId, plainPassword);
    }
}

package tvmis_villegas.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.Optional;
import tvmis_villegas.dao.PersonnelDao;
import tvmis_villegas.dao.UserDao;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.model.Personnel;
import tvmis_villegas.model.Session;
import tvmis_villegas.region.RegionXiService;

public class AuthenticationServiceImpl implements AuthenticationService {

    private final UserDao userDao;
    private final PersonnelDao personnelDao;
    private final ActivityLogService auditService;

    public AuthenticationServiceImpl(UserDao userDao, PersonnelDao personnelDao, ActivityLogService auditService) {
        this.userDao = userDao;
        this.personnelDao = personnelDao;
        this.auditService = auditService;
    }

    @Override
    public AuthResult login(String selectedRole, String username, String plainPassword) {
        String user = username == null ? "" : username.trim();
        if (user.isEmpty() || plainPassword == null || plainPassword.isEmpty()
                || selectedRole == null || selectedRole.trim().isEmpty()) {
            return new AuthResult(false, "Please select a role and fill in username and password.");
        }

        try {
            DatabaseConnection.bootstrapDefaultAdmin();
        } catch (Exception e) {
            return new AuthResult(false, "Database not available: " + e.getMessage());
        }

        Optional<Integer[]> result = userDao.authenticate(user, plainPassword);
        if (result.isEmpty()) {
            recordLoginAttempt(null, user, "FAILED");
            String ltoState = RegionXiService.accountStatus(user);
            if ("PENDING".equalsIgnoreCase(ltoState)) {
                return new AuthResult(false,
                    "Your registration is awaiting administrator approval.\n"
                    + "Please sign in again once an LTO Region XI administrator approves it.");
            } else if ("REJECTED".equalsIgnoreCase(ltoState)) {
                return new AuthResult(false, "This registration was rejected by the administrator.");
            } else if ("INACTIVE".equalsIgnoreCase(ltoState)) {
                return new AuthResult(false, "This account is inactive. Contact an LTO Region XI administrator.");
            }
            return new AuthResult(false, "Invalid username or password.");
        }

        Integer[] creds = result.get();
        int userId = creds[0];
        int personnelId = creds[1];

        if (!RegionXiService.isPersonnelAuthorized(personnelId)) {
            recordLoginAttempt(userId, user, "DENIED_REGION");
            return new AuthResult(false, "Access denied. TVMIS is exclusive to approved LTO Region XI personnel.");
        }

        String actualRole = userDao.getRoleName(userId);
        if (!roleMatchesSelection(selectedRole.trim(), actualRole)) {
            recordLoginAttempt(userId, user, "ROLE_MISMATCH");
            return new AuthResult(false,
                "Selected role (" + selectedRole + ") does not match your assigned account role (" + actualRole + ").");
        }

        Personnel p = personnelDao.findById(personnelId);
        String fullName = p != null && !p.getFullName().isEmpty() ? p.getFullName() : userDao.getFullName(personnelId);
        String position = p != null && !p.getPosition().isEmpty() ? p.getPosition() : actualRole;
        String empNum = p != null ? p.getEmployeeNumber() : "";
        int officeId = p != null ? p.getOfficeId() : 0;
        String officeName = p != null ? p.getOfficeName() : "LTO Region XI";
        String district = p != null ? p.getDistrict() : "Davao Region";
        String region = p != null ? p.getRegion() : "REGION XI – DAVAO REGION";

        Session.getInstance().login(userId, personnelId, user, fullName, actualRole,
            position, empNum, officeId, officeName, district, region);

        recordLoginAttempt(userId, user, "SUCCESS");
        auditService.log(personnelId, "LOGIN", "users", userId, null,
            "Logged in: " + user + " (" + actualRole + " - " + officeName + ")");

        return new AuthResult(true, "Welcome, " + fullName);
    }

    @Override
    public void logout() {
        Session s = Session.getInstance();
        if (s.isLoggedIn()) {
            auditService.log(s.getPersonnelId(), "LOGOUT", "users", s.getUserId(), null,
                "Logged out: " + s.getUsername());
        }
        s.logout();
    }

    private boolean roleMatchesSelection(String selected, String actual) {
        if (actual == null) return false;
        if (selected.equalsIgnoreCase(actual)) return true;
        if ("Administrator personnel".equalsIgnoreCase(selected) && "Administrator".equalsIgnoreCase(actual)) {
            return true;
        }
        if ("LTO Traffic Enforcer".equalsIgnoreCase(selected) && "LTO Enforcer".equalsIgnoreCase(actual)) {
            return true;
        }
        if ("LTO Regional Personnel".equalsIgnoreCase(selected) && "LTO REGIONAL PERSONNEL".equalsIgnoreCase(actual)) {
            return true;
        }
        return false;
    }

    private void recordLoginAttempt(Integer userId, String username, String status) {
        String sql = "INSERT INTO login_history (user_id, attempted_username, status) VALUES (?, ?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) ps.setInt(1, userId);
            else ps.setNull(1, java.sql.Types.INTEGER);
            ps.setString(2, username);
            ps.setString(3, status);
            ps.executeUpdate();
        } catch (Exception ignored) {}
    }
}

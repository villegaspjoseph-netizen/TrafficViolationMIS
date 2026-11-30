package tvmis_villegas.model;

/**
 * Holds the currently logged-in personnel session.
 * Role-based access throughout the UI reads Session.getInstance().
 */
public class Session {

    private static Session instance;

    private int personnelId;
    private int userId;
    private String username;
    private String fullName;
    private String roleName;

    private Session() {
    }

    public static Session getInstance() {
        if (instance == null) {
            instance = new Session();
        }
        return instance;
    }

    public static void reset() {
        instance = new Session();
    }

    public boolean isLoggedIn() {
        return userId > 0;
    }

    public void login(int userId, int personnelId, String username, String fullName, String roleName) {
        this.userId = userId;
        this.personnelId = personnelId;
        this.username = username;
        this.fullName = fullName;
        this.roleName = roleName;
    }

    public void logout() {
        reset();
    }

    public int getPersonnelId() { return personnelId; }
    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getRoleName() { return roleName; }

    public boolean isAdministrator() {
        return "Administrator".equalsIgnoreCase(roleName);
    }

    public boolean isFieldOfficer() {
        return "LTO Field Officer".equalsIgnoreCase(roleName);
    }

    public boolean isEnforcer() {
        // The canonical schema uses "LTO Traffic Enforcer"; some live databases
        // store the shorter "LTO Enforcer", so accept both.
        return "LTO Traffic Enforcer".equalsIgnoreCase(roleName)
                || "LTO Enforcer".equalsIgnoreCase(roleName);
    }

    public boolean isPoliceDeputizedAgent() {
        // "Deputized Police Officer" (schema) and "Police Deputized Agent"
        // (live data) refer to the same role.
        return "Deputized Police Officer".equalsIgnoreCase(roleName)
                || "Police Deputized Agent".equalsIgnoreCase(roleName);
    }
}

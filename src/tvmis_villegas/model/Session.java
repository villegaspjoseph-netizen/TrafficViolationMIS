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

    /** Last recorded user-activity timestamp (millis). Zero when not logged in. */
    private long lastActivity;

    /** Default inactivity timeout: 30 minutes. */
    public static final long INACTIVITY_TIMEOUT_MS = 30L * 60 * 1000;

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
        this.lastActivity = System.currentTimeMillis();
    }

    public void logout() {
        reset();
    }

    public int getPersonnelId() { return personnelId; }
    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getRoleName() { return roleName; }

    /** Call on any user-initiated action so the inactivity clock resets. */
    public void touch() {
        if (isLoggedIn()) {
            this.lastActivity = System.currentTimeMillis();
        }
    }

    /** True when logged in and no activity has been recorded within the timeout window. */
    public boolean isExpired() {
        return isLoggedIn()
                && (System.currentTimeMillis() - lastActivity) > INACTIVITY_TIMEOUT_MS;
    }

    public long getLastActivity() { return lastActivity; }

    /** Timeout window in minutes (default 30). */
    public static long getInactivityTimeoutMinutes() {
        return INACTIVITY_TIMEOUT_MS / (60L * 1000L);
    }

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

    /** Agent = any non-administrator enforcement role (Field Officer or Enforcer). */
    public boolean isAgent() {
        return !isAdministrator() && (isFieldOfficer() || isEnforcer());
    }

    /** Regional personnel role — can view records per assigned permissions. */
    public boolean isRegionalPersonnel() {
        return "LTO REGIONAL PERSONNEL".equalsIgnoreCase(roleName);
    }
}

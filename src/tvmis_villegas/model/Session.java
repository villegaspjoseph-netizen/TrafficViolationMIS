package tvmis_villegas.model;

/**
 * Holds the currently logged-in personnel session.
 * Stores identity, role, position, LTO office, and Region XI assignment.
 */
public class Session {

    private static Session instance;

    private int personnelId;
    private int userId;
    private String username;
    private String fullName;
    private String roleName;
    private String position;
    private String employeeNumber;
    private int officeId;
    private String officeName;
    private String district;
    private String region;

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
        login(userId, personnelId, username, fullName, roleName, roleName, "", 0,
              "LTO Region XI", "Davao Region", "REGION XI – DAVAO REGION");
    }

    public void login(int userId, int personnelId, String username, String fullName, String roleName,
                      String position, String employeeNumber, int officeId,
                      String officeName, String district, String region) {
        this.userId = userId;
        this.personnelId = personnelId;
        this.username = username;
        this.fullName = fullName;
        this.roleName = roleName;
        this.position = (position == null || position.isBlank()) ? roleName : position.trim();
        this.employeeNumber = employeeNumber == null ? "" : employeeNumber.trim();
        this.officeId = officeId;
        this.officeName = (officeName == null || officeName.isBlank()) ? "LTO Region XI" : officeName.trim();
        this.district = (district == null || district.isBlank()) ? "Davao Region" : district.trim();
        this.region = (region == null || region.isBlank()) ? "REGION XI – DAVAO REGION" : region.trim();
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
    public String getPosition() { return position != null ? position : roleName; }
    public String getEmployeeNumber() { return employeeNumber != null ? employeeNumber : ""; }
    public int getOfficeId() { return officeId; }
    public String getOfficeName() { return officeName != null && !officeName.isEmpty() ? officeName : "LTO Region XI"; }
    public String getDistrict() { return district != null && !district.isEmpty() ? district : "Davao Region"; }
    public String getRegion() { return region != null && !region.isEmpty() ? region : "REGION XI – DAVAO REGION"; }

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

    /** Any authorized non-admin LTO Region XI personnel. */
    public boolean isRegularPersonnel() {
        return !isAdministrator() && (isFieldOfficer() || isEnforcer() || isRegionalPersonnel());
    }
}

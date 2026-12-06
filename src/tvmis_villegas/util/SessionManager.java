package tvmis_villegas.util;

import tvmis_villegas.model.Session;

/**
 * Facade for accessing the active user session and backend permission checks.
 */
public final class SessionManager {

    private SessionManager() {}

    public static Session current() {
        return Session.getInstance();
    }

    public static boolean isLoggedIn() {
        return Session.getInstance().isLoggedIn();
    }

    public static boolean isAdministrator() {
        return Session.getInstance().isLoggedIn() && Session.getInstance().isAdministrator();
    }

    public static boolean canEncodeApprehension() {
        Session s = Session.getInstance();
        return s.isLoggedIn() && (s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer());
    }

    public static boolean canGenerateTop() {
        return canEncodeApprehension();
    }

    public static boolean canViewRecords() {
        Session s = Session.getInstance();
        return s.isLoggedIn() && (s.isAdministrator() || s.isFieldOfficer() || s.isEnforcer() || s.isRegionalPersonnel());
    }

    /**
     * Enforces administrator-only access at the backend service layer.
     * Throws {@link SecurityException} if a logged-in non-administrator attempts the action.
     */
    public static void requireAdministrator(String actionDescription) {
        Session s = Session.getInstance();
        if (s.isLoggedIn() && !s.isAdministrator()) {
            throw new SecurityException("Administrator authorization required for: " + actionDescription);
        }
    }

    public static void requireLoggedIn() {
        if (!Session.getInstance().isLoggedIn()) {
            throw new SecurityException("Active LTO Region XI personnel session is required.");
        }
    }
}

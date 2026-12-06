package tvmis_villegas.service;

import tvmis_villegas.dao.ActivityLogDao;
import tvmis_villegas.dao.ActivityLogDaoImpl;
import tvmis_villegas.model.Session;

/**
 * Backend role-based authorization guard.
 * Ensures privileged operations cannot be executed by unauthorized roles even if
 * triggered programmatically outside UI button visibility.
 */
public final class AuthorizationService {

    private static final ActivityLogDao AUDIT = new ActivityLogDaoImpl();

    private AuthorizationService() {}

    /**
     * Enforces that if a user session is active, it belongs to an Administrator.
     * Logs any unauthorized attempt to {@code activity_logs} before throwing.
     */
    public static void requireAdministrator(String action, String tableName, int recordId) {
        Session s = Session.getInstance();
        if (s.isLoggedIn() && !s.isAdministrator()) {
            try {
                AUDIT.log(s.getPersonnelId(), "UNAUTHORIZED_ATTEMPT", tableName, recordId,
                    null, "Denied non-admin action '" + action + "' for role " + s.getRoleName());
            } catch (Exception ignored) {}
            throw new SecurityException("Access denied: Administrator authorization is required for " + action + ".");
        }
    }

    /**
     * Enforces that if a user session is active, the user is authorized to encode
     * apprehensions or generate Digital T.O.P.s (Administrator, Field Officer, or Enforcer).
     */
    public static void requireApprehensionPrivilege(String action) {
        Session s = Session.getInstance();
        if (s.isLoggedIn() && !s.isAdministrator() && !s.isFieldOfficer() && !s.isEnforcer()) {
            try {
                AUDIT.log(s.getPersonnelId(), "UNAUTHORIZED_ATTEMPT", "violations", 0,
                    null, "Denied enforcement action '" + action + "' for role " + s.getRoleName());
            } catch (Exception ignored) {}
            throw new SecurityException("Access denied: your role (" + s.getRoleName()
                + ") is not authorized for " + action + ".");
        }
    }
}

package tvmis_villegas.service;

/**
 * Authentication service abstraction for LTO Region XI personnel sign-in and sign-out.
 */
public interface AuthenticationService {

    class AuthResult {
        public final boolean success;
        public final String message;
        public AuthResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }

    AuthResult login(String selectedRole, String username, String plainPassword);
    void logout();
}

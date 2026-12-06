package tvmis_villegas.region;

/**
 * Result of a registration attempt. The message is written for the person
 * filling in the registration frame (for example "Employee ID is already
 * registered" or "Your account is pending administrator approval").
 */
public class RegistrationResult {

    private final boolean success;
    private final String message;

    public RegistrationResult(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }

    public static RegistrationResult ok(String message) {
        return new RegistrationResult(true, message);
    }

    public static RegistrationResult fail(String message) {
        return new RegistrationResult(false, message);
    }
}

package tvmis_villegas.util;

/**
 * Centralized input validation helpers for TVMIS forms and services.
 */
public final class InputValidator {

    private InputValidator() {}

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean isValidLicenseNumber(String license) {
        if (isBlank(license)) return false;
        String clean = license.trim();
        return clean.length() >= 5 && clean.length() <= 30 && clean.matches("^[A-Za-z0-9\\-\\s]+$");
    }

    public static boolean isValidPlateNumber(String plate) {
        if (isBlank(plate)) return false;
        String clean = plate.trim();
        return clean.length() >= 3 && clean.length() <= 20 && clean.matches("^[A-Za-z0-9\\-\\s]+$");
    }

    public static boolean isPositiveAmount(double amount) {
        return !Double.isNaN(amount) && !Double.isInfinite(amount) && amount > 0;
    }

    public static String safe(String value) {
        return value == null ? "" : value.trim();
    }
}

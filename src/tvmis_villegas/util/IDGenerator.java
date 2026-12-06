package tvmis_villegas.util;

import java.time.LocalDate;

/**
 * Formats and generates unique human-readable reference numbers for TVMIS entities.
 */
public final class IDGenerator {

    private IDGenerator() {}

    public static String formatViolatorCode(int violatorId) {
        return violatorId > 0 ? String.format("VIO-%06d", violatorId) : "Auto-generated";
    }

    public static String formatVehicleCode(int vehicleId) {
        return vehicleId > 0 ? String.format("VEH-%06d", vehicleId) : "Auto-generated";
    }

    public static String formatApprehensionCode(int apprehensionId) {
        return apprehensionId > 0 ? String.format("APP-%06d", apprehensionId) : "Auto-generated";
    }

    public static String formatTopNumber(int sequence) {
        return "TVMIS-" + LocalDate.now().getYear() + "-" + String.format("%06d", Math.max(1, sequence));
    }
}

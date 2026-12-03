package tvmis_villegas.ui;

/**
 * Workflow context for the three-panel traffic apprehension workflow.
 *
 * <p>Holds the currently registered violator and vehicle from Panel 1, and
 * the recorded violation from Panel 2, so Panel 3 (Digital T.O.P.) can
 * auto-generate without manual re-entry. Enforces sequential order:
 * Panel 1 → Panel 2 → Panel 3.</p>
 */
public class ApprehensionContext {

    /** Step 1 data: registered violator (null until Panel 1 completed). */
    public static ViolatorContext currentViolator = null;

    /** Step 1 data: registered vehicle (null until Panel 1 completed). */
    public static VehicleContext currentVehicle = null;

    /** Step 2 data: recorded violation ID (null until Panel 2 completed). */
    public static Integer currentViolationId = null;

    /** Whether Panel 1 (violator+vehicle) has been completed. */
    public static boolean panel1Complete = false;

    /** Whether Panel 2 (violation) has been completed. */
    public static boolean panel2Complete = false;

    /** Reset the entire workflow context. */
    public static void reset() {
        currentViolator = null;
        currentVehicle = null;
        currentViolationId = null;
        panel1Complete = false;
        panel2Complete = false;
    }

    /** Snapshot of violator data captured at Panel 1 completion. */
    public static class ViolatorContext {
        public final int violatorId;
        public final String fullName;
        public final String licenseNumber;
        public final String address;
        public final String contactNumber;
        public final String licenseClassification;

        public ViolatorContext(int violatorId, String fullName, String licenseNumber,
                String address, String contactNumber, String licenseClassification) {
            this.violatorId = violatorId;
            this.fullName = fullName;
            this.licenseNumber = licenseNumber;
            this.address = address;
            this.contactNumber = contactNumber;
            this.licenseClassification = licenseClassification;
        }
    }

    /** Snapshot of vehicle data captured at Panel 1 completion. */
    public static class VehicleContext {
        public final int vehicleId;
        public final String plateNumber;
        public final String vehicleType;
        public final String brand;
        public final String model;
        public final String color;
        public final String bodyType;
        public final String yearModel;
        public final String engineNo;
        public final String chassisNo;
        public final String mvFileNo;
        public final String fuelType;
        public final String classification;

        public VehicleContext(int vehicleId, String plateNumber, String vehicleType,
                String brand, String model, String color, String bodyType,
                String yearModel, String engineNo, String chassisNo,
                String mvFileNo, String fuelType, String classification) {
            this.vehicleId = vehicleId;
            this.plateNumber = plateNumber;
            this.vehicleType = vehicleType;
            this.brand = brand;
            this.model = model;
            this.color = color;
            this.bodyType = bodyType;
            this.yearModel = yearModel;
            this.engineNo = engineNo;
            this.chassisNo = chassisNo;
            this.mvFileNo = mvFileNo;
            this.fuelType = fuelType;
            this.classification = classification;
        }
    }
}

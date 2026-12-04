package tvmis_villegas.dao;

import java.sql.Timestamp;

/**
 * Lightweight projection of a violation with its related violator/vehicle
 * details, loaded in a single JOIN query to avoid N+1 reads in the records table.
 */
public class ViolationSummary {

    public int violationId;
    public int violatorId;
    public String violatorName;
    public String licenseNumber;
    public int vehicleId;
    public String plateNumber;
    public String vehicleType;
    public String typeDescription;
    public int offenseNumber;
    public double fineAmount;
    public Timestamp violationDate;
    public String location;
    public String paymentStatus;

    public ViolationSummary(int violationId, int violatorId, String violatorName, String licenseNumber,
                            int vehicleId, String plateNumber, String vehicleType,
                            String typeDescription, int offenseNumber, double fineAmount,
                            Timestamp violationDate, String location, String paymentStatus) {
        this.violationId = violationId;
        this.violatorId = violatorId;
        this.violatorName = violatorName;
        this.licenseNumber = licenseNumber;
        this.vehicleId = vehicleId;
        this.plateNumber = plateNumber;
        this.vehicleType = vehicleType;
        this.typeDescription = typeDescription;
        this.offenseNumber = offenseNumber;
        this.fineAmount = fineAmount;
        this.violationDate = violationDate;
        this.location = location;
        this.paymentStatus = paymentStatus;
    }
}

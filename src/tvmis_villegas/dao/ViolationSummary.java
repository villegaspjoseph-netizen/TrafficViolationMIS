package tvmis_villegas.dao;

import java.sql.Timestamp;

/**
 * Enriched projection of a violation/apprehension with violator, vehicle,
 * violation type, T.O.P., personnel, and LTO office details.
 */
public class ViolationSummary {

    public int violationId;
    public int violatorId;
    public String violatorName;
    public String licenseNumber;
    public String violatorAddress;
    public int vehicleId;
    public String plateNumber;
    public String vehicleType;
    public String vehicleMakeModel;
    public String violationCode;
    public String typeDescription;
    public int offenseNumber;
    public double fineAmount;
    public Timestamp violationDate;
    public String location;
    public String paymentStatus;
    public String recordStatus;
    public int personnelId;
    public String officerName;
    public String officerPosition;
    public String officeBranch;
    public String topNumber;
    public String remarks;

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
        this.recordStatus = "PAID".equalsIgnoreCase(paymentStatus) ? "SETTLED" : "ACTIVE";
    }
}

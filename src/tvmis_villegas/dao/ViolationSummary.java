package tvmis_villegas.dao;

import java.sql.Timestamp;

/**
 * Lightweight projection of a violation with its related violator/vehicle
 * details, loaded in a single JOIN query to avoid N+1 reads in the records table.
 */
public class ViolationSummary {

    public int violationId;
    public String violatorName;
    public String licenseNumber;
    public String plateNumber;
    public String typeDescription;
    public double fineAmount;
    public Timestamp violationDate;
    public String location;
    public String paymentStatus;

    public ViolationSummary(int violationId, String violatorName, String licenseNumber,
                            String plateNumber, String typeDescription, double fineAmount,
                            Timestamp violationDate, String location, String paymentStatus) {
        this.violationId = violationId;
        this.violatorName = violatorName;
        this.licenseNumber = licenseNumber;
        this.plateNumber = plateNumber;
        this.typeDescription = typeDescription;
        this.fineAmount = fineAmount;
        this.violationDate = violationDate;
        this.location = location;
        this.paymentStatus = paymentStatus;
    }
}

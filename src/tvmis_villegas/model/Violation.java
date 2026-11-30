package tvmis_villegas.model;

import java.sql.Timestamp;

public class Violation {
    private int violationId;
    private int violatorId;
    private Integer vehicleId;
    private int personnelId;
    private int violationTypeId;
    private Timestamp violationDate;
    private String violationLocation;
    private String description;
    private double fineAmount;
    private String paymentStatus;

    public Violation() {}

    public Violation(int violationId, int violatorId, Integer vehicleId, int personnelId,
            int violationTypeId, Timestamp violationDate, String violationLocation,
            String description, double fineAmount, String paymentStatus) {
        this.violationId = violationId;
        this.violatorId = violatorId;
        this.vehicleId = vehicleId;
        this.personnelId = personnelId;
        this.violationTypeId = violationTypeId;
        this.violationDate = violationDate;
        this.violationLocation = violationLocation;
        this.description = description;
        this.fineAmount = fineAmount;
        this.paymentStatus = paymentStatus;
    }

    public int getViolationId() { return violationId; }
    public void setViolationId(int violationId) { this.violationId = violationId; }
    public int getViolatorId() { return violatorId; }
    public void setViolatorId(int violatorId) { this.violatorId = violatorId; }
    public Integer getVehicleId() { return vehicleId; }
    public void setVehicleId(Integer vehicleId) { this.vehicleId = vehicleId; }
    public int getPersonnelId() { return personnelId; }
    public void setPersonnelId(int personnelId) { this.personnelId = personnelId; }
    public int getViolationTypeId() { return violationTypeId; }
    public void setViolationTypeId(int violationTypeId) { this.violationTypeId = violationTypeId; }
    public Timestamp getViolationDate() { return violationDate; }
    public void setViolationDate(Timestamp violationDate) { this.violationDate = violationDate; }
    public String getViolationLocation() { return violationLocation; }
    public void setViolationLocation(String violationLocation) { this.violationLocation = violationLocation; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getFineAmount() { return fineAmount; }
    public void setFineAmount(double fineAmount) { this.fineAmount = fineAmount; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
}

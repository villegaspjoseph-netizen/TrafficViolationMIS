package tvmis_villegas.model;

import java.sql.Timestamp;

/**
 * Traffic apprehension / violation entity extending {@link BaseRecord}.
 */
public class Violation extends BaseRecord {

    private int violatorId;
    private Integer vehicleId;
    private int personnelId;
    private int violationTypeId;
    private Integer officeId;
    private int offenseNumber = 1;
    private Timestamp violationDate;
    private String violationLocation;
    private String description;
    private double fineAmount;
    private String paymentStatus;
    private String recordStatus = "ACTIVE";
    private String officeBranch;
    private String district;

    public Violation() {
        super();
        this.paymentStatus = "UNPAID";
        this.recordStatus = "ACTIVE";
    }

    @Override
    public String getRecordCategory() {
        return "Traffic Apprehension";
    }

    public int getViolationId() { return getId(); }
    public void setViolationId(int violationId) { setId(violationId); }

    public int getApprehensionId() { return getId(); }
    public void setApprehensionId(int apprehensionId) { setId(apprehensionId); }

    public int getViolatorId() { return violatorId; }
    public void setViolatorId(int violatorId) { this.violatorId = violatorId; }

    public Integer getVehicleId() { return vehicleId; }
    public void setVehicleId(Integer vehicleId) { this.vehicleId = vehicleId; }

    public int getPersonnelId() { return personnelId; }
    public void setPersonnelId(int personnelId) { this.personnelId = personnelId; }

    public int getViolationTypeId() { return violationTypeId; }
    public void setViolationTypeId(int violationTypeId) { this.violationTypeId = violationTypeId; }

    public Integer getOfficeId() { return officeId; }
    public void setOfficeId(Integer officeId) { this.officeId = officeId; }

    public int getOffenseNumber() { return offenseNumber; }
    public void setOffenseNumber(int offenseNumber) {
        this.offenseNumber = Math.max(1, offenseNumber);
    }

    public Timestamp getViolationDate() { return violationDate; }
    public void setViolationDate(Timestamp violationDate) {
        this.violationDate = violationDate;
        if (violationDate != null) {
            setCreatedAt(violationDate.toLocalDateTime());
        }
    }

    public String getViolationLocation() { return violationLocation; }
    public void setViolationLocation(String violationLocation) {
        this.violationLocation = violationLocation == null ? "" : violationLocation.trim();
    }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public double getFineAmount() { return fineAmount; }
    public void setFineAmount(double fineAmount) { this.fineAmount = fineAmount; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus == null ? "UNPAID" : paymentStatus.trim();
    }

    public String getRecordStatus() { return recordStatus; }
    public void setRecordStatus(String recordStatus) {
        this.recordStatus = (recordStatus == null || recordStatus.trim().isEmpty()) ? "ACTIVE" : recordStatus.trim();
        setStatus(this.recordStatus);
    }

    public String getOfficeBranch() { return officeBranch; }
    public void setOfficeBranch(String officeBranch) {
        this.officeBranch = officeBranch == null ? "" : officeBranch.trim();
    }

    public String getDistrict() { return district; }
    public void setDistrict(String district) {
        this.district = district == null ? "" : district.trim();
    }
}

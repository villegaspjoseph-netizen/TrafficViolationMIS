package tvmis_villegas.model;

import java.sql.Timestamp;

/**
 * Digital Temporary Operator's Permit (T.O.P.) record linked to a specific
 * {@link Violation} apprehension record (table {@code top_records}).
 */
public class DigitalTop extends BaseRecord {

    private Integer topPermitId;
    private int apprehensionId;
    private String topNumber;
    private int violatorId;
    private Integer vehicleId;
    private String issuingOffice;
    private Timestamp generationDate;
    private int generatedBy;
    private String documentPath;
    private String topStatus;

    public DigitalTop() {
        super();
        this.topStatus = "ISSUED";
        setStatus("ISSUED");
    }

    @Override
    public String getRecordCategory() {
        return "Digital T.O.P.";
    }

    public int getTopId() { return getId(); }
    public void setTopId(int topId) { setId(topId); }

    public Integer getTopPermitId() { return topPermitId; }
    public void setTopPermitId(Integer topPermitId) { this.topPermitId = topPermitId; }

    public int getApprehensionId() { return apprehensionId; }
    public void setApprehensionId(int apprehensionId) { this.apprehensionId = apprehensionId; }

    public String getTopNumber() { return topNumber; }
    public void setTopNumber(String topNumber) {
        this.topNumber = topNumber == null ? "" : topNumber.trim();
    }

    public int getViolatorId() { return violatorId; }
    public void setViolatorId(int violatorId) { this.violatorId = violatorId; }

    public Integer getVehicleId() { return vehicleId; }
    public void setVehicleId(Integer vehicleId) { this.vehicleId = vehicleId; }

    public String getIssuingOffice() { return issuingOffice; }
    public void setIssuingOffice(String issuingOffice) {
        this.issuingOffice = issuingOffice == null ? "" : issuingOffice.trim();
    }

    public Timestamp getGenerationDate() { return generationDate; }
    public void setGenerationDate(Timestamp generationDate) {
        this.generationDate = generationDate;
        if (generationDate != null) {
            setCreatedAt(generationDate.toLocalDateTime());
        }
    }

    public int getGeneratedBy() { return generatedBy; }
    public void setGeneratedBy(int generatedBy) { this.generatedBy = generatedBy; }

    public String getDocumentPath() { return documentPath; }
    public void setDocumentPath(String documentPath) {
        this.documentPath = documentPath == null ? "" : documentPath.trim();
    }

    public String getTopStatus() { return topStatus; }
    public void setTopStatus(String topStatus) {
        this.topStatus = (topStatus == null || topStatus.trim().isEmpty()) ? "ISSUED" : topStatus.trim();
        setStatus(this.topStatus);
    }
}

package tvmis_villegas.model;

import java.sql.Timestamp;

/**
 * Archived apprehension record extending {@link BaseRecord}.
 */
public class Archive extends BaseRecord {

    private int violationId;
    private Timestamp archivedAt;
    private Integer archivedBy;
    private String reason;
    private String archiveStatus = "ARCHIVED";
    private Timestamp restoredAt;
    private Integer restoredBy;

    // Enriched display fields (populated on joined queries)
    private String violatorName;
    private String licenseNumber;
    private String plateNumber;
    private String violationDescription;
    private double fineAmount;
    private String archivedByName;
    private String restoredByName;

    public Archive() {
        super();
        setStatus("ARCHIVED");
    }

    @Override
    public String getRecordCategory() {
        return "Archived Apprehension";
    }

    public int getArchiveId() { return getId(); }
    public void setArchiveId(int archiveId) { setId(archiveId); }

    public int getViolationId() { return violationId; }
    public void setViolationId(int violationId) { this.violationId = violationId; }

    public Timestamp getArchivedAt() { return archivedAt; }
    public void setArchivedAt(Timestamp archivedAt) {
        this.archivedAt = archivedAt;
        if (archivedAt != null) setCreatedAt(archivedAt.toLocalDateTime());
    }

    public Integer getArchivedBy() { return archivedBy; }
    public void setArchivedBy(Integer archivedBy) { this.archivedBy = archivedBy; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason == null ? "" : reason.trim(); }

    public String getArchiveStatus() { return archiveStatus; }
    public void setArchiveStatus(String archiveStatus) {
        this.archiveStatus = (archiveStatus == null || archiveStatus.isBlank()) ? "ARCHIVED" : archiveStatus.trim();
        setStatus(this.archiveStatus);
    }

    public Timestamp getRestoredAt() { return restoredAt; }
    public void setRestoredAt(Timestamp restoredAt) { this.restoredAt = restoredAt; }

    public Integer getRestoredBy() { return restoredBy; }
    public void setRestoredBy(Integer restoredBy) { this.restoredBy = restoredBy; }

    public String getViolatorName() { return violatorName; }
    public void setViolatorName(String violatorName) { this.violatorName = violatorName; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getPlateNumber() { return plateNumber; }
    public void setPlateNumber(String plateNumber) { this.plateNumber = plateNumber; }

    public String getViolationDescription() { return violationDescription; }
    public void setViolationDescription(String violationDescription) { this.violationDescription = violationDescription; }

    public double getFineAmount() { return fineAmount; }
    public void setFineAmount(double fineAmount) { this.fineAmount = fineAmount; }

    public String getArchivedByName() { return archivedByName; }
    public void setArchivedByName(String archivedByName) { this.archivedByName = archivedByName; }

    public String getRestoredByName() { return restoredByName; }
    public void setRestoredByName(String restoredByName) { this.restoredByName = restoredByName; }
}

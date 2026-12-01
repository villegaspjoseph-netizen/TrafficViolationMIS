package tvmis_villegas.model;

import java.sql.Timestamp;

public class Archive {

    private int archiveId;
    private int violationId;
    private Timestamp archivedAt;
    private Integer archivedBy;
    private String reason;
    private Timestamp restoredAt;
    private Integer restoredBy;

    public Archive() {}

    public int getArchiveId() { return archiveId; }
    public void setArchiveId(int archiveId) { this.archiveId = archiveId; }

    public int getViolationId() { return violationId; }
    public void setViolationId(int violationId) { this.violationId = violationId; }

    public Timestamp getArchivedAt() { return archivedAt; }
    public void setArchivedAt(Timestamp archivedAt) { this.archivedAt = archivedAt; }

    public Integer getArchivedBy() { return archivedBy; }
    public void setArchivedBy(Integer archivedBy) { this.archivedBy = archivedBy; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason == null ? "" : reason.trim(); }

    public Timestamp getRestoredAt() { return restoredAt; }
    public void setRestoredAt(Timestamp restoredAt) { this.restoredAt = restoredAt; }

    public Integer getRestoredBy() { return restoredBy; }
    public void setRestoredBy(Integer restoredBy) { this.restoredBy = restoredBy; }
}

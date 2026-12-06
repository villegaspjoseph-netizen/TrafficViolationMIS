package tvmis_villegas.model;

import java.time.LocalDateTime;

/**
 * Abstract base class for persistent system records sharing an ID, creation
 * timestamp, and status lifecycle.
 */
public abstract class BaseRecord {

    private int id;
    private LocalDateTime createdAt;
    private String status;

    protected BaseRecord() {
        this.status = "ACTIVE";
    }

    protected BaseRecord(int id, LocalDateTime createdAt, String status) {
        this.id = id;
        this.createdAt = createdAt;
        setStatus(status);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = (status == null || status.trim().isEmpty()) ? "ACTIVE" : status.trim();
    }

    /** Polymorphic category name for audit and display purposes. */
    public abstract String getRecordCategory();
}

package tvmis_villegas.model;

import java.sql.Timestamp;

public class ActivityLog {

    private int logId;
    private Integer personnelId;
    private String action;
    private String tableName;
    private Integer recordId;
    private String oldValues;
    private String newValues;
    private Timestamp createdAt;
    private String personnelName;
    private String officeBranch;

    public ActivityLog() {}

    public int getLogId() { return logId; }
    public void setLogId(int logId) { this.logId = logId; }

    public Integer getPersonnelId() { return personnelId; }
    public void setPersonnelId(Integer personnelId) { this.personnelId = personnelId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action == null ? "" : action.trim(); }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) {
        this.tableName = tableName == null ? "" : tableName.trim();
    }

    public Integer getRecordId() { return recordId; }
    public void setRecordId(Integer recordId) { this.recordId = recordId; }

    public String getOldValues() { return oldValues; }
    public void setOldValues(String oldValues) {
        this.oldValues = oldValues == null ? "" : oldValues.trim();
    }

    public String getNewValues() { return newValues; }
    public void setNewValues(String newValues) {
        this.newValues = newValues == null ? "" : newValues.trim();
    }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public String getPersonnelName() { return personnelName; }
    public void setPersonnelName(String personnelName) {
        this.personnelName = personnelName == null ? "—" : personnelName.trim();
    }

    public String getOfficeBranch() { return officeBranch; }
    public void setOfficeBranch(String officeBranch) {
        this.officeBranch = officeBranch == null ? "—" : officeBranch.trim();
    }
}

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

    public ActivityLog() {}

    public ActivityLog(int logId, Integer personnelId, String action, String tableName,
            Integer recordId, String oldValues, String newValues, Timestamp createdAt) {
        this.logId = logId;
        this.personnelId = personnelId;
        this.action = action;
        this.tableName = tableName;
        this.recordId = recordId;
        this.oldValues = oldValues;
        this.newValues = newValues;
        this.createdAt = createdAt;
    }

    public int getLogId() { return logId; }
    public void setLogId(int logId) { this.logId = logId; }
    public Integer getPersonnelId() { return personnelId; }
    public void setPersonnelId(Integer personnelId) { this.personnelId = personnelId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }
    public Integer getRecordId() { return recordId; }
    public void setRecordId(Integer recordId) { this.recordId = recordId; }
    public String getOldValues() { return oldValues; }
    public void setOldValues(String oldValues) { this.oldValues = oldValues; }
    public String getNewValues() { return newValues; }
    public void setNewValues(String newValues) { this.newValues = newValues; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}

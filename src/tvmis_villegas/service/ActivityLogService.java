package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.ActivityLog;

public interface ActivityLogService {
    void log(int personnelId, String action, String tableName, int recordId, String oldValues, String newValues);
    List<ActivityLog> listRecent(int limit);
}

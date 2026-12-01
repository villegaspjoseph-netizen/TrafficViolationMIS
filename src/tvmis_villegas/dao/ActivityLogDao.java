package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.ActivityLog;

public interface ActivityLogDao {
    void log(int personnelId, String action, String tableName, int recordId, String oldValues, String newValues);
    List<ActivityLog> listRecent(int limit);
}

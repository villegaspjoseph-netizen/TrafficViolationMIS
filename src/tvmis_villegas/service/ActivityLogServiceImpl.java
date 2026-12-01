package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.ActivityLogDao;
import tvmis_villegas.model.ActivityLog;

public class ActivityLogServiceImpl implements ActivityLogService {

    private final ActivityLogDao dao;

    public ActivityLogServiceImpl(ActivityLogDao dao) { this.dao = dao; }

    @Override
    public void log(int personnelId, String action, String tableName, int recordId, String oldValues, String newValues) {
        dao.log(personnelId, action, tableName, recordId, oldValues, newValues);
    }

    @Override
    public List<ActivityLog> listRecent(int limit) {
        return dao.listRecent(limit);
    }
}

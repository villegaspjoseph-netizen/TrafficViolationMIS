package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.AdminApprovalLog;

public interface AdminApprovalLogService {
    List<AdminApprovalLog> findAll();
    List<AdminApprovalLog> findByAccountId(int accountId);
    boolean create(AdminApprovalLog log);
}

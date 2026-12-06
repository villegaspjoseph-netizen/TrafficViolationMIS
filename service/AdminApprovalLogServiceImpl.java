package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.AdminApprovalLogDAO;
import tvmis_villegas.model.AdminApprovalLog;

public class AdminApprovalLogServiceImpl implements AdminApprovalLogService {

    private final AdminApprovalLogDAO dao;

    public AdminApprovalLogServiceImpl() {
        this.dao = new AdminApprovalLogDAO();
    }

    @Override
    public List<AdminApprovalLog> findAll() {
        return dao.listAll();
    }

    @Override
    public List<AdminApprovalLog> findByAccountId(int accountId) {
        return dao.findByAccountId(accountId);
    }

    @Override
    public boolean create(AdminApprovalLog log) {
        return dao.create(log);
    }
}

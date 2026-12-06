package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.UserAccountDAO;
import tvmis_villegas.model.UserAccount;

public class UserAccountServiceImpl implements UserAccountService {

    private final UserAccountDAO dao;

    public UserAccountServiceImpl() {
        this.dao = new UserAccountDAO();
    }

    @Override
    public List<UserAccount> findAll() {
        return dao.listAll();
    }

    @Override
    public UserAccount findById(int accountId) {
        return dao.findById(accountId);
    }

    @Override
    public UserAccount findByUsername(String username) {
        return dao.findByUsername(username);
    }

    @Override
    public UserAccount findByPersonnelId(int personnelId) {
        return dao.findByPersonnelId(personnelId);
    }

    @Override
    public boolean create(UserAccount account) {
        return dao.create(account);
    }

    @Override
    public boolean update(UserAccount account) {
        return dao.update(account);
    }

    @Override
    public boolean updateStatus(int accountId, String status) {
        return dao.updateStatus(accountId, status);
    }
}

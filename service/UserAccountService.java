package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.UserAccount;

public interface UserAccountService {
    List<UserAccount> findAll();
    UserAccount findById(int accountId);
    UserAccount findByUsername(String username);
    UserAccount findByPersonnelId(int personnelId);
    boolean create(UserAccount account);
    boolean update(UserAccount account);
    boolean updateStatus(int accountId, String status);
}

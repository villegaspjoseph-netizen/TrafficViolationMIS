package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.Role;

public interface RoleDao {
    List<Role> findAll();
    Role findById(Integer id);
    int getIdByName(String roleName);
}

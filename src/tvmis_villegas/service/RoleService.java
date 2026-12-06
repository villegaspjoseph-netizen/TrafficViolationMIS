package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.Role;

public interface RoleService {
    List<Role> findAll();
    Role findById(int id);
    int getIdByName(String roleName);
}

package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.RoleDao;
import tvmis_villegas.model.Role;

public class RoleServiceImpl implements RoleService {

    private final RoleDao dao;

    public RoleServiceImpl(RoleDao dao) { this.dao = dao; }

    @Override public List<Role> findAll() { return dao.findAll(); }
    @Override public Role findById(int id) { return dao.findById(id); }
    @Override public int getIdByName(String roleName) { return dao.getIdByName(roleName); }
}

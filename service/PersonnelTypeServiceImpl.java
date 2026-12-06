package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.PersonnelTypeDAO;
import tvmis_villegas.model.PersonnelType;

public class PersonnelTypeServiceImpl implements PersonnelTypeService {

    private final PersonnelTypeDAO dao;

    public PersonnelTypeServiceImpl() {
        this.dao = new PersonnelTypeDAO();
    }

    @Override
    public List<PersonnelType> findAll() {
        return dao.listAll();
    }

    @Override
    public PersonnelType findById(int id) {
        return dao.findById(id);
    }
}

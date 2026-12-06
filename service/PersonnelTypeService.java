package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.PersonnelType;

public interface PersonnelTypeService {
    List<PersonnelType> findAll();
    PersonnelType findById(int id);
}

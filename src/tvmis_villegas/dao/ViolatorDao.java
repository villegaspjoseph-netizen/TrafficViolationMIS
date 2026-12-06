package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.Violator;

public interface ViolatorDao extends CrudOperations<Violator> {
    List<Violator> findAll();
    Violator findById(Integer id);
    Violator findByLicense(String licenseNumber);
    List<Violator> search(String keyword);
    boolean save(Violator violator);
    boolean update(Violator violator);
    boolean deactivate(int id);
    boolean deleteHardIfEligible(int id);
    boolean hasRelatedRecords(int id);
    boolean licenseExists(String licenseNumber, int excludeId);
}

package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.Violator;

/**
 * Interface for violator data access — abstraction boundary.
 * UI depends on this interface, not a concrete class.
 */
public interface ViolatorDao {
    List<Violator> findAll();
    Violator findById(Integer id);
    Violator findByLicense(String licenseNumber);
    List<Violator> search(String keyword);
    boolean save(Violator violator);
    boolean update(Violator violator);
    boolean deactivate(int id);
    boolean licenseExists(String licenseNumber, int excludeId);
}

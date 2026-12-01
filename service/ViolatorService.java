package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.Violator;

public interface ViolatorService {
    List<Violator> findAll();
    Violator findById(int id);
    Violator findByLicense(String licenseNumber);
    List<Violator> search(String keyword);
    boolean save(String fullName, String licenseNumber, String address, String contactNumber);
    boolean update(int id, String fullName, String licenseNumber, String address,
                   String contactNumber, boolean active);
    boolean deactivate(int id);
    boolean licenseExists(String licenseNumber, int excludeId);
}

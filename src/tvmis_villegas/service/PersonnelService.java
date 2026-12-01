package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.Personnel;

public interface PersonnelService {
    List<Personnel> findAll();
    Personnel findById(int id);
    List<Personnel> search(String keyword);
    boolean save(String fullName, String contactNumber, String address, String position);
    boolean update(int id, String fullName, String contactNumber, String address,
                   String position);
}

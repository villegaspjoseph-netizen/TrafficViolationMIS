package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.Vehicle;

public interface VehicleDao extends CrudOperations<Vehicle> {
    List<Vehicle> findAll();
    Vehicle findById(Integer id);
    Vehicle findByPlate(String plateNumber);
    List<Vehicle> findByViolator(int violatorId);
    List<Vehicle> search(String keyword);
    boolean save(Vehicle vehicle);
    boolean update(Vehicle vehicle);
    boolean deactivate(int id);
    boolean hasRelatedViolations(int id);
    boolean deleteHardIfEligible(int id);
    boolean plateExists(String plateNumber, int excludeId);
}

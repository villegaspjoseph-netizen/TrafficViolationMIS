package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.Vehicle;

public interface VehicleService {
    List<Vehicle> findAll();
    Vehicle findById(int id);
    Vehicle findByPlate(String plateNumber);
    List<Vehicle> findByViolator(int violatorId);
    List<Vehicle> search(String keyword);
    boolean save(int violatorId, String plateNumber, String vehicleType, String brand,
                 String model, String color, String bodyType, String yearModel,
                 String engineNo, String chassisNo, String mvFileNo, String fuelType,
                 String classification);
    boolean update(int id, int violatorId, String plateNumber, String vehicleType,
                   String brand, String model, String color, String bodyType,
                   String yearModel, String engineNo, String chassisNo, String mvFileNo,
                   String fuelType, String classification, boolean active);
    boolean deactivate(int id);
    boolean plateExists(String plateNumber, int excludeId);
}

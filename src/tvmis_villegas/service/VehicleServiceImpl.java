package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.VehicleDao;
import tvmis_villegas.model.Vehicle;

public class VehicleServiceImpl implements VehicleService {

    private final VehicleDao dao;

    public VehicleServiceImpl(VehicleDao dao) { this.dao = dao; }

    @Override public List<Vehicle> findAll() { return dao.findAll(); }
    @Override public Vehicle findById(int id) { return dao.findById(id); }
    @Override public Vehicle findByPlate(String plateNumber) { return dao.findByPlate(plateNumber); }
    @Override public List<Vehicle> findByViolator(int violatorId) { return dao.findByViolator(violatorId); }
    @Override public List<Vehicle> search(String keyword) { return dao.search(keyword); }

    @Override
    public boolean save(int violatorId, String plateNumber, String vehicleType, String brand,
                        String model, String color, String bodyType, String yearModel,
                        String engineNo, String chassisNo, String mvFileNo, String fuelType,
                        String classification) {
        if (plateNumber == null || plateNumber.trim().isEmpty()) return false;
        if (dao.plateExists(plateNumber.trim(), 0)) return false;
        Vehicle v = new Vehicle();
        v.setViolatorId(violatorId);
        v.setPlateNumber(plateNumber.trim().toUpperCase());
        v.setVehicleType(vehicleType != null ? vehicleType.trim() : "");
        v.setBrand(brand != null ? brand.trim() : "");
        v.setModel(model != null ? model.trim() : "");
        v.setColor(color != null ? color.trim() : "");
        v.setBodyType(bodyType != null ? bodyType.trim() : "");
        v.setYearModel(yearModel != null ? yearModel.trim() : "");
        v.setEngineNo(engineNo != null ? engineNo.trim() : "");
        v.setChassisNo(chassisNo != null ? chassisNo.trim() : "");
        v.setMvFileNo(mvFileNo != null ? mvFileNo.trim() : "");
        v.setFuelType(fuelType != null ? fuelType.trim() : "");
        v.setClassification(classification != null ? classification.trim() : "");
        v.setActive(true);
        return dao.save(v);
    }

    @Override
    public boolean update(int id, int violatorId, String plateNumber, String vehicleType,
                          String brand, String model, String color, String bodyType,
                          String yearModel, String engineNo, String chassisNo, String mvFileNo,
                          String fuelType, String classification, boolean active) {
        if (dao.plateExists(plateNumber.trim(), id)) return false;
        Vehicle v = new Vehicle();
        v.setVehicleId(id);
        v.setViolatorId(violatorId);
        v.setPlateNumber(plateNumber.trim().toUpperCase());
        v.setVehicleType(vehicleType != null ? vehicleType.trim() : "");
        v.setBrand(brand != null ? brand.trim() : "");
        v.setModel(model != null ? model.trim() : "");
        v.setColor(color != null ? color.trim() : "");
        v.setBodyType(bodyType != null ? bodyType.trim() : "");
        v.setYearModel(yearModel != null ? yearModel.trim() : "");
        v.setEngineNo(engineNo != null ? engineNo.trim() : "");
        v.setChassisNo(chassisNo != null ? chassisNo.trim() : "");
        v.setMvFileNo(mvFileNo != null ? mvFileNo.trim() : "");
        v.setFuelType(fuelType != null ? fuelType.trim() : "");
        v.setClassification(classification != null ? classification.trim() : "");
        v.setActive(active);
        return dao.update(v);
    }

    @Override public boolean deactivate(int id) { return dao.deactivate(id); }
    @Override public boolean plateExists(String plateNumber, int excludeId) {
        return dao.plateExists(plateNumber, excludeId);
    }
}

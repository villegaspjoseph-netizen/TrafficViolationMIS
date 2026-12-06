package tvmis_villegas.model;

/**
 * Motor vehicle entity linked to a registered {@link Violator}.
 */
public class Vehicle extends BaseRecord {

    private int violatorId;
    private String plateNumber;
    private String vehicleType;
    private String brand;
    private String model;
    private String color;
    private String bodyType;
    private String yearModel;
    private String engineNo;
    private String chassisNo;
    private String mvFileNo;
    private String fuelType;
    private String classification;
    private boolean active;

    public Vehicle() {
        super();
        this.active = true;
    }

    @Override
    public String getRecordCategory() {
        return "Vehicle Record";
    }

    public int getVehicleId() { return getId(); }
    public void setVehicleId(int vehicleId) { setId(vehicleId); }

    public int getViolatorId() { return violatorId; }
    public void setViolatorId(int violatorId) { this.violatorId = violatorId; }

    public String getPlateNumber() { return plateNumber; }
    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber == null ? "" : plateNumber.trim().toUpperCase();
    }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType == null ? "" : vehicleType.trim();
    }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand == null ? "" : brand.trim(); }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model == null ? "" : model.trim(); }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color == null ? "" : color.trim(); }

    public String getBodyType() { return bodyType; }
    public void setBodyType(String bodyType) { this.bodyType = bodyType == null ? "" : bodyType.trim(); }

    public String getYearModel() { return yearModel; }
    public void setYearModel(String yearModel) { this.yearModel = yearModel == null ? "" : yearModel.trim(); }

    public String getEngineNo() { return engineNo; }
    public void setEngineNo(String engineNo) { this.engineNo = engineNo == null ? "" : engineNo.trim(); }

    public String getChassisNo() { return chassisNo; }
    public void setChassisNo(String chassisNo) { this.chassisNo = chassisNo == null ? "" : chassisNo.trim(); }

    public String getMvFileNo() { return mvFileNo; }
    public void setMvFileNo(String mvFileNo) { this.mvFileNo = mvFileNo == null ? "" : mvFileNo.trim(); }

    public String getFuelType() { return fuelType; }
    public void setFuelType(String fuelType) { this.fuelType = fuelType == null ? "" : fuelType.trim(); }

    public String getClassification() { return classification; }
    public void setClassification(String classification) {
        this.classification = classification == null ? "" : classification.trim();
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) {
        this.active = active;
        setStatus(active ? "ACTIVE" : "INACTIVE");
    }

    @Override
    public String toString() {
        return getId() + " | " + plateNumber + " – " + vehicleType + " – " + brand + " " + model;
    }
}

package tvmis_villegas.model;

public class Vehicle {
    private int vehicleId;
    private int violatorId;
    private String plateNumber;
    private String vehicleType;
    private String brand;
    private String model;
    private String color;
    private boolean isActive;

    public Vehicle() {}

    public Vehicle(int vehicleId, int violatorId, String plateNumber, String vehicleType,
            String brand, String model, String color, boolean isActive) {
        this.vehicleId = vehicleId;
        this.violatorId = violatorId;
        this.plateNumber = plateNumber;
        this.vehicleType = vehicleType;
        this.brand = brand;
        this.model = model;
        this.color = color;
        this.isActive = isActive;
    }

    public int getVehicleId() { return vehicleId; }
    public void setVehicleId(int vehicleId) { this.vehicleId = vehicleId; }
    public int getViolatorId() { return violatorId; }
    public void setViolatorId(int violatorId) { this.violatorId = violatorId; }
    public String getPlateNumber() { return plateNumber; }
    public void setPlateNumber(String plateNumber) { this.plateNumber = plateNumber; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}

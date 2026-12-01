package tvmis_villegas.model;

public class Vehicle {

    private int vehicleId;
    private int violatorId;
    private String plateNumber;
    private String vehicleType;
    private String brand;
    private String model;
    private String color;
    private boolean active;

    public Vehicle() {}

    public int getVehicleId() { return vehicleId; }
    public void setVehicleId(int vehicleId) { this.vehicleId = vehicleId; }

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

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}

package tvmis_villegas.model;

public class Violator {
    private int violatorId;
    private String fullName;
    private String licenseNumber;
    private String address;
    private String contactNumber;
    private boolean isActive;

    public Violator() {}

    public Violator(int violatorId, String fullName, String licenseNumber, String address, String contactNumber, boolean isActive) {
        this.violatorId = violatorId;
        this.fullName = fullName;
        this.licenseNumber = licenseNumber;
        this.address = address;
        this.contactNumber = contactNumber;
        this.isActive = isActive;
    }

    public int getViolatorId() { return violatorId; }
    public void setViolatorId(int violatorId) { this.violatorId = violatorId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}

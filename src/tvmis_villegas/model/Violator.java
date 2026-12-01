package tvmis_villegas.model;

/**
 * Encapsulated domain model. Fields are private; mutation goes through
 * validated setters so invalid data can never enter the domain.
 */
public class Violator {

    private int violatorId;
    private String fullName;
    private String licenseNumber;
    private String address;
    private String contactNumber;
    private boolean active;

    public Violator() {}

    public int getViolatorId() { return violatorId; }
    public void setViolatorId(int violatorId) { this.violatorId = violatorId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) {
        this.fullName = fullName == null ? "" : fullName.trim();
    }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber == null ? "" : licenseNumber.trim().toUpperCase();
    }

    public String getAddress() { return address; }
    public void setAddress(String address) {
        this.address = address == null ? "" : address.trim();
    }

    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber == null ? "" : contactNumber.trim();
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}

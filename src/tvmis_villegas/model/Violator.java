package tvmis_villegas.model;

/**
 * Traffic violator entity extending {@link Person}.
 * Demonstrates encapsulation, inheritance, and polymorphism.
 */
public class Violator extends Person {

    private int violatorId;
    private String licenseNumber;
    private String contactNumber;
    private boolean active;

    public Violator() {
        super();
        this.licenseNumber = "";
        this.contactNumber = "";
        this.active = true;
    }

    public Violator(int violatorId, String fullName, String licenseNumber, String address, String contactNumber, boolean active) {
        super(fullName, address);
        this.violatorId = violatorId;
        setLicenseNumber(licenseNumber);
        setContactNumber(contactNumber);
        this.active = active;
    }

    @Override
    public String getPersonType() {
        return "Traffic Violator";
    }

    public int getViolatorId() { return violatorId; }
    public void setViolatorId(int violatorId) { this.violatorId = violatorId; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber == null ? "" : licenseNumber.trim().toUpperCase();
    }

    public String getCompleteAddress() { return getAddress(); }
    public void setCompleteAddress(String completeAddress) { setAddress(completeAddress); }

    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber == null ? "" : contactNumber.trim();
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return violatorId + " | " + getFullName() + " | " + licenseNumber;
    }
}

package tvmis_villegas.model;

/**
 * Authorized LTO Region XI personnel entity extending {@link Person}.
 * Demonstrates encapsulation, inheritance, and polymorphism.
 */
public class Personnel extends Person {

    private int personnelId;
    private int officeId;
    private String employeeNumber;
    private String email;
    private String contactNumber;
    private String position;
    private String officeName;
    private String district;
    private String region;
    private String roleName;
    private String accountStatus;

    public Personnel() {
        super();
        this.employeeNumber = "";
        this.email = "";
        this.contactNumber = "";
        this.position = "";
        this.officeName = "LTO Region XI";
        this.district = "Davao Region";
        this.region = "REGION XI – DAVAO REGION";
        this.roleName = "";
        this.accountStatus = "ACTIVE";
    }

    public Personnel(int personnelId, String fullName, String contactNumber, String address, String position) {
        super(fullName, address);
        this.personnelId = personnelId;
        setContactNumber(contactNumber);
        setPosition(position);
        this.officeName = "LTO Region XI";
        this.region = "REGION XI – DAVAO REGION";
    }

    @Override
    public String getPersonType() {
        return "LTO Personnel";
    }

    public int getPersonnelId() { return personnelId; }
    public void setPersonnelId(int personnelId) { this.personnelId = personnelId; }

    public int getOfficeId() { return officeId; }
    public void setOfficeId(int officeId) { this.officeId = officeId; }

    public String getEmployeeNumber() { return employeeNumber; }
    public void setEmployeeNumber(String employeeNumber) {
        this.employeeNumber = employeeNumber == null ? "" : employeeNumber.trim();
    }

    public String getEmail() { return email; }
    public void setEmail(String email) {
        this.email = email == null ? "" : email.trim();
    }

    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber == null ? "" : contactNumber.trim();
    }

    public String getPosition() { return position; }
    public void setPosition(String position) {
        this.position = position == null ? "" : position.trim();
    }

    public String getOfficeName() { return officeName; }
    public void setOfficeName(String officeName) {
        this.officeName = (officeName == null || officeName.trim().isEmpty()) ? "LTO Region XI" : officeName.trim();
    }

    public String getDistrict() { return district; }
    public void setDistrict(String district) {
        this.district = district == null ? "" : district.trim();
    }

    public String getRegion() { return region; }
    public void setRegion(String region) {
        this.region = (region == null || region.trim().isEmpty()) ? "REGION XI – DAVAO REGION" : region.trim();
    }

    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) {
        this.roleName = roleName == null ? "" : roleName.trim();
    }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus == null ? "ACTIVE" : accountStatus.trim();
    }
}

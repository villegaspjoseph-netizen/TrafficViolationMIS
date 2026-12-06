package tvmis_villegas.model;

import java.time.LocalDateTime;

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
    private String username;
    private LocalDateTime registrationDate;
    private LocalDateTime lastLogin;
    private Integer provinceId;
    private Integer municipalityId;
    private Integer barangayId;
    private String zipCode;
    private String provinceName;
    private String municipalityName;
    private String barangayName;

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

    /** Username of the associated user account (may be empty for legacy rows). */
    public String getUsername() { return username == null ? "" : username; }
    public void setUsername(String username) { this.username = username == null ? "" : username.trim(); }

    public LocalDateTime getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(LocalDateTime registrationDate) {
        this.registrationDate = registrationDate;
    }

    public LocalDateTime getLastLogin() { return lastLogin; }
    public void setLastLogin(LocalDateTime lastLogin) {
        this.lastLogin = lastLogin;
    }

    public Integer getProvinceId() { return provinceId; }
    public void setProvinceId(Integer provinceId) { this.provinceId = provinceId; }

    public Integer getMunicipalityId() { return municipalityId; }
    public void setMunicipalityId(Integer municipalityId) { this.municipalityId = municipalityId; }

    public Integer getBarangayId() { return barangayId; }
    public void setBarangayId(Integer barangayId) { this.barangayId = barangayId; }

    public String getZipCode() { return zipCode != null ? zipCode : ""; }
    public void setZipCode(String zipCode) { this.zipCode = zipCode == null ? "" : zipCode.trim(); }

    public String getProvinceName() { return provinceName != null ? provinceName : ""; }
    public void setProvinceName(String provinceName) { this.provinceName = provinceName; }

    public String getMunicipalityName() { return municipalityName != null ? municipalityName : ""; }
    public void setMunicipalityName(String municipalityName) { this.municipalityName = municipalityName; }

    public String getBarangayName() { return barangayName != null ? barangayName : ""; }
    public void setBarangayName(String barangayName) { this.barangayName = barangayName; }

    public String getProvince() { return getProvinceName(); }
    public String getMunicipality() { return getMunicipalityName(); }
    public String getBarangay() { return getBarangayName(); }
}

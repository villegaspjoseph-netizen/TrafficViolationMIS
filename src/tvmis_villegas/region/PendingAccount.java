package tvmis_villegas.region;

import java.sql.Timestamp;

/**
 * A registration waiting for administrator approval, read from
 * {@code employees} + {@code user_accounts}. The administrator screen uses
 * this model to show who registered, at which Region XI office, and under
 * which username.
 */
public class PendingAccount {

    private int accountId;
    private int employeeId;
    private String employeeNumber;
    private String fullName;
    private String position;
    private String officeName;
    private String province;
    private String cityMunicipality;
    private String email;
    private String contactNumber;
    private String username;
    private String status;
    private Timestamp createdAt;

    public int getAccountId() { return accountId; }
    public void setAccountId(int accountId) { this.accountId = accountId; }

    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }

    public String getEmployeeNumber() { return employeeNumber; }
    public void setEmployeeNumber(String employeeNumber) { this.employeeNumber = employeeNumber; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }

    public String getOfficeName() { return officeName; }
    public void setOfficeName(String officeName) { this.officeName = officeName; }

    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }

    public String getCityMunicipality() { return cityMunicipality; }
    public void setCityMunicipality(String cityMunicipality) { this.cityMunicipality = cityMunicipality; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    /** "Province / City" used by the approval table. */
    public String getLocation() {
        return province + " / " + cityMunicipality;
    }
}

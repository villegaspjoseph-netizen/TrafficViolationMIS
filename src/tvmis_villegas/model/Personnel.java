package tvmis_villegas.model;

public class Personnel {
    private int personnelId;
    private String fullName;
    private String employeeId;
    private String email;
    private String contactNumber;
    private String officeBranch;
    private String address;
    private String position;

    public Personnel() {}

    public Personnel(int personnelId, String fullName, String contactNumber, String address, String position) {
        this.personnelId = personnelId;
        this.fullName = fullName;
        this.contactNumber = contactNumber;
        this.address = address;
        this.position = position;
    }

    public int getPersonnelId() { return personnelId; }
    public void setPersonnelId(int personnelId) { this.personnelId = personnelId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public String getOfficeBranch() { return officeBranch; }
    public void setOfficeBranch(String officeBranch) { this.officeBranch = officeBranch; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
}

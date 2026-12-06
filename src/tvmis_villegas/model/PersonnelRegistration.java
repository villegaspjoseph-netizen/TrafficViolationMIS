package tvmis_villegas.model;

import java.sql.Timestamp;

/**
 * Model representing a personnel registration request submitted to the TVMIS
 * system. Encapsulates all fields from the {@code employees} and
 * {@code user_accounts} tables joined through the {@code account_id}
 * (request ID).
 *
 * <p>Used by the Personnel Approval module to display requesters in the
 * JTable and to pass selection data between the controller and views.</p>
 */
public class PersonnelRegistration {

    private int requestId;
    private int employeeId;
    private String fullName;
    private String position;
    private String ltoOffice;
    private String officialEmail;
    private String contactNumber;
    private String username;
    private Timestamp registrationDate;
    private String accountStatus;
    private String rejectionReason;
    private Timestamp approvalDate;
    private String approvedBy;

    public PersonnelRegistration() {
    }

    public PersonnelRegistration(int requestId, int employeeId, String fullName,
                                 String position, String ltoOffice, String officialEmail,
                                 String contactNumber, String username,
                                 Timestamp registrationDate, String accountStatus) {
        this.requestId = requestId;
        this.employeeId = employeeId;
        this.fullName = fullName;
        this.position = position;
        this.ltoOffice = ltoOffice;
        this.officialEmail = officialEmail;
        this.contactNumber = contactNumber;
        this.username = username;
        this.registrationDate = registrationDate;
        this.accountStatus = accountStatus;
    }

    public int getRequestId() { return requestId; }
    public void setRequestId(int requestId) { this.requestId = requestId; }

    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }

    public String getLtoOffice() { return ltoOffice; }
    public void setLtoOffice(String ltoOffice) { this.ltoOffice = ltoOffice; }

    public String getOfficialEmail() { return officialEmail; }
    public void setOfficialEmail(String officialEmail) { this.officialEmail = officialEmail; }

    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public Timestamp getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(Timestamp registrationDate) { this.registrationDate = registrationDate; }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public Timestamp getApprovalDate() { return approvalDate; }
    public void setApprovalDate(Timestamp approvalDate) { this.approvalDate = approvalDate; }

    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    /** Returns a display-friendly office address (province / city). */
    public String getOfficeAddress() {
        return ltoOffice != null ? ltoOffice : "—";
    }

    @Override
    public String toString() {
        return "PersonnelRegistration{requestId=" + requestId
            + ", employeeId=" + employeeId
            + ", fullName='" + fullName + '\''
            + ", username='" + username + '\''
            + ", accountStatus='" + accountStatus + '\''
            + '}';
    }
}

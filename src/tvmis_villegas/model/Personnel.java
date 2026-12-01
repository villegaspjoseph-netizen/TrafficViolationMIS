package tvmis_villegas.model;

public class Personnel {

    private int personnelId;
    private String fullName;
    private String contactNumber;
    private String address;
    private String position;

    public Personnel() {}

    public int getPersonnelId() { return personnelId; }
    public void setPersonnelId(int personnelId) { this.personnelId = personnelId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) {
        this.fullName = fullName == null ? "" : fullName.trim();
    }

    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber == null ? "" : contactNumber.trim();
    }

    public String getAddress() { return address; }
    public void setAddress(String address) {
        this.address = address == null ? "" : address.trim();
    }

    public String getPosition() { return position; }
    public void setPosition(String position) {
        this.position = position == null ? "" : position.trim();
    }
}

package tvmis_villegas.model;

import java.sql.Timestamp;

/**
 * Model for Digital Temporary Operator's Permit (TOP).
 * Mirrors the official LTO Temporary Operator's Permit form fields.
 */
public class TopPermit {

    private int topPermitId;
    private String permitNumber;
    private String lastName;
    private String firstName;
    private String middleName;
    private String address;
    private String licenseType;
    private String licenseNumber;
    private String licenseOther;
    private String plateNo;
    private String fileNo;
    private String makeAndType;
    private String engineNo;
    private String chassisNo;
    private String registeredOwner;
    private String ownerAddress;
    private String placeApprehension;
    private java.sql.Date apprehensionDate;
    private java.sql.Time apprehensionTime;
    private String confiscatedItems;
    private String redemptionOffice;
    private String notesRemarks;
    private String officerName;
    private String depIdNo;
    private String unitStation;
    private Timestamp createdAt;
    private Integer createdBy;

    public TopPermit() {}

    public TopPermit(int topPermitId, String permitNumber, String lastName, String firstName,
            String middleName, String address, String licenseType, String licenseNumber,
            String licenseOther, String plateNo, String fileNo, String makeAndType,
            String engineNo, String chassisNo, String registeredOwner, String ownerAddress,
            String placeApprehension, java.sql.Date apprehensionDate, java.sql.Time apprehensionTime,
            String confiscatedItems, String redemptionOffice, String notesRemarks,
            String officerName, String depIdNo, String unitStation, Timestamp createdAt, Integer createdBy) {
        this.topPermitId = topPermitId;
        this.permitNumber = permitNumber;
        this.lastName = lastName;
        this.firstName = firstName;
        this.middleName = middleName;
        this.address = address;
        this.licenseType = licenseType;
        this.licenseNumber = licenseNumber;
        this.licenseOther = licenseOther;
        this.plateNo = plateNo;
        this.fileNo = fileNo;
        this.makeAndType = makeAndType;
        this.engineNo = engineNo;
        this.chassisNo = chassisNo;
        this.registeredOwner = registeredOwner;
        this.ownerAddress = ownerAddress;
        this.placeApprehension = placeApprehension;
        this.apprehensionDate = apprehensionDate;
        this.apprehensionTime = apprehensionTime;
        this.confiscatedItems = confiscatedItems;
        this.redemptionOffice = redemptionOffice;
        this.notesRemarks = notesRemarks;
        this.officerName = officerName;
        this.depIdNo = depIdNo;
        this.unitStation = unitStation;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    public int getTopPermitId() { return topPermitId; }
    public void setTopPermitId(int topPermitId) { this.topPermitId = topPermitId; }
    public String getPermitNumber() { return permitNumber; }
    public void setPermitNumber(String permitNumber) { this.permitNumber = permitNumber; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getMiddleName() { return middleName; }
    public void setMiddleName(String middleName) { this.middleName = middleName; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getLicenseType() { return licenseType; }
    public void setLicenseType(String licenseType) { this.licenseType = licenseType; }
    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }
    public String getLicenseOther() { return licenseOther; }
    public void setLicenseOther(String licenseOther) { this.licenseOther = licenseOther; }
    public String getPlateNo() { return plateNo; }
    public void setPlateNo(String plateNo) { this.plateNo = plateNo; }
    public String getFileNo() { return fileNo; }
    public void setFileNo(String fileNo) { this.fileNo = fileNo; }
    public String getMakeAndType() { return makeAndType; }
    public void setMakeAndType(String makeAndType) { this.makeAndType = makeAndType; }
    public String getEngineNo() { return engineNo; }
    public void setEngineNo(String engineNo) { this.engineNo = engineNo; }
    public String getChassisNo() { return chassisNo; }
    public void setChassisNo(String chassisNo) { this.chassisNo = chassisNo; }
    public String getRegisteredOwner() { return registeredOwner; }
    public void setRegisteredOwner(String registeredOwner) { this.registeredOwner = registeredOwner; }
    public String getOwnerAddress() { return ownerAddress; }
    public void setOwnerAddress(String ownerAddress) { this.ownerAddress = ownerAddress; }
    public String getPlaceApprehension() { return placeApprehension; }
    public void setPlaceApprehension(String placeApprehension) { this.placeApprehension = placeApprehension; }
    public java.sql.Date getApprehensionDate() { return apprehensionDate; }
    public void setApprehensionDate(java.sql.Date apprehensionDate) { this.apprehensionDate = apprehensionDate; }
    public java.sql.Time getApprehensionTime() { return apprehensionTime; }
    public void setApprehensionTime(java.sql.Time apprehensionTime) { this.apprehensionTime = apprehensionTime; }
    public String getConfiscatedItems() { return confiscatedItems; }
    public void setConfiscatedItems(String confiscatedItems) { this.confiscatedItems = confiscatedItems; }
    public String getRedemptionOffice() { return redemptionOffice; }
    public void setRedemptionOffice(String redemptionOffice) { this.redemptionOffice = redemptionOffice; }
    public String getNotesRemarks() { return notesRemarks; }
    public void setNotesRemarks(String notesRemarks) { this.notesRemarks = notesRemarks; }
    public String getOfficerName() { return officerName; }
    public void setOfficerName(String officerName) { this.officerName = officerName; }
    public String getDepIdNo() { return depIdNo; }
    public void setDepIdNo(String depIdNo) { this.depIdNo = depIdNo; }
    public String getUnitStation() { return unitStation; }
    public void setUnitStation(String unitStation) { this.unitStation = unitStation; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public Integer getCreatedBy() { return createdBy; }
    public void setCreatedBy(Integer createdBy) { this.createdBy = createdBy; }
}

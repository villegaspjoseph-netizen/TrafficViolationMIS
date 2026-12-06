package tvmis_villegas.model;

import java.sql.Timestamp;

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
    private String paymentReference;
    private String paymentStatus;

    public TopPermit() {}

    public int getTopPermitId() { return topPermitId; }
    public void setTopPermitId(int topPermitId) { this.topPermitId = topPermitId; }

    public String getPermitNumber() { return permitNumber; }
    public void setPermitNumber(String permitNumber) {
        this.permitNumber = permitNumber == null ? "" : permitNumber.trim();
    }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) {
        this.lastName = lastName == null ? "" : lastName.trim();
    }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) {
        this.firstName = firstName == null ? "" : firstName.trim();
    }

    public String getMiddleName() { return middleName; }
    public void setMiddleName(String middleName) {
        this.middleName = middleName == null ? "" : middleName.trim();
    }

    public String getAddress() { return address; }
    public void setAddress(String address) {
        this.address = address == null ? "" : address.trim();
    }

    public String getLicenseType() { return licenseType; }
    public void setLicenseType(String licenseType) {
        this.licenseType = licenseType == null ? "" : licenseType.trim();
    }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber == null ? "" : licenseNumber.trim();
    }

    public String getLicenseOther() { return licenseOther; }
    public void setLicenseOther(String licenseOther) {
        this.licenseOther = licenseOther == null ? "" : licenseOther.trim();
    }

    public String getPlateNo() { return plateNo; }
    public void setPlateNo(String plateNo) {
        this.plateNo = plateNo == null ? "" : plateNo.trim();
    }

    public String getFileNo() { return fileNo; }
    public void setFileNo(String fileNo) {
        this.fileNo = fileNo == null ? "" : fileNo.trim();
    }

    public String getMakeAndType() { return makeAndType; }
    public void setMakeAndType(String makeAndType) {
        this.makeAndType = makeAndType == null ? "" : makeAndType.trim();
    }

    public String getEngineNo() { return engineNo; }
    public void setEngineNo(String engineNo) {
        this.engineNo = engineNo == null ? "" : engineNo.trim();
    }

    public String getChassisNo() { return chassisNo; }
    public void setChassisNo(String chassisNo) {
        this.chassisNo = chassisNo == null ? "" : chassisNo.trim();
    }

    public String getRegisteredOwner() { return registeredOwner; }
    public void setRegisteredOwner(String registeredOwner) {
        this.registeredOwner = registeredOwner == null ? "" : registeredOwner.trim();
    }

    public String getOwnerAddress() { return ownerAddress; }
    public void setOwnerAddress(String ownerAddress) {
        this.ownerAddress = ownerAddress == null ? "" : ownerAddress.trim();
    }

    public String getPlaceApprehension() { return placeApprehension; }
    public void setPlaceApprehension(String placeApprehension) {
        this.placeApprehension = placeApprehension == null ? "" : placeApprehension.trim();
    }

    public java.sql.Date getApprehensionDate() { return apprehensionDate; }
    public void setApprehensionDate(java.sql.Date apprehensionDate) {
        this.apprehensionDate = apprehensionDate;
    }

    public java.sql.Time getApprehensionTime() { return apprehensionTime; }
    public void setApprehensionTime(java.sql.Time apprehensionTime) {
        this.apprehensionTime = apprehensionTime;
    }

    public String getConfiscatedItems() { return confiscatedItems; }
    public void setConfiscatedItems(String confiscatedItems) {
        this.confiscatedItems = confiscatedItems == null ? "" : confiscatedItems.trim();
    }

    public String getRedemptionOffice() { return redemptionOffice; }
    public void setRedemptionOffice(String redemptionOffice) {
        this.redemptionOffice = redemptionOffice == null ? "" : redemptionOffice.trim();
    }

    public String getNotesRemarks() { return notesRemarks; }
    public void setNotesRemarks(String notesRemarks) {
        this.notesRemarks = notesRemarks == null ? "" : notesRemarks.trim();
    }

    public String getOfficerName() { return officerName; }
    public void setOfficerName(String officerName) {
        this.officerName = officerName == null ? "" : officerName.trim();
    }

    public String getDepIdNo() { return depIdNo; }
    public void setDepIdNo(String depIdNo) {
        this.depIdNo = depIdNo == null ? "" : depIdNo.trim();
    }

    public String getUnitStation() { return unitStation; }
    public void setUnitStation(String unitStation) {
        this.unitStation = unitStation == null ? "" : unitStation.trim();
    }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Integer getCreatedBy() { return createdBy; }
    public void setCreatedBy(Integer createdBy) { this.createdBy = createdBy; }

    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) {
        this.paymentReference = paymentReference == null ? "" : paymentReference.trim();
    }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus == null ? "UNPAID" : paymentStatus.trim();
    }
}

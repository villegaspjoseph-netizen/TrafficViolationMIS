package tvmis_villegas.model;

/**
 * LTO Region XI District / Extension Office model.
 */
public class Office {

    private int officeId;
    private int regionId;
    private String officeName;
    private String officeCode;
    private String district;
    private String region;
    private String officeAddress;
    private String officeStatus;

    public Office() {}

    public int getOfficeId() { return officeId; }
    public void setOfficeId(int officeId) { this.officeId = officeId; }

    public int getRegionId() { return regionId; }
    public void setRegionId(int regionId) { this.regionId = regionId; }

    public String getOfficeName() { return officeName; }
    public void setOfficeName(String officeName) { this.officeName = officeName == null ? "" : officeName.trim(); }

    public String getOfficeCode() { return officeCode; }
    public void setOfficeCode(String officeCode) { this.officeCode = officeCode == null ? "" : officeCode.trim(); }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district == null ? "" : district.trim(); }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region == null ? "" : region.trim(); }

    public String getOfficeAddress() { return officeAddress; }
    public void setOfficeAddress(String officeAddress) { this.officeAddress = officeAddress == null ? "" : officeAddress.trim(); }

    public String getOfficeStatus() { return officeStatus; }
    public void setOfficeStatus(String officeStatus) { this.officeStatus = officeStatus == null ? "ACTIVE" : officeStatus.trim(); }

    @Override
    public String toString() {
        return officeName;
    }
}

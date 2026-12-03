package tvmis_villegas.region;

/**
 * An authorized LTO office loaded from the {@code lto_offices} table.
 *
 * <p>Province and city/municipality are never typed by the registrant: they
 * come from this database row, which is linked to a region row. That keeps the
 * Region XI restriction consistent between the dropdown, the registration
 * transaction, and the database foreign keys.</p>
 */
public class LtoOffice {

    private int officeId;
    private int regionId;
    private String officeName;
    private String province;
    private String cityMunicipality;
    private String regionCode;
    private String regionName;
    private boolean active;

    public LtoOffice() {
    }

    public int getOfficeId() { return officeId; }
    public void setOfficeId(int officeId) { this.officeId = officeId; }

    public int getRegionId() { return regionId; }
    public void setRegionId(int regionId) { this.regionId = regionId; }

    public String getOfficeName() { return officeName; }
    public void setOfficeName(String officeName) {
        this.officeName = officeName == null ? "" : officeName.trim();
    }

    public String getProvince() { return province; }
    public void setProvince(String province) {
        this.province = province == null ? "" : province.trim();
    }

    public String getCityMunicipality() { return cityMunicipality; }
    public void setCityMunicipality(String cityMunicipality) {
        this.cityMunicipality = cityMunicipality == null ? "" : cityMunicipality.trim();
    }

    public String getRegionCode() { return regionCode; }
    public void setRegionCode(String regionCode) { this.regionCode = regionCode; }

    public String getRegionName() { return regionName; }
    public void setRegionName(String regionName) { this.regionName = regionName; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    /** Province and city in one line, used for the personnel address. */
    public String getLocation() {
        return cityMunicipality + ", " + province;
    }

    @Override
    public String toString() {
        return officeName;
    }
}

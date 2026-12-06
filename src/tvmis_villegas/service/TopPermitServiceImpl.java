package tvmis_villegas.service;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.dao.TopPermitDao;
import tvmis_villegas.model.TopPermit;

public class TopPermitServiceImpl implements TopPermitService {

    private final TopPermitDao dao;

    public TopPermitServiceImpl(TopPermitDao dao) { this.dao = dao; }

    @Override
    public boolean save(String permitNumber, String lastName, String firstName,
                        String middleName, String address, String licenseType,
                        String licenseNumber, String licenseOther, String plateNo,
                        String fileNo, String makeAndType, String engineNo,
                        String chassisNo, String registeredOwner, String ownerAddress,
                        String placeApprehension, java.sql.Date apprehensionDate,
                        java.sql.Time apprehensionTime, String confiscatedItems,
                        String redemptionOffice, String notesRemarks, String officerName,
                        String depIdNo, String unitStation, String paymentReference,
                        String paymentStatus, int createdBy) {
        if (permitNumber == null || permitNumber.trim().isEmpty()
            || lastName == null || lastName.trim().isEmpty()
            || firstName == null || firstName.trim().isEmpty()) {
            return false;
        }
        if (dao.findByPermitNumber(permitNumber.trim()) != null) {
            return false; // duplicate
        }
        TopPermit p = new TopPermit();
        p.setPermitNumber(permitNumber.trim());
        p.setLastName(lastName.trim());
        p.setFirstName(firstName.trim());
        p.setMiddleName(middleName != null ? middleName.trim() : "");
        p.setAddress(address != null ? address.trim() : "");
        p.setLicenseType(licenseType != null ? licenseType.trim() : "");
        p.setLicenseNumber(licenseNumber != null ? licenseNumber.trim() : "");
        p.setLicenseOther(licenseOther != null ? licenseOther.trim() : "");
        p.setPlateNo(plateNo != null ? plateNo.trim() : "");
        p.setFileNo(fileNo != null ? fileNo.trim() : "");
        p.setMakeAndType(makeAndType != null ? makeAndType.trim() : "");
        p.setEngineNo(engineNo != null ? engineNo.trim() : "");
        p.setChassisNo(chassisNo != null ? chassisNo.trim() : "");
        p.setRegisteredOwner(registeredOwner != null ? registeredOwner.trim() : "");
        p.setOwnerAddress(ownerAddress != null ? ownerAddress.trim() : "");
        p.setPlaceApprehension(placeApprehension != null ? placeApprehension.trim() : "");
        p.setApprehensionDate(apprehensionDate);
        p.setApprehensionTime(apprehensionTime);
        p.setConfiscatedItems(confiscatedItems != null ? confiscatedItems.trim() : "");
        p.setRedemptionOffice(redemptionOffice != null ? redemptionOffice.trim() : "");
        p.setNotesRemarks(notesRemarks != null ? notesRemarks.trim() : "");
        p.setOfficerName(officerName != null ? officerName.trim() : "");
        p.setDepIdNo(depIdNo != null ? depIdNo.trim() : "");
        p.setUnitStation(unitStation != null ? unitStation.trim() : "");
        p.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        p.setCreatedBy(createdBy);
        p.setPaymentReference(paymentReference != null ? paymentReference.trim() : "");
        p.setPaymentStatus(paymentStatus != null ? paymentStatus.trim() : "UNPAID");
        return dao.save(p);
    }

    @Override public TopPermit findById(int id) { return dao.findById(id); }
    @Override public TopPermit findByPermitNumber(String permitNumber) {
        return dao.findByPermitNumber(permitNumber);
    }
    @Override public List<TopPermit> findAll() { return dao.findAll(); }
    @Override public List<TopPermit> search(String keyword) { return dao.search(keyword); }

    @Override
    public boolean update(int id, String permitNumber, String lastName, String firstName,
                          String middleName, String address, String licenseType,
                          String licenseNumber, String licenseOther, String plateNo,
                          String fileNo, String makeAndType, String engineNo,
                          String chassisNo, String registeredOwner, String ownerAddress,
                          String placeApprehension, java.sql.Date apprehensionDate,
                          java.sql.Time apprehensionTime, String confiscatedItems,
                          String redemptionOffice, String notesRemarks, String officerName,
                          String depIdNo, String unitStation,
                          String paymentReference, String paymentStatus) {
        TopPermit p = new TopPermit();
        p.setTopPermitId(id);
        p.setPermitNumber(permitNumber.trim());
        p.setLastName(lastName.trim());
        p.setFirstName(firstName.trim());
        p.setMiddleName(middleName != null ? middleName.trim() : "");
        p.setAddress(address != null ? address.trim() : "");
        p.setLicenseType(licenseType != null ? licenseType.trim() : "");
        p.setLicenseNumber(licenseNumber != null ? licenseNumber.trim() : "");
        p.setLicenseOther(licenseOther != null ? licenseOther.trim() : "");
        p.setPlateNo(plateNo != null ? plateNo.trim() : "");
        p.setFileNo(fileNo != null ? fileNo.trim() : "");
        p.setMakeAndType(makeAndType != null ? makeAndType.trim() : "");
        p.setEngineNo(engineNo != null ? engineNo.trim() : "");
        p.setChassisNo(chassisNo != null ? chassisNo.trim() : "");
        p.setRegisteredOwner(registeredOwner != null ? registeredOwner.trim() : "");
        p.setOwnerAddress(ownerAddress != null ? ownerAddress.trim() : "");
        p.setPlaceApprehension(placeApprehension != null ? placeApprehension.trim() : "");
        p.setApprehensionDate(apprehensionDate);
        p.setApprehensionTime(apprehensionTime);
        p.setConfiscatedItems(confiscatedItems != null ? confiscatedItems.trim() : "");
        p.setRedemptionOffice(redemptionOffice != null ? redemptionOffice.trim() : "");
        p.setNotesRemarks(notesRemarks != null ? notesRemarks.trim() : "");
        p.setOfficerName(officerName != null ? officerName.trim() : "");
        p.setDepIdNo(depIdNo != null ? depIdNo.trim() : "");
        p.setUnitStation(unitStation != null ? unitStation.trim() : "");
        p.setPaymentReference(paymentReference != null ? paymentReference.trim() : "");
        p.setPaymentStatus(paymentStatus != null ? paymentStatus.trim() : "UNPAID");
        return dao.update(p);
    }

    @Override
    public boolean saveViolations(int topPermitId, java.util.List<String> violationCodes) {
        return dao.saveViolations(topPermitId, violationCodes);
    }

    @Override
    public boolean deleteViolations(int topPermitId) {
        return dao.deleteViolations(topPermitId);
    }

    @Override
    public boolean delete(int id) {
        return dao.delete(id);
    }

    @Override
    public java.util.List<Object[]> listViolationTypes() {
        return dao.listViolationTypes();
    }

    @Override
    public java.util.List<Object[]> listViolations(int topPermitId) {
        return dao.listViolations(topPermitId);
    }
}

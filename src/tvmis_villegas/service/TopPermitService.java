package tvmis_villegas.service;

import java.sql.Timestamp;
import java.util.List;
import tvmis_villegas.model.TopPermit;

public interface TopPermitService {
    boolean save(String permitNumber, String lastName, String firstName, String middleName,
                 String address, String licenseType, String licenseNumber, String licenseOther,
                 String plateNo, String fileNo, String makeAndType, String engineNo,
                 String chassisNo, String registeredOwner, String ownerAddress,
                 String placeApprehension, java.sql.Date apprehensionDate,
                 java.sql.Time apprehensionTime, String confiscatedItems,
                 String redemptionOffice, String notesRemarks, String officerName,
                 String depIdNo, String unitStation, String paymentReference,
                 String paymentStatus, int createdBy);
    TopPermit findById(int id);
    TopPermit findByPermitNumber(String permitNumber);
    List<TopPermit> findAll();
    List<TopPermit> search(String keyword);
    boolean update(int id, String permitNumber, String lastName, String firstName,
                   String middleName, String address, String licenseType, String licenseNumber,
                   String licenseOther, String plateNo, String fileNo, String makeAndType,
                   String engineNo, String chassisNo, String registeredOwner,
                   String ownerAddress, String placeApprehension,
                   java.sql.Date apprehensionDate, java.sql.Time apprehensionTime,
                   String confiscatedItems, String redemptionOffice, String notesRemarks,
                   String officerName, String depIdNo, String unitStation,
                   String paymentReference, String paymentStatus);
    boolean saveViolations(int topPermitId, java.util.List<String> violationCodes);
    boolean deleteViolations(int topPermitId);
    boolean delete(int id);
    java.util.List<Object[]> listViolationTypes();
    java.util.List<Object[]> listViolations(int topPermitId);
}

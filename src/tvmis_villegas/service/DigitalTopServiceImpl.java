package tvmis_villegas.service;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Time;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.List;
import tvmis_villegas.dao.DigitalTopDao;
import tvmis_villegas.dao.TopPermitDao;
import tvmis_villegas.dao.VehicleDao;
import tvmis_villegas.dao.ViolationDao;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.dao.ViolatorDao;
import tvmis_villegas.db.DatabaseConnection;
import tvmis_villegas.model.DigitalTop;
import tvmis_villegas.model.Session;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.model.Violation;
import tvmis_villegas.model.Violator;
import tvmis_villegas.util.ErrorReporter;
import tvmis_villegas.util.PDFGenerator;

public class DigitalTopServiceImpl implements DigitalTopService {

    private final DigitalTopDao digitalTopDao;
    private final TopPermitDao topPermitDao;
    private final ViolationDao violationDao;
    private final ViolatorDao violatorDao;
    private final VehicleDao vehicleDao;
    private final ActivityLogService auditService;

    public DigitalTopServiceImpl(DigitalTopDao digitalTopDao, TopPermitDao topPermitDao,
                                 ViolationDao violationDao, ViolatorDao violatorDao,
                                 VehicleDao vehicleDao, ActivityLogService auditService) {
        this.digitalTopDao = digitalTopDao;
        this.topPermitDao = topPermitDao;
        this.violationDao = violationDao;
        this.violatorDao = violatorDao;
        this.vehicleDao = vehicleDao;
        this.auditService = auditService;
    }

    @Override
    public DigitalTop findByApprehensionId(int apprehensionId) {
        return digitalTopDao.findByApprehensionId(apprehensionId);
    }

    @Override
    public DigitalTop findByTopNumber(String topNumber) {
        return digitalTopDao.findByTopNumber(topNumber);
    }

    @Override
    public List<DigitalTop> findAll() {
        return digitalTopDao.findAll();
    }

    @Override
    public String previewNextTopNumber() {
        return digitalTopDao.generateNextTopNumber();
    }

    @Override
    public ViolationSummary loadApprehensionDetails(int apprehensionId) {
        List<ViolationSummary> all = violationDao.searchWithDetails(String.valueOf(apprehensionId));
        for (ViolationSummary s : all) {
            if (s.violationId == apprehensionId) return s;
        }
        return null;
    }

    @Override
    public DigitalTop generateAndSave(int apprehensionId) {
        AuthorizationService.requireApprehensionPrivilege("Digital T.O.P. generation");

        DigitalTop existing = digitalTopDao.findByApprehensionId(apprehensionId);
        if (existing != null) {
            throw new IllegalStateException("Apprehension #" + apprehensionId
                + " already holds T.O.P. " + existing.getTopNumber() + ". Duplicate original T.O.P. is not allowed.");
        }

        ViolationSummary details = loadApprehensionDetails(apprehensionId);
        Violation v = violationDao.findById(apprehensionId);
        if (details == null || v == null) {
            throw new IllegalArgumentException("Apprehension record #" + apprehensionId + " was not found.");
        }

        Violator violator = violatorDao.findById(v.getViolatorId());
        Vehicle vehicle = v.getVehicleId() != null ? vehicleDao.findById(v.getVehicleId()) : null;

        String topRef = digitalTopDao.generateNextTopNumber();
        Timestamp now = new Timestamp(System.currentTimeMillis());
        int personnelId = Session.getInstance().isLoggedIn() ? Session.getInstance().getPersonnelId() : v.getPersonnelId();

        String officeName = (details.officeBranch != null && !details.officeBranch.isEmpty())
            ? details.officeBranch : Session.getInstance().getOfficeName();
        String officerName = (details.officerName != null && !details.officerName.isEmpty())
            ? details.officerName : Session.getInstance().getFullName();

        // Split full name into last/first for top_permits schema
        String fullName = violator != null ? violator.getFullName() : "Unknown";
        String firstName = fullName;
        String lastName = fullName;
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length > 1) {
            lastName = parts[parts.length - 1];
            firstName = String.join(" ", java.util.Arrays.copyOf(parts, parts.length - 1));
        }

        TopPermit permit = new TopPermit();
        permit.setPermitNumber(topRef);
        permit.setLastName(lastName);
        permit.setFirstName(firstName);
        permit.setMiddleName("");
        permit.setAddress(violator != null ? violator.getAddress() : "");
        permit.setLicenseType("Professional / Non-Prof");
        permit.setLicenseNumber(violator != null ? violator.getLicenseNumber() : "");
        permit.setPlateNo(vehicle != null ? vehicle.getPlateNumber() : "");
        permit.setFileNo(vehicle != null ? vehicle.getMvFileNo() : "");
        permit.setMakeAndType(vehicle != null ? (vehicle.getBrand() + " " + vehicle.getModel()).trim() : "");
        permit.setEngineNo(vehicle != null ? vehicle.getEngineNo() : "");
        permit.setChassisNo(vehicle != null ? vehicle.getChassisNo() : "");
        permit.setRegisteredOwner(fullName);
        permit.setOwnerAddress(violator != null ? violator.getAddress() : "");
        permit.setPlaceApprehension(v.getViolationLocation());
        Date appDate = v.getViolationDate() != null ? new Date(v.getViolationDate().getTime()) : new Date(now.getTime());
        Time appTime = v.getViolationDate() != null ? new Time(v.getViolationDate().getTime()) : new Time(now.getTime());
        permit.setApprehensionDate(appDate);
        permit.setApprehensionTime(appTime);
        permit.setConfiscatedItems("Driver's License");
        permit.setRedemptionOffice(officeName);
        permit.setNotesRemarks(v.getDescription());
        permit.setOfficerName(officerName);
        permit.setDepIdNo("LTO-" + (v.getPersonnelId() > 0 ? v.getPersonnelId() : personnelId));
        permit.setUnitStation(officeName);
        permit.setPaymentStatus("UNPAID");
        permit.setCreatedBy(personnelId);

        DigitalTop top = new DigitalTop();
        top.setApprehensionId(apprehensionId);
        top.setTopNumber(topRef);
        top.setViolatorId(v.getViolatorId());
        top.setVehicleId(v.getVehicleId());
        top.setIssuingOffice(officeName);
        top.setGenerationDate(now);
        top.setGeneratedBy(personnelId);
        top.setTopStatus("ISSUED");

        if (!digitalTopDao.saveWithPermit(top, permit, details.violationCode, details.typeDescription)) {
            throw new IllegalStateException("Failed to save Digital T.O.P. to MySQL database.");
        }

        auditService.log(personnelId, "TOP_GENERATE", "top_records", top.getTopId(), null,
            "Generated T.O.P. " + topRef + " for apprehension #" + apprehensionId);

        return top;
    }

    @Override
    public boolean verifyExternalSettlement(int apprehensionId, String officialReceiptNo) {
        AuthorizationService.requireApprehensionPrivilege("External O.R. verification");
        if (officialReceiptNo == null || officialReceiptNo.trim().isEmpty()) {
            return false;
        }
        DigitalTop top = digitalTopDao.findByApprehensionId(apprehensionId);
        if (top == null) return false;
        String cleanOr = officialReceiptNo.trim().toUpperCase();
        int personnelId = Session.getInstance().isLoggedIn() ? Session.getInstance().getPersonnelId() : 1;

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO settlement_verifications (top_permit_id, verified_by, verified_at, verification_remarks) "
                    + "SELECT tp.top_permit_id, ?, NOW(), ? FROM top_permits tp WHERE tp.permit_number = ? "
                    + "ON DUPLICATE KEY UPDATE verified_by = VALUES(verified_by), verified_at = NOW(), verification_remarks = VALUES(verification_remarks)")) {
                    ps.setInt(1, personnelId);
                    ps.setString(2, "External O.R. verified: " + cleanOr);
                    ps.setString(3, top.getTopNumber());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE top_permits SET payment_reference = ?, payment_status = 'PAID', settlement_status = 'SETTLED', "
                    + "settlement_verified_at = NOW(), settlement_verified_by = ? WHERE permit_number = ?")) {
                    ps.setString(1, cleanOr);
                    ps.setInt(2, personnelId);
                    ps.setString(3, top.getTopNumber());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE top_records SET top_status = 'SETTLED' WHERE violation_id = ?")) {
                    ps.setInt(1, apprehensionId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE violations SET payment_status = 'PAID', record_status = 'SETTLED' WHERE violation_id = ?")) {
                    ps.setInt(1, apprehensionId);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
            auditService.log(personnelId, "SETTLEMENT_VERIFY", "top_records", top.getTopId(), null,
                "Verified external O.R. " + cleanOr + " for T.O.P. " + top.getTopNumber());
            return true;
        } catch (Exception ex) {
            ErrorReporter.unexpected("Service", ex);
            return false;
        }
    }

    @Override
    public boolean deleteTopRecord(int topPermitId) {
        AuthorizationService.requireAdministrator("delete T.O.P. record", "top_permits", topPermitId);
        TopPermit tp = topPermitDao.findById(topPermitId);
        boolean ok = topPermitDao.delete(topPermitId);
        if (ok && Session.getInstance().isLoggedIn()) {
            auditService.log(Session.getInstance().getPersonnelId(), "DELETE_TOP", "top_permits", topPermitId,
                tp != null ? tp.getPermitNumber() : null, "Deleted T.O.P. record");
        }
        return ok;
    }

    @Override
    public void exportTopPdf(int apprehensionId, File destination) throws IOException {
        ViolationSummary details = loadApprehensionDetails(apprehensionId);
        Violation v = violationDao.findById(apprehensionId);
        if (details == null || v == null) {
            throw new IOException("Apprehension record #" + apprehensionId + " not found.");
        }
        Violator violator = violatorDao.findById(v.getViolatorId());
        Vehicle vehicle = v.getVehicleId() != null ? vehicleDao.findById(v.getVehicleId()) : null;
        DigitalTop top = digitalTopDao.findByApprehensionId(apprehensionId);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm a");
        String topNumber = top != null ? top.getTopNumber() : "DRAFT PREVIEW";
        String dateIssued = (top != null && top.getGenerationDate() != null) ? sdf.format(top.getGenerationDate()) : "Not Yet Issued";
        String status = top != null ? top.getTopStatus() : "DRAFT";

        PDFGenerator.exportTopPdf(
            destination,
            topNumber,
            dateIssued,
            status,
            violator != null ? String.valueOf(violator.getViolatorId()) : "-",
            violator != null ? violator.getFullName() : details.violatorName,
            violator != null ? violator.getLicenseNumber() : details.licenseNumber,
            violator != null ? violator.getAddress() : details.violatorAddress,
            vehicle != null ? String.valueOf(vehicle.getVehicleId()) : "-",
            vehicle != null ? vehicle.getPlateNumber() : "N/A",
            vehicle != null ? vehicle.getVehicleType() : "N/A",
            vehicle != null ? (vehicle.getBrand() + " " + vehicle.getModel()).trim() : "N/A",
            vehicle != null ? (vehicle.getBodyType() + " / " + vehicle.getColor() + " / " + vehicle.getYearModel()) : "-",
            vehicle != null ? vehicle.getEngineNo() : "-",
            vehicle != null ? vehicle.getChassisNo() : "-",
            vehicle != null ? vehicle.getMvFileNo() : "-",
            vehicle != null ? (vehicle.getFuelType() + " / " + vehicle.getClassification()) : "-",
            String.valueOf(apprehensionId),
            (details.violationCode != null ? details.violationCode + " - " : "") + details.typeDescription,
            offenseLabel(details.offenseNumber),
            String.format("PHP %.2f", details.fineAmount),
            details.violationDate != null ? sdf.format(details.violationDate) : "-",
            details.location,
            details.officerName != null ? details.officerName : Session.getInstance().getFullName(),
            String.valueOf(details.personnelId),
            details.officerPosition != null ? details.officerPosition : Session.getInstance().getPosition(),
            Session.getInstance().getEmployeeNumber(),
            details.officeBranch != null ? details.officeBranch : Session.getInstance().getOfficeName(),
            details.remarks != null ? details.remarks : "-"
        );

        if (top != null) {
            digitalTopDao.updateDocumentPath(top.getTopId(), destination.getAbsolutePath());
        }
    }

    private String offenseLabel(int n) {
        if (n <= 1) return "1st Offense";
        if (n == 2) return "2nd Offense";
        return "3rd Offense";
    }
}

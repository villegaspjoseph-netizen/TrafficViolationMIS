package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.DigitalTop;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.util.ErrorReporter;

public class DigitalTopDaoImpl extends GenericDao<DigitalTop, Integer> implements DigitalTopDao {

    @Override
    public List<DigitalTop> findAll() {
        List<DigitalTop> list = new ArrayList<>();
        String sql = "SELECT * FROM top_records ORDER BY top_record_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public DigitalTop findById(Integer id) {
        String sql = "SELECT * FROM top_records WHERE top_record_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public DigitalTop findByApprehensionId(int apprehensionId) {
        String sql = "SELECT * FROM top_records WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, apprehensionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public DigitalTop findByTopNumber(String topNumber) {
        String sql = "SELECT * FROM top_records WHERE top_reference = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, topNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public String generateNextTopNumber() {
        int year = LocalDate.now().getYear();
        String prefix = "TVMIS-" + year + "-";
        int maxSeq = 0;
        String sql = "SELECT top_reference FROM top_records WHERE top_reference LIKE ? "
                   + "UNION SELECT permit_number FROM top_permits WHERE permit_number LIKE ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            ps.setString(2, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ref = rs.getString(1);
                    if (ref != null && ref.startsWith(prefix)) {
                        try {
                            int n = Integer.parseInt(ref.substring(prefix.length()).trim());
                            if (n > maxSeq) maxSeq = n;
                        } catch (NumberFormatException ignored) {}
                    }
                }
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return prefix + String.format("%06d", maxSeq + 1);
    }

    @Override
    public boolean save(DigitalTop top) {
        String sql = "INSERT INTO top_records (top_reference, top_permit_id, violation_id, violator_id, "
                   + "vehicle_id, issuing_office, date_issued, generated_by, document_path, top_status, sample_flag) "
                   + "VALUES (?,?,?,?,?,?,?,?,?,?,0)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, top.getTopNumber());
            if (top.getTopPermitId() != null) ps.setInt(2, top.getTopPermitId());
            else ps.setNull(2, java.sql.Types.INTEGER);
            ps.setInt(3, top.getApprehensionId());
            ps.setInt(4, top.getViolatorId());
            if (top.getVehicleId() != null && top.getVehicleId() > 0) ps.setInt(5, top.getVehicleId());
            else ps.setNull(5, java.sql.Types.INTEGER);
            ps.setString(6, top.getIssuingOffice());
            ps.setTimestamp(7, top.getGenerationDate() != null ? top.getGenerationDate() : new Timestamp(System.currentTimeMillis()));
            ps.setInt(8, top.getGeneratedBy());
            ps.setString(9, top.getDocumentPath());
            ps.setString(10, top.getTopStatus() != null ? top.getTopStatus() : "ISSUED");
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) top.setTopId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean saveWithPermit(DigitalTop top, TopPermit permit, String violationCode, String violationDesc) {
        Connection conn = null;
        try {
            conn = conn();
            conn.setAutoCommit(false);

            // Prevent duplicate original T.O.P. per apprehension
            try (PreparedStatement chk = conn.prepareStatement(
                    "SELECT top_record_id FROM top_records WHERE violation_id = ?")) {
                chk.setInt(1, top.getApprehensionId());
                try (ResultSet rs = chk.executeQuery()) {
                    if (rs.next()) {
                        conn.rollback();
                        return false;
                    }
                }
            }

            // 1. Insert top_permits
            String permitSql = "INSERT INTO top_permits (permit_number, last_name, first_name, middle_name, address, "
                + "license_type, license_number, license_other, plate_no, file_no, make_and_type, engine_no, "
                + "chassis_no, registered_owner, owner_address, place_apprehension, apprehension_date, "
                + "apprehension_time, confiscated_items, redemption_office, notes_remarks, "
                + "officer_name, dep_id_no, unit_station, payment_reference, payment_status, settlement_status, created_by) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
            int permitId = -1;
            try (PreparedStatement ps = conn.prepareStatement(permitSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, permit.getPermitNumber());
                ps.setString(2, permit.getLastName());
                ps.setString(3, permit.getFirstName());
                ps.setString(4, permit.getMiddleName());
                ps.setString(5, permit.getAddress());
                ps.setString(6, permit.getLicenseType());
                ps.setString(7, permit.getLicenseNumber());
                ps.setString(8, permit.getLicenseOther());
                ps.setString(9, permit.getPlateNo());
                ps.setString(10, permit.getFileNo());
                ps.setString(11, permit.getMakeAndType());
                ps.setString(12, permit.getEngineNo());
                ps.setString(13, permit.getChassisNo());
                ps.setString(14, permit.getRegisteredOwner());
                ps.setString(15, permit.getOwnerAddress());
                ps.setString(16, permit.getPlaceApprehension());
                ps.setDate(17, permit.getApprehensionDate());
                ps.setTime(18, permit.getApprehensionTime());
                ps.setString(19, permit.getConfiscatedItems());
                ps.setString(20, permit.getRedemptionOffice());
                ps.setString(21, permit.getNotesRemarks());
                ps.setString(22, permit.getOfficerName());
                ps.setString(23, permit.getDepIdNo());
                ps.setString(24, permit.getUnitStation());
                ps.setString(25, permit.getPaymentReference());
                ps.setString(26, permit.getPaymentStatus() != null ? permit.getPaymentStatus() : "UNPAID");
                ps.setString(27, "ISSUED");
                ps.setInt(28, permit.getCreatedBy() != null ? permit.getCreatedBy() : top.getGeneratedBy());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) permitId = keys.getInt(1);
                }
            }
            if (permitId <= 0) {
                conn.rollback();
                return false;
            }
            permit.setTopPermitId(permitId);
            top.setTopPermitId(permitId);

            // 2. Insert top_violations link
            try (PreparedStatement pv = conn.prepareStatement(
                    "INSERT INTO top_violations (top_permit_id, violation_id, violation_code, violation_desc) VALUES (?,?,?,?)")) {
                pv.setInt(1, permitId);
                pv.setInt(2, top.getApprehensionId());
                pv.setString(3, violationCode != null ? violationCode : "");
                pv.setString(4, violationDesc != null ? violationDesc : "");
                pv.executeUpdate();
            }

            // 3. Insert top_records
            String recSql = "INSERT INTO top_records (top_reference, top_permit_id, violation_id, violator_id, "
                + "vehicle_id, issuing_office, date_issued, generated_by, document_path, top_status, sample_flag) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,0)";
            try (PreparedStatement pr = conn.prepareStatement(recSql, Statement.RETURN_GENERATED_KEYS)) {
                pr.setString(1, top.getTopNumber());
                pr.setInt(2, permitId);
                pr.setInt(3, top.getApprehensionId());
                pr.setInt(4, top.getViolatorId());
                if (top.getVehicleId() != null && top.getVehicleId() > 0) pr.setInt(5, top.getVehicleId());
                else pr.setNull(5, java.sql.Types.INTEGER);
                pr.setString(6, top.getIssuingOffice());
                pr.setTimestamp(7, top.getGenerationDate() != null ? top.getGenerationDate() : new Timestamp(System.currentTimeMillis()));
                pr.setInt(8, top.getGeneratedBy());
                pr.setString(9, top.getDocumentPath());
                pr.setString(10, top.getTopStatus() != null ? top.getTopStatus() : "ISSUED");
                pr.executeUpdate();
                try (ResultSet keys = pr.getGeneratedKeys()) {
                    if (keys.next()) top.setTopId(keys.getInt(1));
                }
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
            ErrorReporter.sql("DAO", e);
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    @Override
    public boolean update(DigitalTop top) {
        String sql = "UPDATE top_records SET document_path=?, top_status=? WHERE top_record_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, top.getDocumentPath());
            ps.setString(2, top.getTopStatus());
            ps.setInt(3, top.getTopId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean updateStatusByApprehension(int apprehensionId, String newStatus) {
        String sql = "UPDATE top_records SET top_status = ? WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, apprehensionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean updateDocumentPath(int topId, String documentPath) {
        String sql = "UPDATE top_records SET document_path = ? WHERE top_record_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, documentPath);
            ps.setInt(2, topId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM top_records WHERE top_record_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    private DigitalTop map(ResultSet rs) throws SQLException {
        DigitalTop d = new DigitalTop();
        d.setTopId(rs.getInt("top_record_id"));
        d.setTopNumber(rs.getString("top_reference"));
        int tpId = rs.getInt("top_permit_id");
        d.setTopPermitId(rs.wasNull() ? null : tpId);
        d.setApprehensionId(rs.getInt("violation_id"));
        d.setViolatorId(rs.getInt("violator_id"));
        int vehId = rs.getInt("vehicle_id");
        d.setVehicleId(rs.wasNull() ? null : vehId);
        d.setIssuingOffice(rs.getString("issuing_office"));
        d.setGenerationDate(rs.getTimestamp("date_issued"));
        d.setGeneratedBy(rs.getInt("generated_by"));
        d.setDocumentPath(rs.getString("document_path"));
        d.setTopStatus(rs.getString("top_status"));
        return d;
    }
}

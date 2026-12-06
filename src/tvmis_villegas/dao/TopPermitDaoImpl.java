package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.TopPermit;
import tvmis_villegas.util.ErrorReporter;

public class TopPermitDaoImpl extends GenericDao<TopPermit, Integer> implements TopPermitDao {

    @Override
    public List<TopPermit> findAll() {
        List<TopPermit> list = new ArrayList<>();
        String sql = "SELECT * FROM top_permits ORDER BY created_at DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public TopPermit findById(Integer id) {
        String sql = "SELECT * FROM top_permits WHERE top_permit_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public TopPermit findByPermitNumber(String permitNumber) {
        String sql = "SELECT * FROM top_permits WHERE permit_number = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, permitNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public List<TopPermit> search(String keyword) {
        List<TopPermit> list = new ArrayList<>();
        String sql = "SELECT * FROM top_permits WHERE permit_number LIKE ? OR last_name LIKE ? "
            + "OR first_name LIKE ? OR plate_no LIKE ? OR license_number LIKE ? ORDER BY created_at DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            String like = "%" + (keyword == null ? "" : keyword.trim()) + "%";
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            ps.setString(5, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public boolean save(TopPermit permit) {
        String sql = "INSERT INTO top_permits (permit_number, last_name, first_name, middle_name, address, "
            + "license_type, license_number, license_other, plate_no, file_no, make_and_type, engine_no, "
            + "chassis_no, registered_owner, owner_address, place_apprehension, apprehension_date, "
            + "apprehension_time, confiscated_items, redemption_office, notes_remarks, "
            + "officer_name, dep_id_no, unit_station, payment_reference, payment_status, settlement_status, created_by) "
            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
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
            ps.setString(26, permit.getPaymentStatus());
            ps.setString(27, "ISSUED");
            ps.setInt(28, permit.getCreatedBy() != null ? permit.getCreatedBy() : 1);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) permit.setTopPermitId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean update(TopPermit permit) {
        String sql = "UPDATE top_permits SET permit_number=?, last_name=?, first_name=?, middle_name=?, address=?, "
            + "license_type=?, license_number=?, license_other=?, plate_no=?, file_no=?, make_and_type=?, "
            + "engine_no=?, chassis_no=?, registered_owner=?, owner_address=?, place_apprehension=?, "
            + "apprehension_date=?, apprehension_time=?, confiscated_items=?, redemption_office=?, "
            + "notes_remarks=?, officer_name=?, dep_id_no=?, unit_station=?, payment_reference=?, "
            + "payment_status=? WHERE top_permit_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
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
            ps.setString(26, permit.getPaymentStatus());
            ps.setInt(27, permit.getTopPermitId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        Connection conn = null;
        try {
            conn = conn();
            conn.setAutoCommit(false);
            try (PreparedStatement p1 = conn.prepareStatement("DELETE FROM top_records WHERE top_permit_id = ?")) {
                p1.setInt(1, id);
                p1.executeUpdate();
            }
            try (PreparedStatement p2 = conn.prepareStatement("DELETE FROM top_violations WHERE top_permit_id = ?")) {
                p2.setInt(1, id);
                p2.executeUpdate();
            }
            int rows;
            try (PreparedStatement p3 = conn.prepareStatement("DELETE FROM top_permits WHERE top_permit_id = ?")) {
                p3.setInt(1, id);
                rows = p3.executeUpdate();
            }
            conn.commit();
            return rows > 0;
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
    public boolean saveViolations(int topPermitId, List<String> violationCodes) {
        if (violationCodes == null || violationCodes.isEmpty()) {
            return true;
        }
        String sql = "INSERT INTO top_violations (top_permit_id, violation_code, violation_desc) VALUES (?, ?, ?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String code : violationCodes) {
                ps.setInt(1, topPermitId);
                ps.setString(2, code);
                ps.setString(3, code);
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            for (int r : results) {
                if (r == Statement.EXECUTE_FAILED) return false;
            }
            return true;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean deleteViolations(int topPermitId) {
        String sql = "DELETE FROM top_violations WHERE top_permit_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, topPermitId);
            return ps.executeUpdate() >= 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public List<Object[]> listViolationTypes() {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT violation_code, description, fine_amount FROM violation_types "
            + "WHERE is_active = 1 ORDER BY violation_code";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{rs.getString(1), rs.getString(2), rs.getBigDecimal(3)});
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    /**
     * Returns [violationId, violationDescription, fineAmount, violationCode]
     * joined via top_records + violations + violation_types (or top_violations fallback).
     */
    @Override
    public List<Object[]> listViolations(int topPermitId) {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT v.violation_id, vt.description, v.fine_amount, vt.violation_code "
            + "FROM top_records tr "
            + "JOIN top_permits tp ON tp.permit_number = tr.top_reference "
            + "JOIN violations v ON v.violation_id = tr.violation_id "
            + "JOIN violation_types vt ON vt.violation_type_id = v.violation_type_id "
            + "WHERE tp.top_permit_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, topPermitId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Object[]{rs.getInt(1), rs.getString(2), rs.getBigDecimal(3), rs.getString(4)});
                }
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    private TopPermit map(ResultSet rs) throws SQLException {
        TopPermit p = new TopPermit();
        p.setTopPermitId(rs.getInt("top_permit_id"));
        p.setPermitNumber(rs.getString("permit_number"));
        p.setLastName(rs.getString("last_name"));
        p.setFirstName(rs.getString("first_name"));
        p.setMiddleName(rs.getString("middle_name"));
        p.setAddress(rs.getString("address"));
        p.setLicenseType(rs.getString("license_type"));
        p.setLicenseNumber(rs.getString("license_number"));
        p.setLicenseOther(rs.getString("license_other"));
        p.setPlateNo(rs.getString("plate_no"));
        p.setFileNo(rs.getString("file_no"));
        p.setMakeAndType(rs.getString("make_and_type"));
        p.setEngineNo(rs.getString("engine_no"));
        p.setChassisNo(rs.getString("chassis_no"));
        p.setRegisteredOwner(rs.getString("registered_owner"));
        p.setOwnerAddress(rs.getString("owner_address"));
        p.setPlaceApprehension(rs.getString("place_apprehension"));
        p.setApprehensionDate(rs.getDate("apprehension_date"));
        p.setApprehensionTime(rs.getTime("apprehension_time"));
        p.setConfiscatedItems(rs.getString("confiscated_items"));
        p.setRedemptionOffice(rs.getString("redemption_office"));
        p.setNotesRemarks(rs.getString("notes_remarks"));
        p.setOfficerName(rs.getString("officer_name"));
        p.setDepIdNo(rs.getString("dep_id_no"));
        p.setUnitStation(rs.getString("unit_station"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        p.setCreatedBy(rs.getInt("created_by"));
        p.setPaymentReference(rs.getString("payment_reference"));
        p.setPaymentStatus(rs.getString("payment_status"));
        return p;
    }
}

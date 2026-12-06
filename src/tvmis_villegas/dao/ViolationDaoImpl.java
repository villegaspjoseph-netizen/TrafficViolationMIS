package tvmis_villegas.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.Violation;
import tvmis_villegas.util.ErrorReporter;

public class ViolationDaoImpl extends GenericDao<Violation, Integer> implements ViolationDao {

    @Override
    public List<Violation> findAll() {
        List<Violation> list = new ArrayList<>();
        String sql = "SELECT * FROM violations ORDER BY violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public Violation findById(Integer id) {
        String sql = "SELECT * FROM violations WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public List<Violation> findUnpaid() {
        List<Violation> list = new ArrayList<>();
        String sql = "SELECT * FROM violations WHERE record_status = 'ACTIVE' AND payment_status = 'UNPAID' ORDER BY violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public List<Violation> search(String keyword) {
        List<Violation> list = new ArrayList<>();
        String sql = "SELECT v.* FROM violations v JOIN violators vi ON v.violator_id = vi.violator_id "
            + "WHERE v.violation_id = ? OR vi.full_name LIKE ? OR vi.license_number LIKE ? ORDER BY v.violation_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            try { ps.setInt(1, Integer.parseInt(keyword)); } catch (NumberFormatException e) { ps.setInt(1, -1); }
            ps.setString(2, "%" + keyword + "%");
            ps.setString(3, "%" + keyword + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public int countPriorViolations(int violatorId, int violationTypeId) {
        int periodMonths = 12;
        String periodSql = "SELECT COALESCE(repeat_period_months, 12) FROM violation_fines WHERE violation_type_id = ? AND is_active = 1 LIMIT 1";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(periodSql)) {
            ps.setInt(1, violationTypeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) periodMonths = Math.max(1, rs.getInt(1));
            }
        } catch (SQLException ignored) {}

        String sql = "SELECT COUNT(*) FROM violations "
            + "WHERE violator_id = ? AND violation_type_id = ? "
            + "AND COALESCE(record_status, 'ACTIVE') <> 'CANCELLED' "
            + "AND violation_date >= DATE_SUB(NOW(), INTERVAL ? MONTH)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violatorId);
            ps.setInt(2, violationTypeId);
            ps.setInt(3, periodMonths);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return 0;
    }

    @Override
    public Double getApplicableFine(int violationTypeId, int offenseNumber) {
        String sql = "SELECT COALESCE("
            + "CASE WHEN ? <= 1 THEN vf.first_offense_fine "
            + "     WHEN ? = 2 THEN vf.second_offense_fine "
            + "     ELSE vf.third_offense_fine END, vf.fixed_fine, vt.fine_amount) "
            + "FROM violation_types vt "
            + "LEFT JOIN violation_fines vf ON vf.violation_type_id = vt.violation_type_id "
            + "  AND vf.is_active = 1 AND vf.effective_date <= CURDATE() "
            + "WHERE vt.violation_type_id = ? LIMIT 1";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, offenseNumber);
            ps.setInt(2, offenseNumber);
            ps.setInt(3, violationTypeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal bd = rs.getBigDecimal(1);
                    return bd != null ? bd.doubleValue() : null;
                }
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public String getFineLegalReference(int violationTypeId) {
        String sql = "SELECT COALESCE(vf.legal_reference, vt.legal_reference, 'LTO Region XI Schedule') "
            + "FROM violation_types vt LEFT JOIN violation_fines vf ON vf.violation_type_id = vt.violation_type_id "
            + "WHERE vt.violation_type_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationTypeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return "LTO Region XI Schedule";
    }

    private static final String BASE_DETAILS_SELECT =
        "SELECT v.violation_id, vi.violator_id, vi.full_name, vi.license_number, vi.address AS violator_address, "
        + "ve.vehicle_id, ve.plate_number, ve.vehicle_type, CONCAT(COALESCE(ve.brand,''), ' ', COALESCE(ve.model,'')) AS make_model, "
        + "vt.violation_code, vt.description AS type_description, "
        + "COALESCE(NULLIF(v.offense_number, 0), 1) AS offense_number, "
        + "v.fine_amount, v.violation_date, v.violation_location, v.description AS remarks, "
        + "v.payment_status, COALESCE(v.record_status, 'ACTIVE') AS record_status, "
        + "v.personnel_id, p.full_name AS officer_name, p.position AS officer_position, "
        + "COALESCE(v.office_branch, o.office_name, p.office_branch, 'LTO Region XI') AS office_branch, "
        + "tr.top_reference "
        + "FROM violations v "
        + "JOIN violators vi ON v.violator_id = vi.violator_id "
        + "LEFT JOIN vehicles ve ON v.vehicle_id = ve.vehicle_id "
        + "JOIN violation_types vt ON v.violation_type_id = vt.violation_type_id "
        + "LEFT JOIN personnel p ON v.personnel_id = p.personnel_id "
        + "LEFT JOIN lto_offices o ON v.office_id = o.office_id "
        + "LEFT JOIN top_records tr ON tr.violation_id = v.violation_id ";

    @Override
    public List<ViolationSummary> findAllWithDetails() {
        return filterWithDetails(null, null, null, null, null, null, null);
    }

    @Override
    public List<ViolationSummary> searchWithDetails(String keyword) {
        return filterWithDetails(keyword, null, null, null, null, null, null);
    }

    @Override
    public List<ViolationSummary> filterWithDetails(String keyword, Timestamp fromDate, Timestamp toDate,
                                                    String violationTypeDesc, String officeName,
                                                    Integer personnelId, String status) {
        List<ViolationSummary> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(BASE_DETAILS_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            sql.append(" AND (vi.full_name LIKE ? OR vi.license_number LIKE ? OR ve.plate_number LIKE ? "
                + "OR vt.description LIKE ? OR v.violation_location LIKE ? OR tr.top_reference LIKE ? OR v.violation_id = ?) ");
            String like = "%" + kw + "%";
            params.add(like); params.add(like); params.add(like);
            params.add(like); params.add(like); params.add(like);
            int idVal = -1;
            try { idVal = Integer.parseInt(kw); } catch (NumberFormatException ignored) {}
            params.add(idVal);
        }
        if (fromDate != null) {
            sql.append(" AND v.violation_date >= ? ");
            params.add(fromDate);
        }
        if (toDate != null) {
            sql.append(" AND v.violation_date <= ? ");
            params.add(toDate);
        }
        if (violationTypeDesc != null && !violationTypeDesc.isEmpty() && !"All".equalsIgnoreCase(violationTypeDesc)) {
            sql.append(" AND vt.description = ? ");
            params.add(violationTypeDesc);
        }
        if (officeName != null && !officeName.isEmpty() && !"All".equalsIgnoreCase(officeName)) {
            sql.append(" AND COALESCE(v.office_branch, o.office_name, p.office_branch, 'LTO Region XI') = ? ");
            params.add(officeName);
        }
        if (personnelId != null && personnelId > 0) {
            sql.append(" AND v.personnel_id = ? ");
            params.add(personnelId);
        }
        if (status != null && !status.isEmpty() && !"All".equalsIgnoreCase(status)) {
            sql.append(" AND COALESCE(v.record_status, 'ACTIVE') = ? ");
            params.add(status.toUpperCase());
        }
        sql.append(" ORDER BY v.violation_id DESC ");

        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapSummary(rs));
                }
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    private ViolationSummary mapSummary(ResultSet rs) throws SQLException {
        int vehicleId = rs.getInt("vehicle_id");
        if (rs.wasNull()) vehicleId = -1;
        ViolationSummary s = new ViolationSummary(
            rs.getInt("violation_id"),
            rs.getInt("violator_id"),
            rs.getString("full_name"),
            rs.getString("license_number"),
            vehicleId,
            rs.getString("plate_number"),
            rs.getString("vehicle_type"),
            rs.getString("type_description"),
            rs.getInt("offense_number"),
            rs.getDouble("fine_amount"),
            rs.getTimestamp("violation_date"),
            rs.getString("violation_location"),
            rs.getString("payment_status")
        );
        s.violatorAddress = rs.getString("violator_address");
        s.vehicleMakeModel = rs.getString("make_model") != null ? rs.getString("make_model").trim() : "";
        s.violationCode = rs.getString("violation_code");
        s.recordStatus = rs.getString("record_status");
        s.personnelId = rs.getInt("personnel_id");
        s.officerName = rs.getString("officer_name");
        s.officerPosition = rs.getString("officer_position");
        s.officeBranch = rs.getString("office_branch");
        s.topNumber = rs.getString("top_reference");
        s.remarks = rs.getString("remarks");
        return s;
    }

    @Override
    public boolean save(Violation violation) {
        String sql = "INSERT INTO violations (violator_id, vehicle_id, personnel_id, violation_type_id, "
            + "office_id, offense_number, violation_date, violation_location, description, fine_amount, "
            + "payment_status, record_status, office_branch, district) "
            + "VALUES (?,?,?,?,?,?,?,?,?,?,'UNPAID',?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, violation.getViolatorId());
            if (violation.getVehicleId() != null) ps.setInt(2, violation.getVehicleId());
            else ps.setNull(2, java.sql.Types.INTEGER);
            ps.setInt(3, violation.getPersonnelId());
            ps.setInt(4, violation.getViolationTypeId());
            if (violation.getOfficeId() != null && violation.getOfficeId() > 0) ps.setInt(5, violation.getOfficeId());
            else ps.setNull(5, java.sql.Types.INTEGER);
            ps.setInt(6, Math.max(1, violation.getOffenseNumber()));
            ps.setTimestamp(7, violation.getViolationDate() != null
                ? violation.getViolationDate() : Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(8, violation.getViolationLocation());
            ps.setString(9, violation.getDescription());
            ps.setDouble(10, violation.getFineAmount());
            ps.setString(11, violation.getRecordStatus() != null ? violation.getRecordStatus() : "ACTIVE");
            ps.setString(12, violation.getOfficeBranch());
            ps.setString(13, violation.getDistrict());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) violation.setViolationId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean update(Violation violation) {
        String sql = "UPDATE violations SET violator_id=?, vehicle_id=?, personnel_id=?, violation_type_id=?, "
            + "offense_number=?, violation_date=?, violation_location=?, description=?, fine_amount=? WHERE violation_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violation.getViolatorId());
            if (violation.getVehicleId() != null) ps.setInt(2, violation.getVehicleId());
            else ps.setNull(2, java.sql.Types.INTEGER);
            ps.setInt(3, violation.getPersonnelId());
            ps.setInt(4, violation.getViolationTypeId());
            ps.setInt(5, Math.max(1, violation.getOffenseNumber()));
            ps.setTimestamp(6, violation.getViolationDate());
            ps.setString(7, violation.getViolationLocation());
            ps.setString(8, violation.getDescription());
            ps.setDouble(9, violation.getFineAmount());
            ps.setInt(10, violation.getViolationId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean hasLinkedTopOrArchive(int violationId) {
        String sql = "SELECT (SELECT COUNT(*) FROM top_records WHERE violation_id = ?) + "
                   + "(SELECT COUNT(*) FROM archives WHERE violation_id = ?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationId);
            ps.setInt(2, violationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return true;
    }

    @Override
    public boolean delete(Integer id) {
        if (hasLinkedTopOrArchive(id)) {
            return false;
        }
        String sql = "DELETE FROM violations WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean setPaymentStatus(int violationId, String status) {
        String recStatus = "PAID".equalsIgnoreCase(status) ? "SETTLED" : "ACTIVE";
        if ("ARCHIVED".equalsIgnoreCase(status)) {
            return setArchivedStatus(violationId, "ARCHIVED");
        }
        String sql = "UPDATE violations SET payment_status = ?, record_status = ? WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, recStatus);
            ps.setInt(3, violationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean isPaid(int violationId) {
        String sql = "SELECT payment_status, record_status FROM violations WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return "PAID".equalsIgnoreCase(rs.getString("payment_status"))
                        || "SETTLED".equalsIgnoreCase(rs.getString("record_status"));
                }
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return false;
    }

    @Override
    public boolean setArchivedStatus(int violationId, String status) {
        String sql = "UPDATE violations SET record_status = ? WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, violationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public int getArchivedViolationsCount() {
        String sql = "SELECT COUNT(*) FROM violations WHERE record_status = 'ARCHIVED'";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return 0;
    }

    @Override
    public void logActivity(int personnelId, String action, String tableName, int recordId,
                            String oldValues, String newValues) {
        String sql = "INSERT INTO activity_logs (personnel_id, action, table_name, record_id, old_values, new_values) "
            + "VALUES (?,?,?,?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personnelId);
            ps.setString(2, action);
            ps.setString(3, tableName);
            ps.setInt(4, recordId);
            ps.setString(5, oldValues);
            ps.setString(6, newValues);
            ps.executeUpdate();
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
    }

    private Violation map(ResultSet rs) throws SQLException {
        Violation v = new Violation();
        v.setViolationId(rs.getInt("violation_id"));
        v.setViolatorId(rs.getInt("violator_id"));
        Integer vid = rs.getInt("vehicle_id");
        v.setVehicleId(rs.wasNull() ? null : vid);
        v.setPersonnelId(rs.getInt("personnel_id"));
        v.setViolationTypeId(rs.getInt("violation_type_id"));
        try {
            int oid = rs.getInt("office_id");
            v.setOfficeId(rs.wasNull() ? null : oid);
            v.setOffenseNumber(rs.getInt("offense_number"));
            v.setRecordStatus(rs.getString("record_status"));
        } catch (SQLException ignored) {}
        v.setViolationDate(rs.getTimestamp("violation_date"));
        v.setViolationLocation(rs.getString("violation_location"));
        v.setDescription(rs.getString("description"));
        v.setFineAmount(rs.getDouble("fine_amount"));
        v.setPaymentStatus(rs.getString("payment_status"));
        v.setOfficeBranch(rs.getString("office_branch"));
        v.setDistrict(rs.getString("district"));
        return v;
    }
}

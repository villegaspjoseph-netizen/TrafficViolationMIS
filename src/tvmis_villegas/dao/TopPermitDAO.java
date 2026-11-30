package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.TopPermit;

public class TopPermitDAO extends BaseDAO {

    public boolean create(TopPermit p) {
        String sql = "INSERT INTO top_permits (permit_number, last_name, first_name, middle_name, address, " +
                     "license_type, license_number, license_other, plate_no, file_no, make_and_type, engine_no, " +
                     "chassis_no, registered_owner, owner_address, place_apprehension, apprehension_date, " +
                     "apprehension_time, confiscated_items, redemption_office, notes_remarks, " +
                     "officer_name, dep_id_no, unit_station, created_by) " +
                     "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getPermitNumber());
            ps.setString(2, p.getLastName());
            ps.setString(3, p.getFirstName());
            ps.setString(4, p.getMiddleName());
            ps.setString(5, p.getAddress());
            ps.setString(6, p.getLicenseType());
            ps.setString(7, p.getLicenseNumber());
            ps.setString(8, p.getLicenseOther());
            ps.setString(9, p.getPlateNo());
            ps.setString(10, p.getFileNo());
            ps.setString(11, p.getMakeAndType());
            ps.setString(12, p.getEngineNo());
            ps.setString(13, p.getChassisNo());
            ps.setString(14, p.getRegisteredOwner());
            ps.setString(15, p.getOwnerAddress());
            ps.setString(16, p.getPlaceApprehension());
            ps.setDate(17, p.getApprehensionDate());
            ps.setTime(18, p.getApprehensionTime());
            ps.setString(19, p.getConfiscatedItems());
            ps.setString(20, p.getRedemptionOffice());
            ps.setString(21, p.getNotesRemarks());
            ps.setString(22, p.getOfficerName());
            ps.setString(23, p.getDepIdNo());
            ps.setString(24, p.getUnitStation());
            ps.setInt(25, p.getCreatedBy());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) p.setTopPermitId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public List<TopPermit> listAll() {
        List<TopPermit> list = new ArrayList<>();
        String sql = "SELECT * FROM top_permits ORDER BY created_at DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public TopPermit findById(int id) {
        String sql = "SELECT * FROM top_permits WHERE top_permit_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public TopPermit findByPermitNumber(String permitNumber) {
        String sql = "SELECT * FROM top_permits WHERE permit_number = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, permitNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<TopPermit> search(String keyword) {
        List<TopPermit> list = new ArrayList<>();
        String sql = "SELECT * FROM top_permits WHERE permit_number LIKE ? OR last_name LIKE ? " +
                     "OR first_name LIKE ? OR plate_no LIKE ? ORDER BY created_at DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            ps.setString(2, "%" + keyword + "%");
            ps.setString(3, "%" + keyword + "%");
            ps.setString(4, "%" + keyword + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public boolean update(TopPermit p) {
        String sql = "UPDATE top_permits SET permit_number=?, last_name=?, first_name=?, middle_name=?, address=?, " +
                     "license_type=?, license_number=?, license_other=?, plate_no=?, file_no=?, make_and_type=?, " +
                     "engine_no=?, chassis_no=?, registered_owner=?, owner_address=?, place_apprehension=?, " +
                     "apprehension_date=?, apprehension_time=?, confiscated_items=?, redemption_office=?, " +
                     "notes_remarks=?, officer_name=?, dep_id_no=?, unit_station=? WHERE top_permit_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getPermitNumber());
            ps.setString(2, p.getLastName());
            ps.setString(3, p.getFirstName());
            ps.setString(4, p.getMiddleName());
            ps.setString(5, p.getAddress());
            ps.setString(6, p.getLicenseType());
            ps.setString(7, p.getLicenseNumber());
            ps.setString(8, p.getLicenseOther());
            ps.setString(9, p.getPlateNo());
            ps.setString(10, p.getFileNo());
            ps.setString(11, p.getMakeAndType());
            ps.setString(12, p.getEngineNo());
            ps.setString(13, p.getChassisNo());
            ps.setString(14, p.getRegisteredOwner());
            ps.setString(15, p.getOwnerAddress());
            ps.setString(16, p.getPlaceApprehension());
            ps.setDate(17, p.getApprehensionDate());
            ps.setTime(18, p.getApprehensionTime());
            ps.setString(19, p.getConfiscatedItems());
            ps.setString(20, p.getRedemptionOffice());
            ps.setString(21, p.getNotesRemarks());
            ps.setString(22, p.getOfficerName());
            ps.setString(23, p.getDepIdNo());
            ps.setString(24, p.getUnitStation());
            ps.setInt(25, p.getTopPermitId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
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
        return p;
    }
}

package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.Vehicle;
import tvmis_villegas.util.ErrorReporter;

public class VehicleDaoImpl extends GenericDao<Vehicle, Integer> implements VehicleDao {

    @Override
    public List<Vehicle> findAll() {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT * FROM vehicles ORDER BY vehicle_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public Vehicle findById(Integer id) {
        String sql = "SELECT * FROM vehicles WHERE vehicle_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public Vehicle findByPlate(String plateNumber) {
        String sql = "SELECT * FROM vehicles WHERE plate_number = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, plateNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public List<Vehicle> findByViolator(int violatorId) {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT * FROM vehicles WHERE violator_id = ? ORDER BY vehicle_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violatorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public List<Vehicle> search(String keyword) {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT * FROM vehicles WHERE plate_number LIKE ? OR vehicle_type LIKE ? OR brand LIKE ? OR model LIKE ? ORDER BY vehicle_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            String like = "%" + (keyword == null ? "" : keyword.trim()) + "%";
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public boolean save(Vehicle vehicle) {
        String sql = "INSERT INTO vehicles (violator_id, plate_number, vehicle_type, brand, model, color, body_type, year_model, engine_no, chassis_no, mv_file_no, fuel_type, classification, is_active) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,1)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, vehicle.getViolatorId());
            ps.setString(2, vehicle.getPlateNumber());
            ps.setString(3, vehicle.getVehicleType());
            ps.setString(4, vehicle.getBrand());
            ps.setString(5, vehicle.getModel());
            ps.setString(6, vehicle.getColor());
            ps.setString(7, vehicle.getBodyType());
            ps.setString(8, vehicle.getYearModel());
            ps.setString(9, vehicle.getEngineNo());
            ps.setString(10, vehicle.getChassisNo());
            ps.setString(11, vehicle.getMvFileNo());
            ps.setString(12, vehicle.getFuelType());
            ps.setString(13, vehicle.getClassification());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) vehicle.setVehicleId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean update(Vehicle vehicle) {
        String sql = "UPDATE vehicles SET violator_id=?, plate_number=?, vehicle_type=?, brand=?, model=?, color=?, body_type=?, year_model=?, engine_no=?, chassis_no=?, mv_file_no=?, fuel_type=?, classification=?, is_active=? WHERE vehicle_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vehicle.getViolatorId());
            ps.setString(2, vehicle.getPlateNumber());
            ps.setString(3, vehicle.getVehicleType());
            ps.setString(4, vehicle.getBrand());
            ps.setString(5, vehicle.getModel());
            ps.setString(6, vehicle.getColor());
            ps.setString(7, vehicle.getBodyType());
            ps.setString(8, vehicle.getYearModel());
            ps.setString(9, vehicle.getEngineNo());
            ps.setString(10, vehicle.getChassisNo());
            ps.setString(11, vehicle.getMvFileNo());
            ps.setString(12, vehicle.getFuelType());
            ps.setString(13, vehicle.getClassification());
            ps.setBoolean(14, vehicle.isActive());
            ps.setInt(15, vehicle.getVehicleId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        return deleteHardIfEligible(id);
    }

    @Override
    public boolean hasRelatedViolations(int id) {
        String sql = "SELECT (SELECT COUNT(*) FROM violations WHERE vehicle_id = ?) + " +
                     "(SELECT COUNT(*) FROM top_records WHERE vehicle_id = ?)";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return true;
    }

    @Override
    public boolean deleteHardIfEligible(int id) {
        if (hasRelatedViolations(id)) return false;
        String sql = "DELETE FROM vehicles WHERE vehicle_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean deactivate(int id) {
        String sql = "UPDATE vehicles SET is_active=0 WHERE vehicle_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean plateExists(String plateNumber, int excludeId) {
        String sql = excludeId > 0
            ? "SELECT COUNT(*) FROM vehicles WHERE plate_number = ? AND vehicle_id <> ?"
            : "SELECT COUNT(*) FROM vehicles WHERE plate_number = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, plateNumber);
            if (excludeId > 0) ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return false;
    }

    private Vehicle map(ResultSet rs) throws SQLException {
        Vehicle v = new Vehicle();
        v.setVehicleId(rs.getInt("vehicle_id"));
        v.setViolatorId(rs.getInt("violator_id"));
        v.setPlateNumber(rs.getString("plate_number"));
        v.setVehicleType(rs.getString("vehicle_type"));
        v.setBrand(rs.getString("brand"));
        v.setModel(rs.getString("model"));
        v.setColor(rs.getString("color"));
        v.setBodyType(rs.getString("body_type"));
        v.setYearModel(rs.getString("year_model"));
        v.setEngineNo(rs.getString("engine_no"));
        v.setChassisNo(rs.getString("chassis_no"));
        v.setMvFileNo(rs.getString("mv_file_no"));
        v.setFuelType(rs.getString("fuel_type"));
        v.setClassification(rs.getString("classification"));
        v.setActive(rs.getInt("is_active") == 1);
        return v;
    }
}

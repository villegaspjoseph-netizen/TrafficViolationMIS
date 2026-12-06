package tvmis_villegas.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.model.Payment;

import tvmis_villegas.util.ErrorReporter;
public class PaymentDaoImpl extends GenericDao<Payment, Integer> implements PaymentDao {

    @Override
    public List<Payment> findAll() {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT * FROM payments ORDER BY payment_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return list;
    }

    @Override
    public Payment findById(Integer id) {
        String sql = "SELECT * FROM payments WHERE payment_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public Payment findByViolation(int violationId) {
        String sql = "SELECT * FROM payments WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return null;
    }

    @Override
    public boolean save(Payment payment) {
        String sql = "INSERT INTO payments (violation_id, payment_date, amount_paid, payment_method, "
            + "receipt_number, payment_status) VALUES (?,?,?,?,?,?)";
        try (Connection conn = conn();
             PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, payment.getViolationId());
            ps.setTimestamp(2, payment.getPaymentDate());
            ps.setDouble(3, payment.getAmountPaid());
            ps.setString(4, payment.getPaymentMethod());
            ps.setString(5, payment.getReceiptNumber());
            ps.setString(6, payment.getPaymentStatus());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) payment.setPaymentId(keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean update(Payment payment) {
        String sql = "UPDATE payments SET amount_paid=?, payment_method=?, receipt_number=?, "
            + "payment_status=? WHERE payment_id=?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, payment.getAmountPaid());
            ps.setString(2, payment.getPaymentMethod());
            ps.setString(3, payment.getReceiptNumber());
            ps.setString(4, payment.getPaymentStatus());
            ps.setInt(5, payment.getPaymentId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM payments WHERE payment_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); return false; }
    }

    @Override
    public int unpaidCount() {
        return countByStatus("UNPAID");
    }

    @Override
    public int paidCount() {
        return countByStatus("PAID");
    }

    @Override
    public double totalCollected() {
        String sql = "SELECT COALESCE(SUM(amount_paid),0) FROM payments";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return 0;
    }

    @Override
    public boolean processPayment(int violationId, double amountPaid, String paymentMethod,
                                  String receiptNumber) {
        Connection conn = null;
        try {
            conn = conn();
            conn.setAutoCommit(false);

            // Only unpaid violations can be settled.
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT payment_status FROM violations WHERE violation_id = ?")) {
                ps.setInt(1, violationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || "PAID".equals(rs.getString(1))) {
                        conn.rollback();
                        return false;
                    }
                }
            }

            String sql = "INSERT INTO payments (violation_id, payment_date, amount_paid, payment_method, "
                + "receipt_number, payment_status) VALUES (?,?,?,?,?,'PAID')";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, violationId);
                ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                ps.setDouble(3, amountPaid);
                ps.setString(4, paymentMethod);
                ps.setString(5, receiptNumber);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE violations SET payment_status = 'PAID' WHERE violation_id = ?")) {
                ps.setInt(1, violationId);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            try { if (conn != null) conn.rollback(); } catch (SQLException ignored) { }
            ErrorReporter.sql("DAO", e);
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) { }
            }
        }
    }

    private int countByStatus(String status) {
        String sql = "SELECT COUNT(*) FROM violations WHERE payment_status = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) { ErrorReporter.sql("DAO", e); }
        return 0;
    }

    private Payment map(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setPaymentId(rs.getInt("payment_id"));
        p.setViolationId(rs.getInt("violation_id"));
        p.setPaymentDate(rs.getTimestamp("payment_date"));
        p.setAmountPaid(rs.getDouble("amount_paid"));
        p.setPaymentMethod(rs.getString("payment_method"));
        p.setReceiptNumber(rs.getString("receipt_number"));
        p.setPaymentStatus(rs.getString("payment_status"));
        return p;
    }
}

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

public class PaymentDAO extends BaseDAO {

    public List<Payment> listAll() {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT * FROM payments ORDER BY payment_id DESC";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public Payment findById(int id) {
        String sql = "SELECT * FROM payments WHERE payment_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public Payment findByViolation(int violationId) {
        String sql = "SELECT * FROM payments WHERE violation_id = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, violationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public int unpaidCount() {
        return countByStatus("UNPAID");
    }

    public int paidCount() {
        return countByStatus("PAID");
    }

    public double totalCollected() {
        String sql = "SELECT COALESCE(SUM(amount_paid),0) FROM payments";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0.0;
    }

    private int countByStatus(String status) {
        String sql = "SELECT COUNT(*) FROM violations WHERE payment_status = ?";
        try (Connection conn = conn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    /**
     * Process a payment inside a single transaction: insert the payment row and
     * update the violation status to PAID atomically. Prevents double payment.
     */
    public boolean processPayment(int violationId, double amountPaid, String paymentMethod, String receiptNumber) {
        Connection conn = null;
        try {
            conn = conn();
            conn.setAutoCommit(false);

            // Check already paid
            ViolationDAO vdao = new ViolationDAO();
            if (vdao.isPaid(violationId)) {
                conn.rollback();
                return false;
            }

            String paySql = "INSERT INTO payments (violation_id, payment_date, amount_paid, payment_method, receipt_number, payment_status) " +
                            "VALUES (?,?,?,?,?,'PAID')";
            try (PreparedStatement ps = conn.prepareStatement(paySql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, violationId);
                ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                ps.setDouble(3, amountPaid);
                ps.setString(4, paymentMethod);
                ps.setString(5, receiptNumber);
                ps.executeUpdate();
            }

            vdao.setPaymentStatus(violationId, "PAID");

            conn.commit();
            return true;
        } catch (SQLException e) {
            try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
            e.printStackTrace();
            return false;
        } finally {
            try { if (conn != null) conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
        }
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

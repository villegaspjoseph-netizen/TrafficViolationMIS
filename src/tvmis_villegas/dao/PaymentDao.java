package tvmis_villegas.dao;

import java.util.List;
import tvmis_villegas.model.Payment;

public interface PaymentDao {
    List<Payment> findAll();
    Payment findById(Integer id);
    Payment findByViolation(int violationId);
    int unpaidCount();
    int paidCount();
    double totalCollected();
    boolean processPayment(int violationId, double amountPaid, String paymentMethod,
                           String receiptNumber);
}

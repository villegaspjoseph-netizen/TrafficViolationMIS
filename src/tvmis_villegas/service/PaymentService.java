package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.model.Payment;

public interface PaymentService {
    List<Payment> findAll();
    Payment findById(int id);
    Payment findByViolation(int violationId);
    int unpaidCount();
    int paidCount();
    double totalCollected();
    boolean processPayment(int violationId, double amountPaid, String paymentMethod,
                           String receiptNumber);
}

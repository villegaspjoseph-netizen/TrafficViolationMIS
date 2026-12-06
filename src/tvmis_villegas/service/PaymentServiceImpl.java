package tvmis_villegas.service;

import java.util.List;
import tvmis_villegas.dao.PaymentDao;
import tvmis_villegas.model.Payment;

public class PaymentServiceImpl implements PaymentService {

    private final PaymentDao dao;

    public PaymentServiceImpl(PaymentDao dao) { this.dao = dao; }

    @Override public List<Payment> findAll() { return dao.findAll(); }
    @Override public Payment findById(int id) { return dao.findById(id); }
    @Override public Payment findByViolation(int violationId) { return dao.findByViolation(violationId); }
    @Override public int unpaidCount() { return dao.unpaidCount(); }
    @Override public int paidCount() { return dao.paidCount(); }
    @Override public double totalCollected() { return dao.totalCollected(); }

    @Override
    public boolean processPayment(int violationId, double amountPaid, String paymentMethod,
                                  String receiptNumber) {
        if (amountPaid <= 0 || paymentMethod == null || paymentMethod.trim().isEmpty()
            || receiptNumber == null || receiptNumber.trim().isEmpty()) {
            return false;
        }
        return dao.processPayment(violationId, amountPaid,
            paymentMethod.trim(), receiptNumber.trim());
    }
}

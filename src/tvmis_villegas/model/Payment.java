package tvmis_villegas.model;

import java.sql.Timestamp;

public class Payment {
    private int paymentId;
    private int violationId;
    private Timestamp paymentDate;
    private double amountPaid;
    private String paymentMethod;
    private String receiptNumber;
    private String paymentStatus;

    public Payment() {}

    public Payment(int paymentId, int violationId, Timestamp paymentDate, double amountPaid,
            String paymentMethod, String receiptNumber, String paymentStatus) {
        this.paymentId = paymentId;
        this.violationId = violationId;
        this.paymentDate = paymentDate;
        this.amountPaid = amountPaid;
        this.paymentMethod = paymentMethod;
        this.receiptNumber = receiptNumber;
        this.paymentStatus = paymentStatus;
    }

    public int getPaymentId() { return paymentId; }
    public void setPaymentId(int paymentId) { this.paymentId = paymentId; }
    public int getViolationId() { return violationId; }
    public void setViolationId(int violationId) { this.violationId = violationId; }
    public Timestamp getPaymentDate() { return paymentDate; }
    public void setPaymentDate(Timestamp paymentDate) { this.paymentDate = paymentDate; }
    public double getAmountPaid() { return amountPaid; }
    public void setAmountPaid(double amountPaid) { this.amountPaid = amountPaid; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getReceiptNumber() { return receiptNumber; }
    public void setReceiptNumber(String receiptNumber) { this.receiptNumber = receiptNumber; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
}

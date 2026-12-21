package edu.northstar.school.finance;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments", indexes = @Index(name = "idx_payment_receipt", columnList = "receipt_number", unique = true))
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "student_id", nullable = false) private UUID studentId;
    /** Optional invoice this payment settles; paying an invoice updates its status. */
    @Column(name = "invoice_id") private UUID invoiceId;
    @Column(name = "receipt_number", nullable = false, unique = true, length = 32) private String receiptNumber;
    @Column(nullable = false, length = 120) private String description;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 3) private String currency;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private PaymentStatus status;
    /** Reference returned by the payment gateway for online checkouts (null for cash/manual records). */
    @Column(name = "gateway_reference", unique = true, length = 64) private String gatewayReference;
    /** Null while a gateway checkout is PENDING; set when the money is confirmed. */
    @Column(name = "paid_at") private Instant paidAt;

    protected Payment() { }

    public Payment(UUID studentId, UUID invoiceId, String receiptNumber, String description, BigDecimal amount, String currency, PaymentStatus status) {
        this.studentId = studentId; this.invoiceId = invoiceId; this.receiptNumber = receiptNumber;
        this.description = description; this.amount = amount; this.currency = currency; this.status = status;
        this.paidAt = status == PaymentStatus.PAID ? Instant.now() : null;
    }

    /** Marks a gateway payment as confirmed. Idempotent: calling twice is a no-op. */
    public void markPaid(String gatewayReference) {
        if (this.status == PaymentStatus.PAID) return;
        this.status = PaymentStatus.PAID;
        this.gatewayReference = gatewayReference;
        this.paidAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getStudentId() { return studentId; }
    public UUID getInvoiceId() { return invoiceId; }
    public String getReceiptNumber() { return receiptNumber; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public PaymentStatus getStatus() { return status; }
    public String getGatewayReference() { return gatewayReference; }
    public void setGatewayReference(String gatewayReference) { this.gatewayReference = gatewayReference; }
    public Instant getPaidAt() { return paidAt; }

    public enum PaymentStatus { PAID, PENDING, OVERDUE, REFUNDED }
}

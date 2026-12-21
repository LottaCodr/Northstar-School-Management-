package edu.northstar.school.finance;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A charge issued to a student (tuition, transport, materials...).
 * The balance a student owes = sum(issued invoice amounts) − sum(PAID payments).
 */
@Entity
@Table(name = "invoices", indexes = {
        @Index(name = "idx_invoice_number", columnList = "invoice_number", unique = true),
        @Index(name = "idx_invoice_student", columnList = "student_id")
})
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "invoice_number", nullable = false, unique = true, length = 32) private String invoiceNumber;
    @Column(name = "student_id", nullable = false) private UUID studentId;
    @Column(nullable = false, length = 120) private String description;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amount;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amountPaid;
    @Column(nullable = false, length = 3) private String currency;
    @Column(name = "due_date", nullable = false) private LocalDate dueDate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private InvoiceStatus status;
    @Column(name = "issued_at", nullable = false, updatable = false) private Instant issuedAt;

    protected Invoice() { }

    public Invoice(String invoiceNumber, UUID studentId, String description, BigDecimal amount, String currency, LocalDate dueDate) {
        this.invoiceNumber = invoiceNumber; this.studentId = studentId; this.description = description;
        this.amount = amount; this.amountPaid = BigDecimal.ZERO; this.currency = currency;
        this.dueDate = dueDate; this.status = InvoiceStatus.ISSUED; this.issuedAt = Instant.now();
    }

    /** Applies a PAID payment to this invoice and recomputes its status. */
    public void applyPayment(BigDecimal paymentAmount) {
        this.amountPaid = this.amountPaid.add(paymentAmount);
        if (this.amountPaid.compareTo(this.amount) >= 0) {
            this.status = InvoiceStatus.PAID;
        } else if (this.amountPaid.signum() > 0) {
            this.status = InvoiceStatus.PARTIALLY_PAID;
        }
    }

    public UUID getId() { return id; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public UUID getStudentId() { return studentId; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public String getCurrency() { return currency; }
    public LocalDate getDueDate() { return dueDate; }
    public InvoiceStatus getStatus() { return status; }
    public Instant getIssuedAt() { return issuedAt; }

    public enum InvoiceStatus { ISSUED, PARTIALLY_PAID, PAID, CANCELLED }
}

package edu.northstar.school.finance.gateway;

import edu.northstar.school.audit.AuditService;
import edu.northstar.school.finance.*;
import edu.northstar.school.guardian.Guardian;
import edu.northstar.school.guardian.GuardianRepository;
import edu.northstar.school.security.AppUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

/**
 * Online-payment flow: start a gateway checkout for an invoice, then reconcile the
 * gateway's webhook callback. Completion is idempotent on the gateway reference, so
 * duplicate webhook deliveries are safe.
 */
@Service
public class GatewayPaymentService {
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final GuardianRepository guardians;
    private final PaymentGateway gateway;
    private final AuditService audit;

    public GatewayPaymentService(InvoiceRepository invoices, PaymentRepository payments,
                                 GuardianRepository guardians, PaymentGateway gateway, AuditService audit) {
        this.invoices = invoices; this.payments = payments; this.guardians = guardians;
        this.gateway = gateway; this.audit = audit;
    }

    public record CheckoutResponse(String reference, String redirectUrl, BigDecimal amount, String currency, String gateway) { }

    /** Starts a checkout. FINANCE/ADMIN may charge any invoice; PARENT only their own child's. */
    @Transactional
    public CheckoutResponse checkout(java.util.UUID invoiceId, String username, AppUser.UserRole role) {
        Invoice invoice = invoices.findById(invoiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"));
        if (invoice.getStatus() == Invoice.InvoiceStatus.PAID || invoice.getStatus() == Invoice.InvoiceStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice is " + invoice.getStatus().name().toLowerCase());
        }
        if (role == AppUser.UserRole.PARENT) {
            Guardian guardian = guardians.findByUsername(username)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No guardian profile is linked to this account"));
            if (!guardian.getStudentIds().contains(invoice.getStudentId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This invoice does not belong to your account");
            }
        }
        // Idempotent: reuse an open checkout for the same invoice instead of stacking pending payments.
        var existing = payments.findFirstByInvoiceIdAndStatus(invoiceId, Payment.PaymentStatus.PENDING);
        if (existing.isPresent()) {
            Payment open = existing.get();
            return new CheckoutResponse(open.getGatewayReference(), gateway.initiate(invoice).redirectUrl(),
                    open.getAmount(), open.getCurrency(), gateway.name());
        }
        PaymentGateway.CheckoutSession session = gateway.initiate(invoice);
        BigDecimal balance = invoice.getAmount().subtract(invoice.getAmountPaid());
        Payment pending = new Payment(invoice.getStudentId(), invoice.getId(), "GW-" + session.reference(),
                invoice.getDescription(), balance, invoice.getCurrency(), Payment.PaymentStatus.PENDING);
        pending.setGatewayReference(session.reference());
        payments.save(pending);
        audit.record("CREATE", "payment_checkout", session.reference(),
                "gateway=" + gateway.name() + " invoice=" + invoice.getInvoiceNumber() + " amount=" + balance);
        return new CheckoutResponse(session.reference(), session.redirectUrl(), balance, invoice.getCurrency(), gateway.name());
    }

    /** Reconciles a confirmed gateway payment. Safe to call repeatedly (idempotent). */
    @Transactional
    public Payment complete(String reference) {
        Payment payment = payments.findByGatewayReference(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown payment reference"));
        if (payment.getStatus() == Payment.PaymentStatus.PAID) {
            return payment; // duplicate webhook delivery — already reconciled
        }
        payment.markPaid(reference);
        if (payment.getInvoiceId() != null) {
            Invoice invoice = invoices.findById(payment.getInvoiceId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment references an unknown invoice"));
            invoice.applyPayment(payment.getAmount());
            invoices.save(invoice);
        }
        Payment saved = payments.save(payment);
        audit.record("UPDATE", "payment", saved.getId().toString(),
                "gateway payment confirmed ref=" + reference + " receipt=" + saved.getReceiptNumber());
        return saved;
    }
}

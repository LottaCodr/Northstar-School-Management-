package edu.northstar.school.finance;

import edu.northstar.school.audit.AuditService;
import edu.northstar.school.shared.ConflictException;
import edu.northstar.school.shared.NotFoundException;
import edu.northstar.school.student.Student;
import edu.northstar.school.student.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class FinanceService {
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final StudentRepository students;
    private final AuditService audit;

    public FinanceService(InvoiceRepository invoices, PaymentRepository payments, StudentRepository students, AuditService audit) {
        this.invoices = invoices; this.payments = payments; this.students = students; this.audit = audit;
    }

    // ---------- Invoices ----------

    public Invoice createInvoice(Invoice invoice) {
        if (invoices.existsByInvoiceNumber(invoice.getInvoiceNumber())) {
            throw new ConflictException("Invoice number already exists");
        }
        if (!students.existsById(invoice.getStudentId())) throw new NotFoundException("Student not found");
        Invoice saved = invoices.save(invoice);
        audit.record("CREATE", "Invoice", saved.getId().toString(),
                "Invoice " + saved.getInvoiceNumber() + " issued for " + saved.getAmount() + " " + saved.getCurrency());
        return saved;
    }

    @Transactional(readOnly = true)
    public Page<Invoice> listInvoices(int page, int size) {
        return invoices.findAllByOrderByIssuedAtDesc(PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size))));
    }

    @Transactional(readOnly = true)
    public StudentBalance balanceFor(UUID studentId) {
        Student student = students.findById(studentId).orElseThrow(() -> new NotFoundException("Student not found"));
        return new StudentBalance(studentId, student.getFirstName() + " " + student.getLastName(),
                invoices.outstandingForStudent(studentId), payments.totalPaidByStudent(studentId));
    }

    public record StudentBalance(UUID studentId, String studentName, BigDecimal outstanding, BigDecimal totalPaid) { }

    // ---------- Payments ----------

    public PaymentResponse recordPayment(Payment payment) {
        if (payments.existsByReceiptNumber(payment.getReceiptNumber())) {
            throw new ConflictException("Receipt number already exists");
        }
        Student student = students.findById(payment.getStudentId()).orElseThrow(() -> new NotFoundException("Student not found"));
        if (payment.getInvoiceId() != null) {
            Invoice invoice = invoices.findById(payment.getInvoiceId()).orElseThrow(() -> new NotFoundException("Invoice not found"));
            if (!invoice.getStudentId().equals(payment.getStudentId())) {
                throw new IllegalArgumentException("Payment student does not match the invoice student");
            }
            if (payment.getStatus() == Payment.PaymentStatus.PAID) {
                invoice.applyPayment(payment.getAmount());
            }
        }
        Payment saved = payments.save(payment);
        audit.record("CREATE", "Payment", saved.getId().toString(),
                "Receipt " + saved.getReceiptNumber() + " for " + saved.getAmount() + " " + saved.getCurrency());
        return new PaymentResponse(saved, student.getFirstName() + " " + student.getLastName());
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> listPayments(int page, int size) {
        Page<Payment> pageResult = payments.findAllByOrderByPaidAtDesc(PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size))));
        // Batch-load student names once (fixes the N+1 per payment).
        Map<UUID, Student> byId = students.findAllById(pageResult.getContent().stream().map(Payment::getStudentId).distinct().toList())
                .stream().collect(Collectors.toMap(Student::getId, Function.identity()));
        return pageResult.map(p -> new PaymentResponse(p, nameOf(byId, p.getStudentId())));
    }

    @Transactional(readOnly = true)
    public List<Payment> paymentsFor(UUID studentId) {
        if (!students.existsById(studentId)) throw new NotFoundException("Student not found");
        return payments.findByStudentIdOrderByPaidAtDesc(studentId);
    }

    private static String nameOf(Map<UUID, Student> byId, UUID studentId) {
        Student s = byId.get(studentId);
        return s == null ? "Unknown student" : s.getFirstName() + " " + s.getLastName();
    }

    public record PaymentResponse(Payment payment, String studentName) { }
}

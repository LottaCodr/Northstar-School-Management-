package edu.northstar.school.finance;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@PreAuthorize("hasAnyRole('FINANCE','ADMIN')")
public class PaymentController {
    private final FinanceService finance;

    public PaymentController(FinanceService finance) { this.finance = finance; }

    public record CreateRequest(@NotNull UUID studentId, UUID invoiceId,
                                @NotBlank @Size(max = 32) String receiptNumber,
                                @NotBlank @Size(max = 120) String description,
                                @NotNull @DecimalMin("0.01") BigDecimal amount,
                                @Pattern(regexp = "[A-Z]{3}") String currency,
                                Payment.PaymentStatus status) { }

    public record PaymentResponse(UUID id, UUID studentId, String studentName, UUID invoiceId, String receiptNumber,
                                  String description, BigDecimal amount, String currency,
                                  Payment.PaymentStatus status, Instant paidAt) {
        static PaymentResponse of(FinanceService.PaymentResponse p) {
            Payment payment = p.payment();
            return new PaymentResponse(payment.getId(), payment.getStudentId(), p.studentName(), payment.getInvoiceId(),
                    payment.getReceiptNumber(), payment.getDescription(), payment.getAmount(), payment.getCurrency(),
                    payment.getStatus(), payment.getPaidAt());
        }
    }

    @GetMapping
    public Page<PaymentResponse> list(@RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "50") int size) {
        return finance.listPayments(page, size).map(PaymentResponse::of);
    }

    @GetMapping("/student/{studentId}")
    public List<Payment> forStudent(@PathVariable UUID studentId) { return finance.paymentsFor(studentId); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse create(@Valid @RequestBody CreateRequest r) {
        Payment payment = new Payment(r.studentId(), r.invoiceId(), r.receiptNumber(), r.description(), r.amount(),
                r.currency() == null ? "NGN" : r.currency(),
                r.status() == null ? Payment.PaymentStatus.PAID : r.status());
        return PaymentResponse.of(finance.recordPayment(payment));
    }
}

package edu.northstar.school.finance;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
@PreAuthorize("hasAnyRole('FINANCE','ADMIN')")
public class InvoiceController {
    private final FinanceService finance;

    public InvoiceController(FinanceService finance) { this.finance = finance; }

    public record CreateRequest(@NotBlank @Size(max = 32) String invoiceNumber,
                                @NotNull UUID studentId,
                                @NotBlank @Size(max = 120) String description,
                                @NotNull @DecimalMin("0.01") BigDecimal amount,
                                @Pattern(regexp = "[A-Z]{3}") String currency,
                                @NotNull LocalDate dueDate) { }

    @GetMapping
    public Page<Invoice> list(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "50") int size) {
        return finance.listInvoices(page, size);
    }

    @GetMapping("/balance/{studentId}")
    public FinanceService.StudentBalance balance(@PathVariable UUID studentId) { return finance.balanceFor(studentId); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Invoice create(@Valid @RequestBody CreateRequest r) {
        return finance.createInvoice(new Invoice(r.invoiceNumber(), r.studentId(), r.description(), r.amount(),
                r.currency() == null ? "NGN" : r.currency(), r.dueDate()));
    }
}

package edu.northstar.school.finance;

import edu.northstar.school.shared.ConflictException;
import edu.northstar.school.shared.NotFoundException;
import edu.northstar.school.student.StudentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentRepository repository; private final StudentRepository students;
    public PaymentController(PaymentRepository repository,StudentRepository students){this.repository=repository;this.students=students;}
    public record CreateRequest(@NotNull UUID studentId,@NotBlank @Size(max=32) String receiptNumber,@NotBlank @Size(max=120) String description,@NotNull @DecimalMin("0.01") BigDecimal amount,@Pattern(regexp="[A-Z]{3}") String currency,Payment.PaymentStatus status){}
    public record PaymentResponse(UUID id,UUID studentId,String studentName,String receiptNumber,String description,BigDecimal amount,String currency,Payment.PaymentStatus status,Instant paidAt){static PaymentResponse of(Payment p,String name){return new PaymentResponse(p.getId(),p.getStudentId(),name,p.getReceiptNumber(),p.getDescription(),p.getAmount(),p.getCurrency(),p.getStatus(),p.getPaidAt());}}
    @GetMapping public List<PaymentResponse> list(){return repository.findTop100ByOrderByPaidAtDesc().stream().map(p->PaymentResponse.of(p,students.findById(p.getStudentId()).map(s->s.getFirstName()+" "+s.getLastName()).orElse("Unknown student"))).toList();}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public PaymentResponse create(@Valid @RequestBody CreateRequest r){var student=students.findById(r.studentId()).orElseThrow(()->new NotFoundException("Student not found"));if(repository.existsByReceiptNumber(r.receiptNumber()))throw new ConflictException("Receipt number already exists");var payment=repository.save(new Payment(r.studentId(),r.receiptNumber(),r.description(),r.amount(),r.currency()==null?"NGN":r.currency(),r.status()==null?Payment.PaymentStatus.PAID:r.status()));return PaymentResponse.of(payment,student.getFirstName()+" "+student.getLastName());}
}

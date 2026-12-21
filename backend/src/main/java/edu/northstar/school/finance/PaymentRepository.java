package edu.northstar.school.finance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    boolean existsByReceiptNumber(String receiptNumber);
    Page<Payment> findAllByOrderByPaidAtDesc(Pageable pageable);
    List<Payment> findByStudentIdOrderByPaidAtDesc(UUID studentId);
    Optional<Payment> findByGatewayReference(String gatewayReference);
    Optional<Payment> findFirstByInvoiceIdAndStatus(UUID invoiceId, Payment.PaymentStatus status);

    /** True sum across ALL payments — replaces the old "latest 100" approximation. */
    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status = edu.northstar.school.finance.Payment$PaymentStatus.PAID")
    BigDecimal totalCollected();

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.studentId = :studentId and p.status = edu.northstar.school.finance.Payment$PaymentStatus.PAID")
    BigDecimal totalPaidByStudent(@Param("studentId") UUID studentId);
}

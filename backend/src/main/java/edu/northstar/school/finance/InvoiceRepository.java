package edu.northstar.school.finance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    boolean existsByInvoiceNumber(String invoiceNumber);
    Page<Invoice> findAllByOrderByIssuedAtDesc(Pageable pageable);
    List<Invoice> findByStudentIdOrderByIssuedAtDesc(UUID studentId);

    @Query("select coalesce(sum(i.amount), 0) from Invoice i where i.status <> edu.northstar.school.finance.Invoice$InvoiceStatus.CANCELLED")
    BigDecimal totalInvoiced();

    @Query("select coalesce(sum(i.amount - i.amountPaid), 0) from Invoice i where i.status = edu.northstar.school.finance.Invoice$InvoiceStatus.ISSUED or i.status = edu.northstar.school.finance.Invoice$InvoiceStatus.PARTIALLY_PAID")
    BigDecimal totalOutstanding();

    @Query("select coalesce(sum(i.amount - i.amountPaid), 0) from Invoice i where i.studentId = :studentId and (i.status = edu.northstar.school.finance.Invoice$InvoiceStatus.ISSUED or i.status = edu.northstar.school.finance.Invoice$InvoiceStatus.PARTIALLY_PAID)")
    BigDecimal outstandingForStudent(@Param("studentId") UUID studentId);
}

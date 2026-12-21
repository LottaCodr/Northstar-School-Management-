package edu.northstar.school.finance;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment,UUID> { List<Payment> findTop100ByOrderByPaidAtDesc(); boolean existsByReceiptNumber(String receiptNumber); }

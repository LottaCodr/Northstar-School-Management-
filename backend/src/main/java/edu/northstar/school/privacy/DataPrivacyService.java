package edu.northstar.school.privacy;

import edu.northstar.school.academics.EnrollmentRepository;
import edu.northstar.school.attendance.AttendanceRepository;
import edu.northstar.school.audit.AuditService;
import edu.northstar.school.finance.InvoiceRepository;
import edu.northstar.school.finance.PaymentRepository;
import edu.northstar.school.gradebook.ScoreRepository;
import edu.northstar.school.guardian.GuardianRepository;
import edu.northstar.school.student.Student;
import edu.northstar.school.student.StudentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * GDPR/FERPA data-rights workflows:
 *  - Right to access/portability: full per-student export (JSON bundle).
 *  - Right to erasure: anonymize student PII while retaining legally-required
 *    financial/attendance history under the opaque student id.
 *  - Retention: purge audit log entries older than the configured retention period.
 * Every operation is itself audit-logged.
 */
@Service
public class DataPrivacyService {
    private final StudentRepository students;
    private final GuardianRepository guardians;
    private final AttendanceRepository attendance;
    private final EnrollmentRepository enrollments;
    private final ScoreRepository scores;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final edu.northstar.school.audit.AuditLogRepository auditLog;
    private final AuditService audit;
    private final int retentionYears;

    public DataPrivacyService(StudentRepository students, GuardianRepository guardians,
                              AttendanceRepository attendance, EnrollmentRepository enrollments,
                              ScoreRepository scores, InvoiceRepository invoices, PaymentRepository payments,
                              edu.northstar.school.audit.AuditLogRepository auditLog, AuditService audit,
                              @Value("${school.privacy.retention-years:5}") int retentionYears) {
        this.students = students; this.guardians = guardians; this.attendance = attendance;
        this.enrollments = enrollments; this.scores = scores; this.invoices = invoices;
        this.payments = payments; this.auditLog = auditLog; this.audit = audit;
        this.retentionYears = retentionYears;
    }

    /** Full data bundle for one student — the "right to inspect and export". */
    @Transactional(readOnly = true)
    public Map<String, Object> exportStudent(UUID studentId) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        Map<String, Object> bundle = new LinkedHashMap<>();
        bundle.put("exportedAt", Instant.now().toString());
        bundle.put("student", student);
        bundle.put("guardians", guardians.findByStudent(studentId).stream()
                .map(g -> Map.of("fullName", g.getFullName(), "relationship", g.getRelationship(),
                        "email", g.getEmail(), "phone", g.getPhone() == null ? "" : g.getPhone()))
                .toList());
        bundle.put("attendance", attendance.findByStudentIdAndDateBetweenOrderByDateDesc(
                studentId, LocalDate.of(2000, 1, 1), LocalDate.now()));
        bundle.put("enrollments", enrollments.findByStudentIdOrderByEnrolledOnDesc(studentId));
        bundle.put("scores", scores.findByStudentId(studentId));
        bundle.put("invoices", invoices.findByStudentIdOrderByIssuedAtDesc(studentId));
        bundle.put("payments", payments.findByStudentIdOrderByPaidAtDesc(studentId));
        audit.record("EXPORT", "student", studentId.toString(), "GDPR data export (" + student.getStudentNumber() + ")");
        return bundle;
    }

    /** Anonymizes a student's PII. Idempotent: erasing twice returns the same state. */
    @Transactional
    public Student eraseStudent(UUID studentId) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        if (student.getErasedAt() == null) {
            student.erase();
            students.save(student);
            audit.record("ERASE", "student", studentId.toString(),
                    "PII anonymized under GDPR erasure request; financial/attendance history retained");
        }
        return student;
    }

    /** Deletes audit entries older than the retention period; the purge itself is audited. */
    @Transactional
    public long purgeAuditLog() {
        Instant cutoff = LocalDate.now(ZoneOffset.UTC).minusYears(retentionYears).atStartOfDay().toInstant(ZoneOffset.UTC);
        long deleted = auditLog.deleteByCreatedAtBefore(cutoff);
        audit.record("PURGE", "audit_log", null, "Retention purge removed " + deleted + " entries older than " + retentionYears + " years");
        return deleted;
    }

    public int getRetentionYears() { return retentionYears; }
}

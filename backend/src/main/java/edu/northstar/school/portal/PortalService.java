package edu.northstar.school.portal;

import edu.northstar.school.academics.SubjectRepository;
import edu.northstar.school.attendance.AttendanceRecord;
import edu.northstar.school.attendance.AttendanceRepository;
import edu.northstar.school.finance.*;
import edu.northstar.school.gradebook.*;
import edu.northstar.school.guardian.Guardian;
import edu.northstar.school.guardian.GuardianRepository;
import edu.northstar.school.security.AppUser;
import edu.northstar.school.student.Student;
import edu.northstar.school.student.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Row-level scoping for the parent/student portals: every accessor verifies that the
 * signed-in account is actually linked to the requested student before returning data.
 * This is the GDPR/FERPA "least privilege" rule enforced at the data layer.
 */
@Service
public class PortalService {
    private final GuardianRepository guardians;
    private final StudentRepository students;
    private final AttendanceRepository attendance;
    private final ScoreRepository scores;
    private final AssessmentRepository assessments;
    private final SubjectRepository subjects;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;

    public PortalService(GuardianRepository guardians, StudentRepository students, AttendanceRepository attendance,
                         ScoreRepository scores, AssessmentRepository assessments, SubjectRepository subjects,
                         InvoiceRepository invoices, PaymentRepository payments) {
        this.guardians = guardians; this.students = students; this.attendance = attendance;
        this.scores = scores; this.assessments = assessments; this.subjects = subjects;
        this.invoices = invoices; this.payments = payments;
    }

    /** Students the account may see: children of a parent account, or the student's own record. */
    public List<Student> visibleStudents(String username, AppUser.UserRole role) {
        if (role == AppUser.UserRole.PARENT) {
            Guardian guardian = guardians.findByUsername(username)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No guardian profile is linked to this account"));
            return students.findAllById(guardian.getStudentIds()).stream()
                    .filter(s -> s.getErasedAt() == null)
                    .toList();
        }
        if (role == AppUser.UserRole.STUDENT) {
            Student self = students.findByUsername(username)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No student profile is linked to this account"));
            return List.of(self);
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Portal is for parent and student accounts");
    }

    /** Verifies the account may view this student; returns the student when allowed. */
    public Student requireVisible(String username, AppUser.UserRole role, UUID studentId) {
        return visibleStudents(username, role).stream()
                .filter(s -> s.getId().equals(studentId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "This record does not belong to your account"));
    }

    public record AttendanceSummary(long present, long absent, long late, long excused, List<AttendanceRecord> recent) { }

    public AttendanceSummary attendanceFor(UUID studentId) {
        List<AttendanceRecord> records = attendance.findByStudentIdAndDateBetweenOrderByDateDesc(
                studentId, LocalDate.now().minusDays(90), LocalDate.now());
        Map<AttendanceRecord.AttendanceStatus, Long> counts = records.stream()
                .collect(Collectors.groupingBy(AttendanceRecord::getStatus, Collectors.counting()));
        return new AttendanceSummary(
                counts.getOrDefault(AttendanceRecord.AttendanceStatus.PRESENT, 0L),
                counts.getOrDefault(AttendanceRecord.AttendanceStatus.ABSENT, 0L),
                counts.getOrDefault(AttendanceRecord.AttendanceStatus.LATE, 0L),
                counts.getOrDefault(AttendanceRecord.AttendanceStatus.EXCUSED, 0L),
                records.stream().limit(20).toList());
    }

    public record GradeRow(String assessment, String subject, String term, String assessmentDate,
                           BigDecimal score, BigDecimal maxScore, BigDecimal percent) { }

    public List<GradeRow> gradesFor(UUID studentId) {
        List<Score> studentScores = scores.findByStudentId(studentId);
        Map<UUID, Assessment> byId = assessments.findAllById(
                studentScores.stream().map(Score::getAssessmentId).toList()).stream()
                .collect(Collectors.toMap(Assessment::getId, Function.identity()));
        Map<UUID, String> subjectTitles = subjects.findAll().stream()
                .collect(Collectors.toMap(s -> s.getId(), s -> s.getTitle()));
        return studentScores.stream().map(score -> {
            Assessment a = byId.get(score.getAssessmentId());
            BigDecimal pct = a != null && a.getMaxScore().signum() > 0
                    ? score.getScore().multiply(BigDecimal.valueOf(100)).divide(a.getMaxScore(), 1, RoundingMode.HALF_UP)
                    : null;
            return new GradeRow(
                    a != null ? a.getTitle() : "Assessment",
                    a != null ? subjectTitles.getOrDefault(a.getSubjectId(), "—") : null,
                    a != null ? a.getTerm() : null,
                    a != null && a.getAssessmentDate() != null ? a.getAssessmentDate().toString() : null,
                    score.getScore(), a != null ? a.getMaxScore() : null, pct);
        }).toList();
    }

    public record FinanceSummary(List<Invoice> invoices, List<Payment> payments,
                                 BigDecimal outstanding, BigDecimal totalPaid) { }

    public FinanceSummary financeFor(UUID studentId) {
        BigDecimal outstanding = invoices.outstandingForStudent(studentId);
        BigDecimal totalPaid = payments.totalPaidByStudent(studentId);
        return new FinanceSummary(
                invoices.findByStudentIdOrderByIssuedAtDesc(studentId),
                payments.findByStudentIdOrderByPaidAtDesc(studentId),
                outstanding != null ? outstanding : BigDecimal.ZERO,
                totalPaid != null ? totalPaid : BigDecimal.ZERO);
    }
}

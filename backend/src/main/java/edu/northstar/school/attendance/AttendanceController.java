package edu.northstar.school.attendance;

import edu.northstar.school.audit.AuditService;
import edu.northstar.school.shared.NotFoundException;
import edu.northstar.school.student.Student;
import edu.northstar.school.student.StudentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/attendance")
public class AttendanceController {
    private final AttendanceRepository repository;
    private final StudentRepository students;
    private final AuditService audit;

    public AttendanceController(AttendanceRepository repository, StudentRepository students, AuditService audit) {
        this.repository = repository; this.students = students; this.audit = audit;
    }

    public record MarkRequest(@NotNull UUID studentId, @NotNull AttendanceRecord.AttendanceStatus status, String note) { }
    public record BulkRegisterRequest(@NotEmpty List<@Valid MarkRequest> entries) { }
    public record Entry(UUID id, UUID studentId, String studentName, String studentNumber, LocalDate date,
                        AttendanceRecord.AttendanceStatus status, Instant markedAt, String note) {
        static Entry of(AttendanceRecord a, Student s) {
            return new Entry(a.getId(), s.getId(), s.getFirstName() + " " + s.getLastName(), s.getStudentNumber(), a.getDate(), a.getStatus(), a.getMarkedAt(), a.getNote());
        }
    }
    public record Summary(LocalDate date, long present, long absent, long late, long excused) { }

    @GetMapping
    public List<Entry> list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate d = requireNotFuture(date == null ? LocalDate.now() : date);
        List<AttendanceRecord> records = repository.findByDateOrderByMarkedAtDesc(d);
        // Batch-load students once instead of one query per record (fixes the N+1).
        Map<UUID, Student> byId = students.findAllById(records.stream().map(AttendanceRecord::getStudentId).distinct().toList())
                .stream().collect(Collectors.toMap(Student::getId, Function.identity()));
        return records.stream().filter(a -> byId.containsKey(a.getStudentId()))
                .map(a -> Entry.of(a, byId.get(a.getStudentId()))).toList();
    }

    @GetMapping("/summary")
    public Summary summary(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate d = date == null ? LocalDate.now() : date;
        return new Summary(d,
                repository.countByDateAndStatus(d, AttendanceRecord.AttendanceStatus.PRESENT),
                repository.countByDateAndStatus(d, AttendanceRecord.AttendanceStatus.ABSENT),
                repository.countByDateAndStatus(d, AttendanceRecord.AttendanceStatus.LATE),
                repository.countByDateAndStatus(d, AttendanceRecord.AttendanceStatus.EXCUSED));
    }

    @GetMapping("/history/{studentId}")
    public List<AttendanceRecord> history(@PathVariable UUID studentId,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (!students.existsById(studentId)) throw new NotFoundException("Student not found");
        return repository.findByStudentIdAndDateBetweenOrderByDateDesc(studentId, from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Entry mark(@Valid @RequestBody MarkRequest r,
                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate d = requireNotFuture(date == null ? LocalDate.now() : date);
        return upsert(r, d);
    }

    /** Class register: teachers submit the whole class in one call. Each (student, day) upserts idempotently. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public List<Entry> register(@Valid @RequestBody BulkRegisterRequest request,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate d = requireNotFuture(date == null ? LocalDate.now() : date);
        List<Entry> saved = request.entries().stream().map(entry -> upsert(entry, d)).toList();
        audit.record("CREATE", "AttendanceRegister", d.toString(), "Register submitted with " + saved.size() + " entries");
        return saved;
    }

    private Entry upsert(MarkRequest r, LocalDate d) {
        Student student = students.findById(r.studentId()).orElseThrow(() -> new NotFoundException("Student not found: " + r.studentId()));
        AttendanceRecord record = repository.findByStudentIdAndDate(r.studentId(), d)
                .map(existing -> { existing.revise(r.status(), r.note()); return existing; })
                .orElseGet(() -> new AttendanceRecord(r.studentId(), d, r.status(), r.note()));
        return Entry.of(repository.save(record), student);
    }

    private static LocalDate requireNotFuture(LocalDate d) {
        if (d.isAfter(LocalDate.now())) throw new IllegalArgumentException("Attendance cannot be marked for a future date");
        return d;
    }
}

package edu.northstar.school.academics;

import edu.northstar.school.audit.AuditService;
import edu.northstar.school.shared.ConflictException;
import edu.northstar.school.shared.NotFoundException;
import edu.northstar.school.student.StudentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/academics")
@Transactional
public class AcademicsController {
    private final AcademicYearRepository years;
    private final SubjectRepository subjects;
    private final SchoolClassRepository classes;
    private final EnrollmentRepository enrollments;
    private final StudentRepository students;
    private final AuditService audit;

    public AcademicsController(AcademicYearRepository years, SubjectRepository subjects, SchoolClassRepository classes,
                               EnrollmentRepository enrollments, StudentRepository students, AuditService audit) {
        this.years = years; this.subjects = subjects; this.classes = classes;
        this.enrollments = enrollments; this.students = students; this.audit = audit;
    }

    // ---------- Academic years ----------

    public record YearRequest(@NotBlank @Size(max = 32) String name,
                              @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                              @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                              boolean current) { }

    @GetMapping("/years")
    @Transactional(readOnly = true)
    public List<AcademicYear> years() { return years.findAll(); }

    @PostMapping("/years")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public AcademicYear createYear(@Valid @RequestBody YearRequest r) {
        if (years.existsByName(r.name())) throw new ConflictException("Academic year already exists");
        if (r.endDate().isBefore(r.startDate())) throw new IllegalArgumentException("End date must be after start date");
        if (r.current()) years.findByCurrentTrue().ifPresent(y -> y.setCurrent(false));
        AcademicYear saved = years.save(new AcademicYear(r.name(), r.startDate(), r.endDate(), r.current()));
        audit.record("CREATE", "AcademicYear", saved.getId().toString(), "Academic year " + saved.getName() + " created");
        return saved;
    }

    // ---------- Subjects ----------

    public record SubjectRequest(@NotBlank @Size(max = 16) String code, @NotBlank @Size(max = 120) String title) { }

    @GetMapping("/subjects")
    @Transactional(readOnly = true)
    public List<Subject> subjects() { return subjects.findAll(); }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Subject createSubject(@Valid @RequestBody SubjectRequest r) {
        if (subjects.existsByCode(r.code())) throw new ConflictException("Subject code already exists");
        Subject saved = subjects.save(new Subject(r.code(), r.title()));
        audit.record("CREATE", "Subject", saved.getId().toString(), "Subject " + saved.getCode() + " created");
        return saved;
    }

    // ---------- Classes ----------

    public record ClassRequest(@NotBlank @Size(max = 64) String name,
                               @NotBlank @Size(max = 32) String gradeLevel,
                               UUID classTeacherId) { }

    @GetMapping("/classes")
    @Transactional(readOnly = true)
    public List<SchoolClass> classes() { return classes.findAll(); }

    @PostMapping("/classes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public SchoolClass createClass(@Valid @RequestBody ClassRequest r) {
        if (classes.existsByName(r.name())) throw new ConflictException("Class name already exists");
        SchoolClass saved = classes.save(new SchoolClass(r.name(), r.gradeLevel(), r.classTeacherId()));
        audit.record("CREATE", "SchoolClass", saved.getId().toString(), "Class " + saved.getName() + " created");
        return saved;
    }

    // ---------- Enrollments ----------

    public record EnrollRequest(@NotNull UUID studentId, @NotNull UUID classId, @NotNull UUID academicYearId) { }

    @GetMapping("/enrollments")
    @Transactional(readOnly = true)
    public List<Enrollment> classRoster(@RequestParam UUID classId, @RequestParam UUID academicYearId) {
        return enrollments.findByClassIdAndAcademicYearIdAndStatus(classId, academicYearId, Enrollment.EnrollmentStatus.ENROLLED);
    }

    @GetMapping("/enrollments/student/{studentId}")
    @Transactional(readOnly = true)
    public List<Enrollment> studentHistory(@PathVariable UUID studentId) {
        if (!students.existsById(studentId)) throw new NotFoundException("Student not found");
        return enrollments.findByStudentIdOrderByEnrolledOnDesc(studentId);
    }

    /** Idempotent: re-enrolling the same student in the same class/year returns the existing enrollment. */
    @PostMapping("/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Enrollment enroll(@Valid @RequestBody EnrollRequest r) {
        if (!students.existsById(r.studentId())) throw new NotFoundException("Student not found");
        if (!classes.existsById(r.classId())) throw new NotFoundException("Class not found");
        if (!years.existsById(r.academicYearId())) throw new NotFoundException("Academic year not found");
        var existing = enrollments.findByStudentIdAndClassIdAndAcademicYearId(r.studentId(), r.classId(), r.academicYearId());
        if (existing.isPresent()) {
            Enrollment e = existing.get();
            if (e.getStatus() != Enrollment.EnrollmentStatus.ENROLLED) e.setStatus(Enrollment.EnrollmentStatus.ENROLLED);
            return e;
        }
        Enrollment saved = enrollments.save(new Enrollment(r.studentId(), r.classId(), r.academicYearId()));
        audit.record("CREATE", "Enrollment", saved.getId().toString(), "Student enrolled in class");
        return saved;
    }
}

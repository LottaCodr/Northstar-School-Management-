package edu.northstar.school.gradebook;

import edu.northstar.school.academics.SchoolClassRepository;
import edu.northstar.school.academics.SubjectRepository;
import edu.northstar.school.audit.AuditService;
import edu.northstar.school.shared.NotFoundException;
import edu.northstar.school.student.StudentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/gradebook")
@Transactional
public class GradebookController {
    private final AssessmentRepository assessments;
    private final ScoreRepository scores;
    private final SchoolClassRepository classes;
    private final SubjectRepository subjects;
    private final StudentRepository students;
    private final AuditService audit;

    public GradebookController(AssessmentRepository assessments, ScoreRepository scores, SchoolClassRepository classes,
                               SubjectRepository subjects, StudentRepository students, AuditService audit) {
        this.assessments = assessments; this.scores = scores; this.classes = classes;
        this.subjects = subjects; this.students = students; this.audit = audit;
    }

    public record AssessmentRequest(@NotNull UUID classId, @NotNull UUID subjectId,
                                    @NotBlank @Size(max = 120) String title,
                                    @NotNull @DecimalMin("1") BigDecimal maxScore,
                                    @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate assessmentDate,
                                    @Size(max = 32) String term) { }

    public record ScoreEntry(@NotNull UUID studentId, @NotNull @DecimalMin("0") BigDecimal score) { }
    public record ScoreSheet(@NotEmpty List<@Valid ScoreEntry> entries) { }

    public record ResultRow(UUID assessmentId, String title, UUID subjectId, String subjectTitle,
                            LocalDate date, BigDecimal score, BigDecimal maxScore, double percent) { }

    @GetMapping("/assessments")
    @Transactional(readOnly = true)
    public List<Assessment> byClass(@RequestParam UUID classId) {
        return assessments.findByClassIdOrderByAssessmentDateDesc(classId);
    }

    @PostMapping("/assessments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Assessment createAssessment(@Valid @RequestBody AssessmentRequest r) {
        if (!classes.existsById(r.classId())) throw new NotFoundException("Class not found");
        if (!subjects.existsById(r.subjectId())) throw new NotFoundException("Subject not found");
        Assessment saved = assessments.save(new Assessment(r.classId(), r.subjectId(), r.title(), r.maxScore(), r.assessmentDate(), r.term()));
        audit.record("CREATE", "Assessment", saved.getId().toString(), "Assessment '" + saved.getTitle() + "' created");
        return saved;
    }

    /** Records or revises scores for an assessment in one call (per-student upsert). */
    @PostMapping("/assessments/{assessmentId}/scores")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public List<Score> recordScores(@PathVariable UUID assessmentId, @Valid @RequestBody ScoreSheet sheet) {
        Assessment assessment = assessments.findById(assessmentId).orElseThrow(() -> new NotFoundException("Assessment not found"));
        List<Score> saved = sheet.entries().stream().map(entry -> {
            if (entry.score().compareTo(assessment.getMaxScore()) > 0) {
                throw new IllegalArgumentException("Score exceeds max score for student " + entry.studentId());
            }
            if (!students.existsById(entry.studentId())) throw new NotFoundException("Student not found: " + entry.studentId());
            return scores.save(scores.findByAssessmentIdAndStudentId(assessmentId, entry.studentId())
                    .map(existing -> { existing.revise(entry.score()); return existing; })
                    .orElseGet(() -> new Score(assessmentId, entry.studentId(), entry.score())));
        }).toList();
        audit.record("CREATE", "ScoreSheet", assessmentId.toString(), saved.size() + " scores recorded");
        return saved;
    }

    /** A student's full results across assessments, with percentages — the report-card foundation. */
    @GetMapping("/students/{studentId}/results")
    @Transactional(readOnly = true)
    public List<ResultRow> studentResults(@PathVariable UUID studentId) {
        if (!students.existsById(studentId)) throw new NotFoundException("Student not found");
        List<Score> rows = scores.findByStudentId(studentId);
        Map<UUID, Assessment> byId = assessments.findAllById(rows.stream().map(Score::getAssessmentId).distinct().toList())
                .stream().collect(Collectors.toMap(Assessment::getId, Function.identity()));
        Map<UUID, String> subjectTitles = subjects.findAllById(byId.values().stream().map(Assessment::getSubjectId).distinct().toList())
                .stream().collect(Collectors.toMap(edu.northstar.school.academics.Subject::getId, edu.northstar.school.academics.Subject::getTitle));
        return rows.stream().filter(s -> byId.containsKey(s.getAssessmentId())).map(s -> {
            Assessment a = byId.get(s.getAssessmentId());
            double percent = a.getMaxScore().signum() == 0 ? 0
                    : s.getScore().multiply(BigDecimal.valueOf(100)).divide(a.getMaxScore(), 1, RoundingMode.HALF_UP).doubleValue();
            return new ResultRow(a.getId(), a.getTitle(), a.getSubjectId(), subjectTitles.getOrDefault(a.getSubjectId(), "—"),
                    a.getAssessmentDate(), s.getScore(), a.getMaxScore(), percent);
        }).toList();
    }
}

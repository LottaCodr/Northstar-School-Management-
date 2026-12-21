package edu.northstar.school.guardian;

import edu.northstar.school.audit.AuditService;
import edu.northstar.school.shared.NotFoundException;
import edu.northstar.school.student.StudentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/guardians")
@Transactional
public class GuardianController {
    private final GuardianRepository repository;
    private final StudentRepository students;
    private final AuditService audit;

    public GuardianController(GuardianRepository repository, StudentRepository students, AuditService audit) {
        this.repository = repository; this.students = students; this.audit = audit;
    }

    public record GuardianRequest(@NotBlank @Size(max = 160) String fullName,
                                  @NotBlank @Size(max = 40) String relationship,
                                  @NotBlank @Email @Size(max = 120) String email,
                                  @Size(max = 40) String phone) { }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Guardian> list(@RequestParam(required = false) String q) {
        return (q == null || q.isBlank()) ? repository.findAll() : repository.findByFullNameContainingIgnoreCase(q);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public Guardian get(@PathVariable UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Guardian not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Guardian create(@Valid @RequestBody GuardianRequest r) {
        Guardian saved = repository.save(new Guardian(r.fullName(), r.relationship(), r.email(), r.phone()));
        audit.record("CREATE", "Guardian", saved.getId().toString(), "Guardian " + saved.getFullName() + " added");
        return saved;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Guardian update(@PathVariable UUID id, @Valid @RequestBody GuardianRequest r) {
        Guardian guardian = repository.findById(id).orElseThrow(() -> new NotFoundException("Guardian not found"));
        guardian.update(r.fullName(), r.relationship(), r.email(), r.phone());
        audit.record("UPDATE", "Guardian", id.toString(), "Guardian updated");
        return guardian;
    }

    /** Replaces the set of students linked to this guardian; unknown student IDs are rejected. */
    @PutMapping("/{id}/students")
    @PreAuthorize("hasRole('ADMIN')")
    public Guardian linkStudents(@PathVariable UUID id, @RequestBody @NotNull Set<UUID> studentIds) {
        Guardian guardian = repository.findById(id).orElseThrow(() -> new NotFoundException("Guardian not found"));
        for (UUID studentId : studentIds) {
            if (!students.existsById(studentId)) throw new NotFoundException("Student not found: " + studentId);
        }
        guardian.getStudentIds().clear();
        guardian.getStudentIds().addAll(new LinkedHashSet<>(studentIds));
        audit.record("UPDATE", "Guardian", id.toString(), "Linked " + studentIds.size() + " student(s)");
        return guardian;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable UUID id) {
        if (!repository.existsById(id)) throw new NotFoundException("Guardian not found");
        repository.deleteById(id);
        audit.record("DELETE", "Guardian", id.toString(), "Guardian record deleted");
    }
}

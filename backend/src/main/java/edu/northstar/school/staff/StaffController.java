package edu.northstar.school.staff;

import edu.northstar.school.audit.AuditService;
import edu.northstar.school.shared.ConflictException;
import edu.northstar.school.shared.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/staff")
@Transactional
public class StaffController {
    private final StaffRepository repository;
    private final AuditService audit;

    public StaffController(StaffRepository repository, AuditService audit) {
        this.repository = repository; this.audit = audit;
    }

    public record StaffRequest(@NotBlank @Size(max = 32) String staffNumber,
                               @NotBlank @Size(max = 80) String firstName,
                               @NotBlank @Size(max = 80) String lastName,
                               @NotBlank @Email @Size(max = 120) String email,
                               @NotBlank @Size(max = 80) String title,
                               @Size(max = 80) String department,
                               LocalDate hiredOn,
                               @Past LocalDate dateOfBirth,
                               StaffMember.StaffStatus status) { }

    @GetMapping
    @Transactional(readOnly = true)
    public List<StaffMember> list(@RequestParam(required = false) String q) {
        if (q == null || q.isBlank()) return repository.findAll();
        return repository.findByLastNameContainingIgnoreCaseOrFirstNameContainingIgnoreCase(q, q);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public StaffMember get(@PathVariable UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Staff member not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public StaffMember create(@Valid @RequestBody StaffRequest r) {
        if (repository.existsByStaffNumber(r.staffNumber())) throw new ConflictException("Staff number already exists");
        StaffMember member = new StaffMember(r.staffNumber(), r.firstName(), r.lastName(), r.email(), r.title(), r.department(), r.hiredOn());
        member.setDateOfBirth(r.dateOfBirth());
        StaffMember saved = repository.save(member);
        audit.record("CREATE", "StaffMember", saved.getId().toString(), "Staff " + saved.getStaffNumber() + " added");
        return saved;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public StaffMember update(@PathVariable UUID id, @Valid @RequestBody StaffRequest r) {
        StaffMember member = repository.findById(id).orElseThrow(() -> new NotFoundException("Staff member not found"));
        member.update(r.firstName(), r.lastName(), r.email(), r.title(), r.department(),
                r.status() == null ? member.getStatus() : r.status(), r.dateOfBirth());
        audit.record("UPDATE", "StaffMember", id.toString(), "Staff " + member.getStaffNumber() + " updated");
        return member;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable UUID id) {
        if (!repository.existsById(id)) throw new NotFoundException("Staff member not found");
        repository.deleteById(id);
        audit.record("DELETE", "StaffMember", id.toString(), "Staff record deleted");
    }
}

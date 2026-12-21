package edu.northstar.school.student;

import edu.northstar.school.audit.AuditService;
import edu.northstar.school.shared.ConflictException;
import edu.northstar.school.shared.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
@Transactional
public class StudentService {
    private final StudentRepository repository;
    private final AuditService audit;

    public StudentService(StudentRepository repository, AuditService audit) {
        this.repository = repository; this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<StudentDtos.Response> list(String q, int page, int size) {
        var pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)), Sort.by("lastName").ascending());
        var result = (q == null || q.isBlank())
                ? repository.findAll(pageable)
                : repository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrStudentNumberContainingIgnoreCase(q, q, q, pageable);
        return result.map(StudentDtos.Response::from);
    }

    public StudentDtos.Response create(StudentDtos.CreateRequest r) {
        if (repository.existsByStudentNumber(r.studentNumber())) throw new ConflictException("Student number already exists");
        Student student = new Student(r.studentNumber(), r.firstName(), r.lastName(), r.email(), r.grade(), r.className());
        student.setDateOfBirth(r.dateOfBirth());
        Student saved = repository.save(student);
        audit.record("CREATE", "Student", saved.getId().toString(), "Enrolled " + saved.getStudentNumber() + " (" + saved.getFirstName() + " " + saved.getLastName() + ")");
        return StudentDtos.Response.from(saved);
    }

    public StudentDtos.Response update(UUID id, StudentDtos.UpdateRequest r) {
        Student s = repository.findById(id).orElseThrow(() -> new NotFoundException("Student not found"));
        s.update(r.firstName(), r.lastName(), r.email(), r.grade(), r.className(), r.status() == null ? s.getStatus() : r.status(), r.dateOfBirth());
        audit.record("UPDATE", "Student", id.toString(), "Updated " + s.getStudentNumber());
        return StudentDtos.Response.from(s);
    }

    public void delete(UUID id) {
        if (!repository.existsById(id)) throw new NotFoundException("Student not found");
        repository.deleteById(id);
        audit.record("DELETE", "Student", id.toString(), "Student record deleted");
    }

    @Transactional(readOnly = true)
    public StudentDtos.Response get(UUID id) {
        return repository.findById(id).map(StudentDtos.Response::from).orElseThrow(() -> new NotFoundException("Student not found"));
    }
}

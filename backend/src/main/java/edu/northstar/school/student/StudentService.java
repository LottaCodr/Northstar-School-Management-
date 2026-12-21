package edu.northstar.school.student;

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
    public StudentService(StudentRepository repository) { this.repository=repository; }
    @Transactional(readOnly=true)
    public Page<StudentDtos.Response> list(String q, int page, int size) {
        var pageable=PageRequest.of(Math.max(0,page),Math.min(100,Math.max(1,size)),Sort.by("lastName").ascending());
        var result=(q==null||q.isBlank())?repository.findAll(pageable):repository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrStudentNumberContainingIgnoreCase(q,q,q,pageable);
        return result.map(StudentDtos.Response::from);
    }
    public StudentDtos.Response create(StudentDtos.CreateRequest r) {
        if(repository.existsByStudentNumber(r.studentNumber())) throw new ConflictException("Student number already exists");
        return StudentDtos.Response.from(repository.save(new Student(r.studentNumber(),r.firstName(),r.lastName(),r.email(),r.grade(),r.className())));
    }
    public StudentDtos.Response update(UUID id, StudentDtos.UpdateRequest r) {
        Student s=repository.findById(id).orElseThrow(()->new NotFoundException("Student not found"));
        s.update(r.firstName(),r.lastName(),r.email(),r.grade(),r.className(),r.status()==null?s.getStatus():r.status());
        return StudentDtos.Response.from(s);
    }
    public void delete(UUID id) { if(!repository.existsById(id)) throw new NotFoundException("Student not found"); repository.deleteById(id); }
    @Transactional(readOnly=true) public StudentDtos.Response get(UUID id) { return repository.findById(id).map(StudentDtos.Response::from).orElseThrow(()->new NotFoundException("Student not found")); }
}

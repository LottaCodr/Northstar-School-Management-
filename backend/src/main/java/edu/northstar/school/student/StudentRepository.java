package edu.northstar.school.student;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentRepository extends JpaRepository<Student, UUID> {
    Page<Student> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrStudentNumberContainingIgnoreCase(String first, String last, String number, Pageable pageable);
    boolean existsByStudentNumber(String studentNumber);
    long countByStatus(Student.StudentStatus status);
    Optional<Student> findByUsername(String username);
    /** Birthday automation candidates: enrolled students whose PII has not been erased. */
    List<Student> findByStatusAndErasedAtIsNull(Student.StudentStatus status);
}

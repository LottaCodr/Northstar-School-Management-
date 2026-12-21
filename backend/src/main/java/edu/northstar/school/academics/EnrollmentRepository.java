package edu.northstar.school.academics;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    List<Enrollment> findByClassIdAndAcademicYearIdAndStatus(UUID classId, UUID academicYearId, Enrollment.EnrollmentStatus status);
    List<Enrollment> findByStudentIdOrderByEnrolledOnDesc(UUID studentId);
    Optional<Enrollment> findByStudentIdAndClassIdAndAcademicYearId(UUID studentId, UUID classId, UUID academicYearId);
    long countByClassIdAndAcademicYearIdAndStatus(UUID classId, UUID academicYearId, Enrollment.EnrollmentStatus status);
}

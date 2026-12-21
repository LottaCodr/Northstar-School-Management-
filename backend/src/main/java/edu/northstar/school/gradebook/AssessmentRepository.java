package edu.northstar.school.gradebook;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AssessmentRepository extends JpaRepository<Assessment, UUID> {
    List<Assessment> findByClassIdOrderByAssessmentDateDesc(UUID classId);
    List<Assessment> findBySubjectIdOrderByAssessmentDateDesc(UUID subjectId);
}

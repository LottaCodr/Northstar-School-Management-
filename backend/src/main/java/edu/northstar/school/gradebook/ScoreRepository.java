package edu.northstar.school.gradebook;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScoreRepository extends JpaRepository<Score, UUID> {
    List<Score> findByAssessmentId(UUID assessmentId);
    List<Score> findByStudentId(UUID studentId);
    Optional<Score> findByAssessmentIdAndStudentId(UUID assessmentId, UUID studentId);
}

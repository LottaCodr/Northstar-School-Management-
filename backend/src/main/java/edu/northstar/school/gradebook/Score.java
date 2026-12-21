package edu.northstar.school.gradebook;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

/** One student's score on one assessment — unique per (assessment, student). */
@Entity
@Table(name = "scores", uniqueConstraints = @UniqueConstraint(name = "uq_score", columnNames = {"assessment_id", "student_id"}))
public class Score {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "assessment_id", nullable = false) private UUID assessmentId;
    @Column(name = "student_id", nullable = false) private UUID studentId;
    @Column(nullable = false, precision = 7, scale = 2) private BigDecimal score;

    protected Score() { }

    public Score(UUID assessmentId, UUID studentId, BigDecimal score) {
        this.assessmentId = assessmentId; this.studentId = studentId; this.score = score;
    }

    public void revise(BigDecimal score) { this.score = score; }

    public UUID getId() { return id; }
    public UUID getAssessmentId() { return assessmentId; }
    public UUID getStudentId() { return studentId; }
    public BigDecimal getScore() { return score; }
}

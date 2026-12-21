package edu.northstar.school.gradebook;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "assessments")
public class Assessment {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "class_id", nullable = false) private UUID classId;
    @Column(name = "subject_id", nullable = false) private UUID subjectId;
    @Column(nullable = false, length = 120) private String title;          // e.g. "Term 1 algebra test"
    @Column(name = "max_score", nullable = false, precision = 7, scale = 2) private BigDecimal maxScore;
    @Column(name = "assessment_date", nullable = false) private LocalDate assessmentDate;
    @Column(length = 32) private String term;                               // e.g. "Term 1"

    protected Assessment() { }

    public Assessment(UUID classId, UUID subjectId, String title, BigDecimal maxScore, LocalDate assessmentDate, String term) {
        this.classId = classId; this.subjectId = subjectId; this.title = title;
        this.maxScore = maxScore; this.assessmentDate = assessmentDate; this.term = term;
    }

    public UUID getId() { return id; }
    public UUID getClassId() { return classId; }
    public UUID getSubjectId() { return subjectId; }
    public String getTitle() { return title; }
    public BigDecimal getMaxScore() { return maxScore; }
    public LocalDate getAssessmentDate() { return assessmentDate; }
    public String getTerm() { return term; }
}

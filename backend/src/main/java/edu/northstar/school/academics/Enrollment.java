package edu.northstar.school.academics;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;

/** Links a student to a class for one academic year. */
@Entity
@Table(name = "enrollments", uniqueConstraints = @UniqueConstraint(name = "uq_enrollment", columnNames = {"student_id", "class_id", "academic_year_id"}))
public class Enrollment {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "student_id", nullable = false) private UUID studentId;
    @Column(name = "class_id", nullable = false) private UUID classId;
    @Column(name = "academic_year_id", nullable = false) private UUID academicYearId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private EnrollmentStatus status;
    @Column(name = "enrolled_on", nullable = false) private LocalDate enrolledOn;

    protected Enrollment() { }

    public Enrollment(UUID studentId, UUID classId, UUID academicYearId) {
        this.studentId = studentId; this.classId = classId; this.academicYearId = academicYearId;
        this.status = EnrollmentStatus.ENROLLED; this.enrolledOn = LocalDate.now();
    }

    public void setStatus(EnrollmentStatus status) { this.status = status; }

    public UUID getId() { return id; }
    public UUID getStudentId() { return studentId; }
    public UUID getClassId() { return classId; }
    public UUID getAcademicYearId() { return academicYearId; }
    public EnrollmentStatus getStatus() { return status; }
    public LocalDate getEnrolledOn() { return enrolledOn; }

    public enum EnrollmentStatus { ENROLLED, WITHDRAWN, COMPLETED }
}

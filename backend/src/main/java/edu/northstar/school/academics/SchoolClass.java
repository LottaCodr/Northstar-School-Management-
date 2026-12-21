package edu.northstar.school.academics;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "school_classes", indexes = @Index(name = "idx_class_name", columnList = "name", unique = true))
public class SchoolClass {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, unique = true, length = 64) private String name;        // e.g. "8A · Blue"
    @Column(name = "grade_level", nullable = false, length = 32) private String gradeLevel;  // e.g. "Grade 8"
    @Column(name = "class_teacher_id") private UUID classTeacherId;                  // -> staff_members.id

    protected SchoolClass() { }

    public SchoolClass(String name, String gradeLevel, UUID classTeacherId) {
        this.name = name; this.gradeLevel = gradeLevel; this.classTeacherId = classTeacherId;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getGradeLevel() { return gradeLevel; }
    public UUID getClassTeacherId() { return classTeacherId; }
    public void setClassTeacherId(UUID classTeacherId) { this.classTeacherId = classTeacherId; }
}

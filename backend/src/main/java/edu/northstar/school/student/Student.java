package edu.northstar.school.student;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "students", indexes = {@Index(name="idx_student_name", columnList="last_name,first_name"), @Index(name="idx_student_number", columnList="student_number", unique=true)})
public class Student {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name="student_number", nullable=false, unique=true, length=32) private String studentNumber;
    @Column(name="first_name", nullable=false, length=80) private String firstName;
    @Column(name="last_name", nullable=false, length=80) private String lastName;
    @Column(nullable=false, length=120) private String email;
    @Column(nullable=false, length=32) private String grade;
    @Column(name="class_name", nullable=false, length=32) private String className;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=16) private StudentStatus status;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    protected Student() { }
    public Student(String studentNumber, String firstName, String lastName, String email, String grade, String className) {
        this.studentNumber=studentNumber; this.firstName=firstName; this.lastName=lastName; this.email=email; this.grade=grade; this.className=className; this.status=StudentStatus.ACTIVE; this.createdAt=Instant.now();
    }
    public void update(String firstName, String lastName, String email, String grade, String className, StudentStatus status) {
        this.firstName=firstName; this.lastName=lastName; this.email=email; this.grade=grade; this.className=className; this.status=status;
    }
    public UUID getId(){return id;} public String getStudentNumber(){return studentNumber;} public String getFirstName(){return firstName;} public String getLastName(){return lastName;} public String getEmail(){return email;} public String getGrade(){return grade;} public String getClassName(){return className;} public StudentStatus getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
    public enum StudentStatus { ACTIVE, INACTIVE, GRADUATED }
}

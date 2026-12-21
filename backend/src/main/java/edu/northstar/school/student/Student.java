package edu.northstar.school.student;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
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
    /** Optional PII — drives the birthday automation; cleared on GDPR erasure. */
    @Column(name="date_of_birth") private LocalDate dateOfBirth;
    /** Login account bound to this student (AppUser.username), used by the student portal. */
    @Column(length=64, unique=true) private String username;
    /** Set when a GDPR erasure request has been applied; PII fields are anonymized. */
    @Column(name="erased_at") private Instant erasedAt;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    protected Student() { }
    public Student(String studentNumber, String firstName, String lastName, String email, String grade, String className) {
        this.studentNumber=studentNumber; this.firstName=firstName; this.lastName=lastName; this.email=email; this.grade=grade; this.className=className; this.status=StudentStatus.ACTIVE; this.createdAt=Instant.now();
    }
    public void update(String firstName, String lastName, String email, String grade, String className, StudentStatus status) {
        this.firstName=firstName; this.lastName=lastName; this.email=email; this.grade=grade; this.className=className; this.status=status;
    }
    public void update(String firstName, String lastName, String email, String grade, String className, StudentStatus status, LocalDate dateOfBirth) {
        update(firstName, lastName, email, grade, className, status); this.dateOfBirth=dateOfBirth;
    }
    /**
     * GDPR right to erasure: anonymize PII in place. Financial and attendance history
     * (which the school must retain for legal/audit reasons) stays keyed by the opaque
     * student id and non-identifying student number; the portal login is detached.
     */
    public void erase() {
        this.firstName="Erased"; this.lastName="Student";
        this.email="erased-"+id+"@erased.invalid";
        this.dateOfBirth=null;
        this.username=null; this.status=StudentStatus.INACTIVE; this.erasedAt=Instant.now();
    }
    public UUID getId(){return id;} public String getStudentNumber(){return studentNumber;} public String getFirstName(){return firstName;} public String getLastName(){return lastName;} public String getEmail(){return email;} public String getGrade(){return grade;} public String getClassName(){return className;} public StudentStatus getStatus(){return status;} public LocalDate getDateOfBirth(){return dateOfBirth;} public void setDateOfBirth(LocalDate dateOfBirth){this.dateOfBirth=dateOfBirth;} public String getUsername(){return username;} public void setUsername(String username){this.username=username;} public Instant getErasedAt(){return erasedAt;} public Instant getCreatedAt(){return createdAt;}
    public enum StudentStatus { ACTIVE, INACTIVE, GRADUATED }
}

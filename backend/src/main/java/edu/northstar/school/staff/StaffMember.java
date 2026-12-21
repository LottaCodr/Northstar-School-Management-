package edu.northstar.school.staff;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "staff_members", indexes = @Index(name = "idx_staff_number", columnList = "staff_number", unique = true))
public class StaffMember {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "staff_number", nullable = false, unique = true, length = 32) private String staffNumber;
    @Column(name = "first_name", nullable = false, length = 80) private String firstName;
    @Column(name = "last_name", nullable = false, length = 80) private String lastName;
    @Column(nullable = false, length = 120) private String email;
    @Column(nullable = false, length = 80) private String title;          // e.g. "Mathematics Teacher"
    @Column(length = 80) private String department;                        // e.g. "Science"
    @Column(name = "hired_on") private LocalDate hiredOn;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private StaffStatus status;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected StaffMember() { }

    public StaffMember(String staffNumber, String firstName, String lastName, String email, String title, String department, LocalDate hiredOn) {
        this.staffNumber = staffNumber; this.firstName = firstName; this.lastName = lastName; this.email = email;
        this.title = title; this.department = department; this.hiredOn = hiredOn;
        this.status = StaffStatus.ACTIVE; this.createdAt = Instant.now();
    }

    public void update(String firstName, String lastName, String email, String title, String department, StaffStatus status) {
        this.firstName = firstName; this.lastName = lastName; this.email = email;
        this.title = title; this.department = department; this.status = status;
    }

    public UUID getId() { return id; }
    public String getStaffNumber() { return staffNumber; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getTitle() { return title; }
    public String getDepartment() { return department; }
    public LocalDate getHiredOn() { return hiredOn; }
    public StaffStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public enum StaffStatus { ACTIVE, ON_LEAVE, INACTIVE }
}

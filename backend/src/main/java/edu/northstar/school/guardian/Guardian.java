package edu.northstar.school.guardian;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** A parent/guardian, linked to the students in their care. */
@Entity
@Table(name = "guardians")
public class Guardian {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "full_name", nullable = false, length = 160) private String fullName;
    @Column(nullable = false, length = 40) private String relationship;     // e.g. "Mother", "Guardian"
    @Column(nullable = false, length = 120) private String email;
    @Column(length = 40) private String phone;
    /** Login account bound to this guardian (AppUser.username), used by the parent portal. */
    @Column(length = 64, unique = true) private String username;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "guardian_students", joinColumns = @JoinColumn(name = "guardian_id"))
    @Column(name = "student_id")
    private Set<UUID> studentIds = new LinkedHashSet<>();
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected Guardian() { }

    public Guardian(String fullName, String relationship, String email, String phone) {
        this.fullName = fullName; this.relationship = relationship; this.email = email; this.phone = phone;
        this.createdAt = Instant.now();
    }

    public void update(String fullName, String relationship, String email, String phone) {
        this.fullName = fullName; this.relationship = relationship; this.email = email; this.phone = phone;
    }

    public UUID getId() { return id; }
    public String getFullName() { return fullName; }
    public String getRelationship() { return relationship; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public Set<UUID> getStudentIds() { return studentIds; }
    public Instant getCreatedAt() { return createdAt; }
}

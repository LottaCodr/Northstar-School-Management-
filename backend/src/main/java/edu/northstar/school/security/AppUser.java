package edu.northstar.school.security;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_users", indexes = @Index(name = "idx_app_user_username", columnList = "username", unique = true))
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, unique = true, length = 64) private String username;
    @Column(name = "password_hash", nullable = false, length = 100) private String passwordHash;
    @Column(name = "display_name", nullable = false, length = 120) private String displayName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private UserRole role;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected AppUser() { }

    public AppUser(String username, String passwordHash, String displayName, UserRole role) {
        this.username = username; this.passwordHash = passwordHash; this.displayName = displayName; this.role = role; this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getDisplayName() { return displayName; }
    public UserRole getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }

    public enum UserRole { ADMIN, TEACHER, FINANCE, PARENT, STUDENT }
}

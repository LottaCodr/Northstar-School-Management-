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
    @Column(name = "mfa_enabled", nullable = false) private boolean mfaEnabled;
    /** TOTP shared secret (Base32). Only set while MFA is being set up or is enabled. */
    @Column(name = "totp_secret", length = 64) private String totpSecret;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected AppUser() { }

    public AppUser(String username, String passwordHash, String displayName, UserRole role) {
        this.username = username; this.passwordHash = passwordHash; this.displayName = displayName; this.role = role; this.createdAt = Instant.now();
    }

    /** Stores a pending TOTP secret during setup; MFA is not active until {@link #confirmMfa()}. */
    public void prepareMfa(String secret) { this.totpSecret = secret; }
    public void confirmMfa() { this.mfaEnabled = true; }
    public void disableMfa() { this.mfaEnabled = false; this.totpSecret = null; }

    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getDisplayName() { return displayName; }
    public UserRole getRole() { return role; }
    public boolean isMfaEnabled() { return mfaEnabled; }
    public String getTotpSecret() { return totpSecret; }
    public Instant getCreatedAt() { return createdAt; }

    public enum UserRole { ADMIN, TEACHER, FINANCE, PARENT, STUDENT }
}

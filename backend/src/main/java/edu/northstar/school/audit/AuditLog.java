package edu.northstar.school.audit;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Append-only audit record. GDPR/FERPA expect the school to know who accessed or
 * changed a student's records; every mutating endpoint writes here.
 * Entries are never updated; deletion happens only through the retention purge
 * (DataPrivacyService), which itself writes a new audit entry.
 */
@Entity
@Table(name = "audit_log", indexes = {
        @Index(name = "idx_audit_entity", columnList = "entity_type,entity_id"),
        @Index(name = "idx_audit_created", columnList = "created_at")
})
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, length = 64) private String actor;
    @Column(name = "actor_role", nullable = false, length = 16) private String actorRole;
    @Column(nullable = false, length = 32) private String action;        // CREATE / UPDATE / DELETE / EXPORT / LOGIN
    @Column(name = "entity_type", nullable = false, length = 64) private String entityType;
    @Column(name = "entity_id", length = 64) private String entityId;
    @Column(length = 1000) private String details;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected AuditLog() { }

    public AuditLog(String actor, String actorRole, String action, String entityType, String entityId, String details) {
        this.actor = actor; this.actorRole = actorRole; this.action = action;
        this.entityType = entityType; this.entityId = entityId; this.details = details;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getActor() { return actor; }
    public String getActorRole() { return actorRole; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getDetails() { return details; }
    public Instant getCreatedAt() { return createdAt; }
}

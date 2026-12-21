package edu.northstar.school.communication;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "announcements")
public class Announcement {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, length = 160) private String title;
    @Column(nullable = false, length = 2000) private String body;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private Audience audience;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private AnnouncementStatus status;
    @Column(name = "publish_at") private Instant publishAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected Announcement() { }

    public Announcement(String title, String body, Audience audience) {
        this.title = title; this.body = body; this.audience = audience;
        this.status = AnnouncementStatus.DRAFT; this.createdAt = Instant.now();
    }

    public void publish() { this.status = AnnouncementStatus.PUBLISHED; this.publishAt = Instant.now(); }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public Audience getAudience() { return audience; }
    public AnnouncementStatus getStatus() { return status; }
    public Instant getPublishAt() { return publishAt; }
    public Instant getCreatedAt() { return createdAt; }

    public enum Audience { ALL, STAFF, PARENTS, STUDENTS }
    public enum AnnouncementStatus { DRAFT, PUBLISHED }
}

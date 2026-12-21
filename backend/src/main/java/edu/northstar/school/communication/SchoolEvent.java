package edu.northstar.school.communication;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "school_events")
public class SchoolEvent {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, length = 160) private String title;
    @Column(length = 500) private String description;
    @Column(length = 120) private String location;
    @Column(name = "starts_at", nullable = false) private Instant startsAt;
    @Column(name = "ends_at") private Instant endsAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private Announcement.Audience audience;

    protected SchoolEvent() { }

    public SchoolEvent(String title, String description, String location, Instant startsAt, Instant endsAt, Announcement.Audience audience) {
        this.title = title; this.description = description; this.location = location;
        this.startsAt = startsAt; this.endsAt = endsAt; this.audience = audience;
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getLocation() { return location; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public Announcement.Audience getAudience() { return audience; }
}

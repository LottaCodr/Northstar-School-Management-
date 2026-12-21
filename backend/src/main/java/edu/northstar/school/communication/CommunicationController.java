package edu.northstar.school.communication;

import edu.northstar.school.audit.AuditService;
import edu.northstar.school.shared.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Transactional
public class CommunicationController {
    private final AnnouncementRepository announcements;
    private final SchoolEventRepository events;
    private final AuditService audit;

    public CommunicationController(AnnouncementRepository announcements, SchoolEventRepository events, AuditService audit) {
        this.announcements = announcements; this.events = events; this.audit = audit;
    }

    // ---------- Announcements ----------

    public record AnnouncementRequest(@NotBlank @Size(max = 160) String title,
                                      @NotBlank @Size(max = 2000) String body,
                                      @NotNull Announcement.Audience audience) { }

    @GetMapping("/announcements")
    @Transactional(readOnly = true)
    public List<Announcement> announcements() { return announcements.findAllByOrderByCreatedAtDesc(); }

    @PostMapping("/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Announcement createAnnouncement(@Valid @RequestBody AnnouncementRequest r) {
        Announcement saved = announcements.save(new Announcement(r.title(), r.body(), r.audience()));
        audit.record("CREATE", "Announcement", saved.getId().toString(), "Announcement '" + saved.getTitle() + "' drafted");
        return saved;
    }

    @PostMapping("/announcements/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public Announcement publish(@PathVariable UUID id) {
        Announcement announcement = announcements.findById(id).orElseThrow(() -> new NotFoundException("Announcement not found"));
        announcement.publish();
        audit.record("UPDATE", "Announcement", id.toString(), "Announcement published to " + announcement.getAudience());
        return announcement;
    }

    // ---------- Calendar events ----------

    public record EventRequest(@NotBlank @Size(max = 160) String title,
                               @Size(max = 500) String description,
                               @Size(max = 120) String location,
                               @NotNull Instant startsAt,
                               Instant endsAt,
                               @NotNull Announcement.Audience audience) { }

    @GetMapping("/events")
    @Transactional(readOnly = true)
    public List<SchoolEvent> events(@RequestParam(defaultValue = "false") boolean upcoming) {
        return upcoming ? events.findByStartsAtGreaterThanEqualOrderByStartsAtAsc(Instant.now())
                        : events.findAllByOrderByStartsAtDesc();
    }

    @PostMapping("/events")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public SchoolEvent createEvent(@Valid @RequestBody EventRequest r) {
        if (r.endsAt() != null && r.endsAt().isBefore(r.startsAt())) {
            throw new IllegalArgumentException("Event end must be after its start");
        }
        SchoolEvent saved = events.save(new SchoolEvent(r.title(), r.description(), r.location(), r.startsAt(), r.endsAt(), r.audience()));
        audit.record("CREATE", "SchoolEvent", saved.getId().toString(), "Event '" + saved.getTitle() + "' scheduled");
        return saved;
    }
}

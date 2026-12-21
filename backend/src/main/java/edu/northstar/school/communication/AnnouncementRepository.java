package edu.northstar.school.communication;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {
    List<Announcement> findAllByOrderByCreatedAtDesc();
    long countByStatus(Announcement.AnnouncementStatus status);
    /** Automation idempotency: what was already posted since a given instant. */
    List<Announcement> findByCreatedAtGreaterThanEqual(Instant since);
}

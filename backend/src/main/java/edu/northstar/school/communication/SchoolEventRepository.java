package edu.northstar.school.communication;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SchoolEventRepository extends JpaRepository<SchoolEvent, UUID> {
    List<SchoolEvent> findByStartsAtGreaterThanEqualOrderByStartsAtAsc(Instant from);
    List<SchoolEvent> findAllByOrderByStartsAtDesc();
    long countByStartsAtGreaterThanEqual(Instant from);
}

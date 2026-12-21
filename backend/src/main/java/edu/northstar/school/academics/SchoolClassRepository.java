package edu.northstar.school.academics;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, UUID> {
    boolean existsByName(String name);
}

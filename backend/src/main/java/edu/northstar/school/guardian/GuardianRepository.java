package edu.northstar.school.guardian;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GuardianRepository extends JpaRepository<Guardian, UUID> {
    List<Guardian> findByFullNameContainingIgnoreCase(String name);
    Optional<Guardian> findByUsername(String username);

    /** Guardians linked to a student (element collection membership). */
    @Query("select g from Guardian g where :studentId member of g.studentIds")
    List<Guardian> findByStudent(@Param("studentId") UUID studentId);
}

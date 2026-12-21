package edu.northstar.school.staff;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface StaffRepository extends JpaRepository<StaffMember, UUID> {
    boolean existsByStaffNumber(String staffNumber);
    long countByStatus(StaffMember.StaffStatus status);
    List<StaffMember> findByLastNameContainingIgnoreCaseOrFirstNameContainingIgnoreCase(String last, String first);
    /** Birthday automation candidates. */
    List<StaffMember> findByStatus(StaffMember.StaffStatus status);
}

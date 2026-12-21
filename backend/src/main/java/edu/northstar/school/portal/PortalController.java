package edu.northstar.school.portal;

import edu.northstar.school.security.AppUser;
import edu.northstar.school.student.Student;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Parent/student portal. Unlike the staff APIs, every endpoint here is scoped by
 * data ownership — a parent sees only their own children, a student only themselves.
 */
@RestController
@RequestMapping("/api/v1/portal")
@PreAuthorize("hasAnyRole('PARENT','STUDENT')")
public class PortalController {
    private final PortalService portal;

    public PortalController(PortalService portal) { this.portal = portal; }

    public record MeResponse(String role, List<Student> students) { }

    @GetMapping("/me")
    public MeResponse me(Authentication auth) {
        return new MeResponse(roleOf(auth), portal.visibleStudents(auth.getName(), role(auth)));
    }

    @GetMapping("/students/{studentId}/attendance")
    public PortalService.AttendanceSummary attendance(Authentication auth, @PathVariable UUID studentId) {
        portal.requireVisible(auth.getName(), role(auth), studentId);
        return portal.attendanceFor(studentId);
    }

    @GetMapping("/students/{studentId}/grades")
    public List<PortalService.GradeRow> grades(Authentication auth, @PathVariable UUID studentId) {
        portal.requireVisible(auth.getName(), role(auth), studentId);
        return portal.gradesFor(studentId);
    }

    @GetMapping("/students/{studentId}/finance")
    public PortalService.FinanceSummary finance(Authentication auth, @PathVariable UUID studentId) {
        portal.requireVisible(auth.getName(), role(auth), studentId);
        return portal.financeFor(studentId);
    }

    private AppUser.UserRole role(Authentication auth) { return AppUser.UserRole.valueOf(roleOf(auth)); }

    private String roleOf(Authentication auth) {
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_")).map(a -> a.substring(5))
                .findFirst().orElseThrow();
    }
}

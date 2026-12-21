package edu.northstar.school.privacy;

import edu.northstar.school.guardian.GuardianRepository;
import edu.northstar.school.student.Student;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class DataPrivacyController {
    private final DataPrivacyService privacy;
    private final GuardianRepository guardians;

    public DataPrivacyController(DataPrivacyService privacy, GuardianRepository guardians) {
        this.privacy = privacy; this.guardians = guardians;
    }

    /**
     * GDPR export. Admins may export any student; a parent may export only their own child.
     */
    @GetMapping("/students/{studentId}/export")
    @PreAuthorize("hasAnyRole('ADMIN','PARENT')")
    public Map<String, Object> exportStudent(Authentication auth, @PathVariable UUID studentId) {
        if (roleOf(auth).equals("PARENT")) {
            var guardian = guardians.findByUsername(auth.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No guardian profile is linked to this account"));
            if (!guardian.getStudentIds().contains(studentId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This record does not belong to your account");
            }
        }
        return privacy.exportStudent(studentId);
    }

    /** GDPR erasure (anonymization). Administrator-only. */
    @PostMapping("/students/{studentId}/erase")
    @PreAuthorize("hasRole('ADMIN')")
    public Student eraseStudent(@PathVariable UUID studentId) {
        return privacy.eraseStudent(studentId);
    }

    public record PurgeResponse(long deleted, int retentionYears) { }

    /** Retention purge of old audit entries. Administrator-only; the purge is itself audited. */
    @PostMapping("/audit/purge")
    @PreAuthorize("hasRole('ADMIN')")
    public PurgeResponse purgeAuditLog() {
        return new PurgeResponse(privacy.purgeAuditLog(), privacy.getRetentionYears());
    }

    private String roleOf(Authentication auth) {
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_")).map(a -> a.substring(5))
                .findFirst().orElseThrow();
    }
}

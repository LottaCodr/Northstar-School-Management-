package edu.northstar.school.audit;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) { this.repository = repository; }

    /** Records an audit event attributed to the currently-authenticated user (or "system"). */
    @Transactional(propagation = Propagation.REQUIRED)
    public void record(String action, String entityType, String entityId, String details) {
        String actor = "system";
        String role = "SYSTEM";
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null && !"anonymousUser".equals(auth.getName())) {
            actor = auth.getName();
            role = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                    .filter(a -> a.startsWith("ROLE_")).map(a -> a.substring(5))
                    .findFirst().orElse("USER");
        }
        repository.save(new AuditLog(actor, role, action, entityType, entityId, details));
    }
}

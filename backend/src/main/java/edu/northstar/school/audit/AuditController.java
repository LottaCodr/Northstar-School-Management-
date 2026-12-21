package edu.northstar.school.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {
    private final AuditLogRepository repository;

    public AuditController(AuditLogRepository repository) { this.repository = repository; }

    /** Audit history is administrator-only: it records who saw and changed student data. */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<AuditLog> list(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "50") int size) {
        return repository.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(0, page), Math.min(200, Math.max(1, size))));
    }
}

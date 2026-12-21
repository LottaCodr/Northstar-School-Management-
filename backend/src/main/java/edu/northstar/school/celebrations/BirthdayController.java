package edu.northstar.school.celebrations;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Birthday automation endpoints.
 * Upcoming birthdays contain student PII (dates of birth), so reads are limited to
 * staff-side roles — the parent/student portal never sees other children's data.
 */
@RestController
@RequestMapping("/api/v1/birthdays")
@Transactional
public class BirthdayController {
    private final BirthdayService birthdays;

    public BirthdayController(BirthdayService birthdays) {
        this.birthdays = birthdays;
    }

    /** Upcoming birthdays within the given horizon (default 14 days, max 62). Staff-side roles only. */
    @GetMapping("/upcoming")
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','FINANCE')")
    public List<BirthdayService.Celebrant> upcoming(@RequestParam(defaultValue = "14") int days) {
        return birthdays.upcoming(days);
    }

    /** Manual trigger — runs the daily celebration immediately (idempotent within the day). Admin only. */
    @PostMapping("/run")
    @PreAuthorize("hasRole('ADMIN')")
    public BirthdayService.BirthdayRunResult runNow() {
        return birthdays.celebrateToday();
    }
}

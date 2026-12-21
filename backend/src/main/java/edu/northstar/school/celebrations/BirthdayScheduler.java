package edu.northstar.school.celebrations;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Fires the birthday automation once a day (default 06:00 server time).
 * Failures are logged, never propagated — a bad run must not stop future runs.
 * Disable with {@code school.birthdays.scheduler.enabled=false} (e.g. in tests).
 */
@Component
@ConditionalOnProperty(name = "school.birthdays.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class BirthdayScheduler {
    private static final Logger log = LoggerFactory.getLogger(BirthdayScheduler.class);

    private final BirthdayService birthdays;

    public BirthdayScheduler(BirthdayService birthdays) {
        this.birthdays = birthdays;
    }

    @Scheduled(cron = "${school.birthdays.cron:0 0 6 * * *}")
    public void runDaily() {
        try {
            BirthdayService.BirthdayRunResult result = birthdays.celebrateToday();
            log.info("Birthday automation for {}: {} student(s), {} staff, {} announcement(s){}",
                    result.date(), result.studentsCelebrated(), result.staffCelebrated(),
                    result.announcementsCreated(), result.alreadyRan() ? " (already ran)" : "");
        } catch (Exception e) {
            log.error("Birthday automation run failed", e);
        }
    }
}

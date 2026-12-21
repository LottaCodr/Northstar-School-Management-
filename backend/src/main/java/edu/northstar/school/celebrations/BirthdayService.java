package edu.northstar.school.celebrations;

import edu.northstar.school.audit.AuditService;
import edu.northstar.school.communication.Announcement;
import edu.northstar.school.communication.AnnouncementRepository;
import edu.northstar.school.staff.StaffMember;
import edu.northstar.school.staff.StaffRepository;
import edu.northstar.school.student.Student;
import edu.northstar.school.student.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Birthday automation for students and staff.
 * Once a day the {@link BirthdayScheduler} calls {@link #celebrateToday()}; the service
 * publishes a celebration announcement per audience. Runs are idempotent within a day:
 * if the day's announcement already exists it is not posted again (safe to re-run).
 */
@Service
@Transactional
public class BirthdayService {
    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    /** Cap names in one announcement body so a very large school stays within the 2000-char limit. */
    private static final int MAX_NAMES = 25;

    private final StudentRepository students;
    private final StaffRepository staff;
    private final AnnouncementRepository announcements;
    private final AuditService audit;
    private final ZoneId zone;

    public BirthdayService(StudentRepository students, StaffRepository staff,
                           AnnouncementRepository announcements, AuditService audit) {
        this.students = students; this.staff = staff; this.announcements = announcements; this.audit = audit;
        this.zone = ZoneId.systemDefault();
    }

    /** One celebrant in a run or an upcoming-birthdays listing. */
    public record Celebrant(String kind, UUID id, String name, String detail, LocalDate dateOfBirth,
                            LocalDate nextBirthday, int turningAge, long daysUntil) { }

    /** Outcome of one automation run. */
    public record BirthdayRunResult(LocalDate date, int studentsCelebrated, int staffCelebrated,
                                    int announcementsCreated, boolean alreadyRan) { }

    public BirthdayRunResult celebrateToday() {
        return celebrate(LocalDate.now(zone));
    }

    /**
     * Publishes the day's birthday announcements (students → ALL, staff → STAFF).
     * Idempotent: re-running on the same day creates nothing new.
     */
    public BirthdayRunResult celebrate(LocalDate day) {
        List<Celebrant> all = celebrantsOn(day, 0);
        List<Celebrant> studentCelebrants = all.stream().filter(c -> "STUDENT".equals(c.kind())).toList();
        List<Celebrant> staffCelebrants = all.stream().filter(c -> "STAFF".equals(c.kind())).toList();

        Instant startOfDay = day.atStartOfDay(zone).toInstant();
        Set<String> alreadyPosted = announcements.findByCreatedAtGreaterThanEqual(startOfDay).stream()
                .map(Announcement::getTitle).collect(Collectors.toSet());

        int created = 0;
        if (!studentCelebrants.isEmpty() && !alreadyPosted.contains(studentTitle(day))) {
            post(studentTitle(day), body("students", studentCelebrants), Announcement.Audience.ALL);
            created++;
        }
        if (!staffCelebrants.isEmpty() && !alreadyPosted.contains(staffTitle(day))) {
            post(staffTitle(day), body("staff", staffCelebrants), Announcement.Audience.STAFF);
            created++;
        }

        boolean alreadyRan = created == 0 && (!studentCelebrants.isEmpty() || !staffCelebrants.isEmpty());
        audit.record("AUTOMATION", "Birthday", day.toString(),
                "Birthday run: " + studentCelebrants.size() + " student(s), " + staffCelebrants.size()
                        + " staff celebrated; " + created + " announcement(s) posted" + (alreadyRan ? " (already ran today)" : ""));
        return new BirthdayRunResult(day, studentCelebrants.size(), staffCelebrants.size(), created, alreadyRan);
    }

    /** Everyone whose next birthday falls within {@code days} of today (inclusive), sorted soonest-first. */
    @Transactional(readOnly = true)
    public List<Celebrant> upcoming(int days) {
        int horizon = Math.max(0, Math.min(days, 62));
        return celebrantsOn(LocalDate.now(zone), horizon);
    }

    private List<Celebrant> celebrantsOn(LocalDate from, int daysAhead) {
        LocalDate end = from.plusDays(daysAhead);
        Stream<Celebrant> studentStream = students.findByStatusAndErasedAtIsNull(Student.StudentStatus.ACTIVE).stream()
                .filter(s -> s.getDateOfBirth() != null)
                .map(s -> celebrant("STUDENT", s.getId(), s.getFirstName() + " " + s.getLastName(),
                        s.getGrade() + " · " + s.getClassName(), s.getDateOfBirth(), from));
        Stream<Celebrant> staffStream = staff.findByStatus(StaffMember.StaffStatus.ACTIVE).stream()
                .filter(m -> m.getDateOfBirth() != null)
                .map(m -> celebrant("STAFF", m.getId(), m.getFirstName() + " " + m.getLastName(),
                        m.getTitle(), m.getDateOfBirth(), from));
        return Stream.concat(studentStream, staffStream)
                .filter(c -> !c.nextBirthday().isBefore(from) && !c.nextBirthday().isAfter(end))
                .sorted((a, b) -> {
                    int byDay = Long.compare(a.daysUntil(), b.daysUntil());
                    return byDay != 0 ? byDay : a.name().compareToIgnoreCase(b.name());
                })
                .toList();
    }

    private Celebrant celebrant(String kind, UUID id, String name, String detail, LocalDate dob, LocalDate from) {
        LocalDate next = Birthdays.nextBirthday(dob, from);
        return new Celebrant(kind, id, name, detail, dob, next,
                Birthdays.turningAge(dob, next.getYear()), java.time.temporal.ChronoUnit.DAYS.between(from, next));
    }

    private String studentTitle(LocalDate day) {
        return "🎂 Happy birthday to our students — " + day.format(DAY_LABEL);
    }

    private String staffTitle(LocalDate day) {
        return "🎂 Happy birthday to our staff — " + day.format(DAY_LABEL);
    }

    private String body(String audienceLabel, List<Celebrant> celebrants) {
        String names = celebrants.stream().limit(MAX_NAMES)
                .map(c -> c.name() + " (" + c.detail() + "), turning " + c.turningAge())
                .collect(Collectors.joining("; "));
        if (celebrants.size() > MAX_NAMES) {
            names += "; and " + (celebrants.size() - MAX_NAMES) + " more";
        }
        return "Join us in wishing a very happy birthday to our " + audienceLabel + " celebrating today: " + names + ". 🎉";
    }

    private void post(String title, String body, Announcement.Audience audience) {
        Announcement announcement = new Announcement(title, body, audience);
        announcement.publish();
        announcements.save(announcement);
    }
}

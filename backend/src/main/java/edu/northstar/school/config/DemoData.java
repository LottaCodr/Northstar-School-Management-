package edu.northstar.school.config;

import edu.northstar.school.academics.*;
import edu.northstar.school.attendance.*;
import edu.northstar.school.communication.*;
import edu.northstar.school.finance.*;
import edu.northstar.school.gradebook.*;
import edu.northstar.school.guardian.*;
import edu.northstar.school.security.*;
import edu.northstar.school.staff.*;
import edu.northstar.school.student.*;
import edu.northstar.school.timetable.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Demo/mock dataset for local development and previews.
 * Active only when {@code school.demo-data.enabled=true} (default on, disabled in the prod profile).
 * The seeded passwords are documented dev credentials — never reuse them elsewhere.
 */
@Configuration
public class DemoData {

    @Bean
    @ConditionalOnProperty(name = "school.demo-data.enabled", havingValue = "true", matchIfMissing = true)
    CommandLineRunner seed(StudentRepository students, AttendanceRepository attendance,
                           PaymentRepository payments, InvoiceRepository invoices,
                           StaffRepository staff, GuardianRepository guardians,
                           AcademicYearRepository years, SubjectRepository subjects,
                           SchoolClassRepository classes, EnrollmentRepository enrollments,
                           AssessmentRepository assessments, ScoreRepository scores,
                           AnnouncementRepository announcements, SchoolEventRepository events,
                           TimetableRepository timetable,
                           AppUserRepository users, PasswordEncoder passwords) {
        return args -> {
            // ---- Login users (dev credentials; see CONTRIBUTING.md) ----
            if (users.count() == 0) {
                users.save(new AppUser("admin", passwords.encode("admin123"), "Sarah Collins", AppUser.UserRole.ADMIN));
                users.save(new AppUser("teacher", passwords.encode("teacher123"), "Dr. Maya Thompson", AppUser.UserRole.TEACHER));
                users.save(new AppUser("finance", passwords.encode("finance123"), "Daniel Reed", AppUser.UserRole.FINANCE));
                users.save(new AppUser("parent", passwords.encode("parent123"), "Grace Bennett", AppUser.UserRole.PARENT));
                users.save(new AppUser("student", passwords.encode("student123"), "Olivia Bennett", AppUser.UserRole.STUDENT));
            }
            if (students.count() > 0) return;

            // ---- Students ----
            // Birthdays are relative to today so the celebration automation always has demo data.
            var olivia = students.save(new Student("NS-2401", "Olivia", "Bennett", "olivia.bennett@northstar.edu", "Grade 8", "8A · Blue"));
            olivia.setDateOfBirth(LocalDate.now().minusYears(13));          // birthday today
            var ethan = students.save(new Student("NS-2402", "Ethan", "Carter", "ethan.carter@northstar.edu", "Grade 6", "6B · Green"));
            ethan.setDateOfBirth(LocalDate.now().plusDays(1).minusYears(12)); // tomorrow
            var amara = students.save(new Student("NS-2403", "Amara", "Okafor", "amara.okafor@northstar.edu", "Grade 9", "9A · Gold"));
            amara.setDateOfBirth(LocalDate.now().plusDays(5).minusYears(15));
            var noah = students.save(new Student("NS-2404", "Noah", "Williams", "noah.williams@northstar.edu", "Grade 7", "7C · Blue"));
            noah.setDateOfBirth(LocalDate.now().plusDays(9).minusYears(13));
            var mia = students.save(new Student("NS-2405", "Mia", "Chen", "mia.chen@northstar.edu", "Grade 5", "5A · Green"));
            students.save(olivia); students.save(ethan); students.save(amara); students.save(noah);

            // ---- Staff ----
            var maya = staff.save(new StaffMember("ST-010", "Maya", "Thompson", "maya.thompson@northstar.edu", "Head of Science", "Science", LocalDate.now().minusYears(4)));
            maya.setDateOfBirth(LocalDate.now().minusYears(34));            // birthday today
            var daniel = new StaffMember("ST-011", "Daniel", "Reed", "daniel.reed@northstar.edu", "Mathematics Teacher", "Mathematics", LocalDate.now().minusYears(2));
            daniel.setDateOfBirth(LocalDate.now().plusDays(3).minusYears(29));
            staff.save(daniel);
            var aisha = new StaffMember("ST-012", "Aisha", "Bello", "aisha.bello@northstar.edu", "English Teacher", "Languages", LocalDate.now().minusYears(1));
            aisha.setDateOfBirth(LocalDate.now().plusDays(7).minusYears(31));
            staff.save(aisha);
            var sofia = new StaffMember("ST-013", "Sofia", "Patel", "sofia.patel@northstar.edu", "School Counselor", "Wellbeing", LocalDate.now().minusYears(3));
            sofia.setDateOfBirth(LocalDate.now().plusDays(12).minusYears(27));
            staff.save(sofia);
            staff.save(maya);

            // ---- Guardians ----
            var grace = guardians.save(new Guardian("Grace Bennett", "Mother", "grace.bennett@example.com", "+234 800 000 0001"));
            grace.setUsername("parent");            // binds the "parent" login to this guardian (parent portal)
            grace.getStudentIds().add(olivia.getId());
            guardians.save(grace);   // re-save: entities are detached after save() outside a transaction
            var david = guardians.save(new Guardian("David Carter", "Father", "david.carter@example.com", "+234 800 000 0002"));
            david.getStudentIds().add(ethan.getId());
            guardians.save(david);

            // ---- Academics ----
            var year = years.save(new AcademicYear("2026–27", LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 16), true));
            var math = subjects.save(new Subject("MATH", "Mathematics"));
            var bio = subjects.save(new Subject("BIO", "Biology"));
            var eng = subjects.save(new Subject("ENG", "English"));
            var class8a = classes.save(new SchoolClass("8A · Blue", "Grade 8", maya.getId()));
            var class9a = classes.save(new SchoolClass("9A · Gold", "Grade 9", null));
            enrollments.save(new Enrollment(olivia.getId(), class8a.getId(), year.getId()));
            enrollments.save(new Enrollment(amara.getId(), class9a.getId(), year.getId()));

            // Bind the "student" login to Olivia's record (student portal)
            olivia.setUsername("student");
            students.save(olivia);   // re-save after mutation (detached outside a transaction)

            // ---- Timetable (class 8A · Blue, Mon–Fri) ----
            timetable.save(new TimetableEntry(class8a.getId(), math.getId(), maya.getId(), 1, java.time.LocalTime.of(8, 0), java.time.LocalTime.of(9, 30), "Room 4"));
            timetable.save(new TimetableEntry(class8a.getId(), eng.getId(), null, 1, java.time.LocalTime.of(9, 45), java.time.LocalTime.of(11, 15), "Room 2"));
            timetable.save(new TimetableEntry(class8a.getId(), bio.getId(), maya.getId(), 2, java.time.LocalTime.of(8, 0), java.time.LocalTime.of(9, 30), "Lab 1"));
            timetable.save(new TimetableEntry(class8a.getId(), math.getId(), maya.getId(), 3, java.time.LocalTime.of(10, 0), java.time.LocalTime.of(11, 30), "Room 4"));
            timetable.save(new TimetableEntry(class8a.getId(), eng.getId(), null, 4, java.time.LocalTime.of(8, 0), java.time.LocalTime.of(9, 30), "Room 2"));
            timetable.save(new TimetableEntry(class8a.getId(), bio.getId(), maya.getId(), 5, java.time.LocalTime.of(9, 45), java.time.LocalTime.of(11, 15), "Lab 1"));

            // ---- Attendance (today) ----
            LocalDate today = LocalDate.now();
            attendance.save(new AttendanceRecord(olivia.getId(), today, AttendanceRecord.AttendanceStatus.PRESENT, null));
            attendance.save(new AttendanceRecord(ethan.getId(), today, AttendanceRecord.AttendanceStatus.PRESENT, null));
            attendance.save(new AttendanceRecord(amara.getId(), today, AttendanceRecord.AttendanceStatus.ABSENT, "Family notified"));
            attendance.save(new AttendanceRecord(noah.getId(), today, AttendanceRecord.AttendanceStatus.LATE, "Arrived 08:24"));
            attendance.save(new AttendanceRecord(mia.getId(), today, AttendanceRecord.AttendanceStatus.PRESENT, null));

            // ---- Finance: invoices + payments ----
            var inv1 = invoices.save(new Invoice("INV-1024", olivia.getId(), "Term 1 tuition", new BigDecimal("125000.00"), "NGN", today.plusDays(30)));
            var inv2 = invoices.save(new Invoice("INV-1022", ethan.getId(), "Transport", new BigDecimal("30000.00"), "NGN", today.plusDays(14)));
            var inv3 = invoices.save(new Invoice("INV-1018", noah.getId(), "Term 1 tuition", new BigDecimal("125000.00"), "NGN", today.minusDays(5)));
            payments.save(new Payment(olivia.getId(), inv1.getId(), "NS-RCPT-0001", "Term 1 tuition", new BigDecimal("125000.00"), "NGN", Payment.PaymentStatus.PAID));
            inv1.applyPayment(new BigDecimal("125000.00"));
            invoices.save(inv1);   // re-save: the runner is not transactional, entities are detached after save()
            payments.save(new Payment(ethan.getId(), inv2.getId(), "NS-RCPT-0002", "Transport — part payment", new BigDecimal("10000.00"), "NGN", Payment.PaymentStatus.PAID));
            inv2.applyPayment(new BigDecimal("10000.00"));
            invoices.save(inv2);

            // ---- Gradebook ----
            var algebra = assessments.save(new Assessment(class8a.getId(), math.getId(), "Algebra mid-term", new BigDecimal("100"), today.minusDays(10), "Term 1"));
            var cellBio = assessments.save(new Assessment(class9a.getId(), bio.getId(), "Cell systems quiz", new BigDecimal("50"), today.minusDays(6), "Term 1"));
            scores.save(new Score(algebra.getId(), olivia.getId(), new BigDecimal("88")));
            scores.save(new Score(cellBio.getId(), amara.getId(), new BigDecimal("41")));

            // ---- Communication ----
            var concert = announcements.save(new Announcement("Winter concert details", "Join us for the winter concert in the auditorium at 4 PM.", Announcement.Audience.ALL));
            concert.publish();
            announcements.save(concert);   // re-save: publish() mutates a detached entity
            announcements.save(new Announcement("Uniform shop hours", "The uniform shop opens 8–10 AM on Wednesdays.", Announcement.Audience.PARENTS));
            events.save(new SchoolEvent("Winter concert", "Annual winter concert", "Auditorium", Instant.now().plus(1, ChronoUnit.DAYS), null, Announcement.Audience.ALL));
            events.save(new SchoolEvent("Grade 8 science fair", "Science fair for Grade 8", "Innovation hall", Instant.now().plus(2, ChronoUnit.DAYS), null, Announcement.Audience.ALL));
            events.save(new SchoolEvent("Term break begins", "School-wide break", null, Instant.now().plus(3, ChronoUnit.DAYS), null, Announcement.Audience.ALL));
        };
    }
}

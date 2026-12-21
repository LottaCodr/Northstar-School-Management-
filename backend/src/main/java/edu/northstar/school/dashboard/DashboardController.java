package edu.northstar.school.dashboard;

import edu.northstar.school.attendance.AttendanceRecord;
import edu.northstar.school.attendance.AttendanceRepository;
import edu.northstar.school.communication.Announcement;
import edu.northstar.school.communication.AnnouncementRepository;
import edu.northstar.school.communication.SchoolEventRepository;
import edu.northstar.school.finance.InvoiceRepository;
import edu.northstar.school.finance.PaymentRepository;
import edu.northstar.school.staff.StaffMember;
import edu.northstar.school.staff.StaffRepository;
import edu.northstar.school.student.Student;
import edu.northstar.school.student.StudentRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final StudentRepository students;
    private final StaffRepository staff;
    private final AttendanceRepository attendance;
    private final PaymentRepository payments;
    private final InvoiceRepository invoices;
    private final AnnouncementRepository announcements;
    private final SchoolEventRepository events;

    public DashboardController(StudentRepository students, StaffRepository staff, AttendanceRepository attendance,
                               PaymentRepository payments, InvoiceRepository invoices,
                               AnnouncementRepository announcements, SchoolEventRepository events) {
        this.students = students; this.staff = staff; this.attendance = attendance;
        this.payments = payments; this.invoices = invoices; this.announcements = announcements; this.events = events;
    }

    public record AttendanceSummary(long present, long absent, long late, long excused) { }
    public record Overview(long totalStudents, long activeStudents, long staffMembers,
                           AttendanceSummary attendanceToday,
                           BigDecimal totalInvoiced, BigDecimal totalCollected, BigDecimal outstanding, String currency,
                           long upcomingEvents, long publishedAnnouncements) { }

    @GetMapping
    @Transactional(readOnly = true)
    public Overview getOverview() {
        LocalDate today = LocalDate.now();
        return new Overview(
                students.count(),
                students.countByStatus(Student.StudentStatus.ACTIVE),
                staff.countByStatus(StaffMember.StaffStatus.ACTIVE),
                new AttendanceSummary(
                        attendance.countByDateAndStatus(today, AttendanceRecord.AttendanceStatus.PRESENT),
                        attendance.countByDateAndStatus(today, AttendanceRecord.AttendanceStatus.ABSENT),
                        attendance.countByDateAndStatus(today, AttendanceRecord.AttendanceStatus.LATE),
                        attendance.countByDateAndStatus(today, AttendanceRecord.AttendanceStatus.EXCUSED)),
                invoices.totalInvoiced(),
                payments.totalCollected(),          // sums ALL paid payments, not just the latest 100
                invoices.totalOutstanding(),
                "NGN",
                events.countByStartsAtGreaterThanEqual(Instant.now()),
                announcements.countByStatus(Announcement.AnnouncementStatus.PUBLISHED));
    }
}

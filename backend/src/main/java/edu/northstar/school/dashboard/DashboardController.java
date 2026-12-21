package edu.northstar.school.dashboard;

import edu.northstar.school.attendance.*;
import edu.northstar.school.finance.*;
import edu.northstar.school.student.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final StudentRepository students; private final AttendanceRepository attendance; private final PaymentRepository payments;
    public DashboardController(StudentRepository students,AttendanceRepository attendance,PaymentRepository payments){this.students=students;this.attendance=attendance;this.payments=payments;}
    public record Overview(long totalStudents,long activeStudents,AttendanceSummary attendanceToday,BigDecimal paymentsCollected,String currency){}
    public record AttendanceSummary(long present,long absent,long late,long excused){}
    @GetMapping public Overview getOverview(){var today=LocalDate.now();return new Overview(students.count(),students.countByStatus(Student.StudentStatus.ACTIVE),new AttendanceSummary(attendance.countByDateAndStatus(today,AttendanceRecord.AttendanceStatus.PRESENT),attendance.countByDateAndStatus(today,AttendanceRecord.AttendanceStatus.ABSENT),attendance.countByDateAndStatus(today,AttendanceRecord.AttendanceStatus.LATE),attendance.countByDateAndStatus(today,AttendanceRecord.AttendanceStatus.EXCUSED)),payments.findTop100ByOrderByPaidAtDesc().stream().filter(p->p.getStatus()==Payment.PaymentStatus.PAID).map(Payment::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add),"NGN");}
}

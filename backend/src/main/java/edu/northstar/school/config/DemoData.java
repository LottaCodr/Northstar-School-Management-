package edu.northstar.school.config;

import edu.northstar.school.student.*;
import edu.northstar.school.attendance.*;
import edu.northstar.school.finance.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;

@Configuration
public class DemoData {
    @Bean CommandLineRunner seed(StudentRepository students,AttendanceRepository attendance,PaymentRepository payments){return args->{if(students.count()>0)return;var olivia=students.save(new Student("NS-2401","Olivia","Bennett","olivia.bennett@northstar.edu","Grade 8","8A · Blue"));var ethan=students.save(new Student("NS-2402","Ethan","Carter","ethan.carter@northstar.edu","Grade 6","6B · Green"));var amara=students.save(new Student("NS-2403","Amara","Okafor","amara.okafor@northstar.edu","Grade 9","9A · Gold"));var noah=students.save(new Student("NS-2404","Noah","Williams","noah.williams@northstar.edu","Grade 7","7C · Blue"));attendance.save(new AttendanceRecord(olivia.getId(),LocalDate.now(),AttendanceRecord.AttendanceStatus.PRESENT,null));attendance.save(new AttendanceRecord(ethan.getId(),LocalDate.now(),AttendanceRecord.AttendanceStatus.PRESENT,null));attendance.save(new AttendanceRecord(amara.getId(),LocalDate.now(),AttendanceRecord.AttendanceStatus.ABSENT,"Family notified"));attendance.save(new AttendanceRecord(noah.getId(),LocalDate.now(),AttendanceRecord.AttendanceStatus.LATE,"Arrived 08:24"));payments.save(new Payment(olivia.getId(),"NS-RCPT-0001","Term 1 tuition",new BigDecimal("125000.00"),"NGN",Payment.PaymentStatus.PAID));};}
}

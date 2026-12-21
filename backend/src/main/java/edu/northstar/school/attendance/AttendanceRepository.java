package edu.northstar.school.attendance;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord,UUID> {
    List<AttendanceRecord> findByDateOrderByMarkedAtDesc(LocalDate date);
    Optional<AttendanceRecord> findByStudentIdAndDate(UUID studentId,LocalDate date);
    long countByDateAndStatus(LocalDate date,AttendanceRecord.AttendanceStatus status);
    List<AttendanceRecord> findByStudentIdAndDateBetweenOrderByDateDesc(UUID studentId,LocalDate from,LocalDate to);
}

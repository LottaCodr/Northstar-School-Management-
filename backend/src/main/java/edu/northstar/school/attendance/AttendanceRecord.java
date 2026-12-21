package edu.northstar.school.attendance;

import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;

@Entity
@Table(name="attendance_records", uniqueConstraints=@UniqueConstraint(name="uq_attendance_student_day", columnNames={"student_id","attendance_date"}))
public class AttendanceRecord {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="student_id",nullable=false) private UUID studentId;
    @Column(name="attendance_date",nullable=false) private LocalDate date;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private AttendanceStatus status;
    @Column(name="marked_at",nullable=false) private Instant markedAt;
    @Column(length=500) private String note;
    protected AttendanceRecord() { }
    public AttendanceRecord(UUID studentId, LocalDate date, AttendanceStatus status, String note) { this.studentId=studentId; this.date=date; this.status=status; this.note=note; this.markedAt=Instant.now(); }
    public void revise(AttendanceStatus status,String note) { this.status=status; this.note=note; this.markedAt=Instant.now(); }
    public UUID getId(){return id;} public UUID getStudentId(){return studentId;} public LocalDate getDate(){return date;} public AttendanceStatus getStatus(){return status;} public Instant getMarkedAt(){return markedAt;} public String getNote(){return note;}
    public enum AttendanceStatus { PRESENT, ABSENT, LATE, EXCUSED }
}

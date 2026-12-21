package edu.northstar.school.attendance;

import edu.northstar.school.shared.NotFoundException;
import edu.northstar.school.student.StudentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/attendance")
public class AttendanceController {
    private final AttendanceRepository repository; private final StudentRepository students;
    public AttendanceController(AttendanceRepository repository,StudentRepository students){this.repository=repository;this.students=students;}
    public record MarkRequest(@NotNull UUID studentId,@NotNull AttendanceRecord.AttendanceStatus status,String note){}
    public record Entry(UUID id,UUID studentId,String studentName,String studentNumber,LocalDate date,AttendanceRecord.AttendanceStatus status,Instant markedAt,String note){
        static Entry of(AttendanceRecord a,edu.northstar.school.student.Student s){return new Entry(a.getId(),s.getId(),s.getFirstName()+" "+s.getLastName(),s.getStudentNumber(),a.getDate(),a.getStatus(),a.getMarkedAt(),a.getNote());}
    }
    public record Summary(LocalDate date,long present,long absent,long late,long excused){}
    @GetMapping public List<Entry> list(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date){return repository.findByDateOrderByMarkedAtDesc(date==null?LocalDate.now():date).stream().map(a->students.findById(a.getStudentId()).map(s->Entry.of(a,s)).orElse(null)).filter(Objects::nonNull).toList();}
    @GetMapping("/summary") public Summary summary(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date){LocalDate d=date==null?LocalDate.now():date;return new Summary(d,repository.countByDateAndStatus(d,AttendanceRecord.AttendanceStatus.PRESENT),repository.countByDateAndStatus(d,AttendanceRecord.AttendanceStatus.ABSENT),repository.countByDateAndStatus(d,AttendanceRecord.AttendanceStatus.LATE),repository.countByDateAndStatus(d,AttendanceRecord.AttendanceStatus.EXCUSED));}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Entry mark(@Valid @RequestBody MarkRequest r,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date){var student=students.findById(r.studentId()).orElseThrow(()->new NotFoundException("Student not found"));LocalDate d=date==null?LocalDate.now():date;AttendanceRecord record=repository.findByStudentIdAndDate(r.studentId(),d).map(existing->{existing.revise(r.status(),r.note());return existing;}).orElseGet(()->new AttendanceRecord(r.studentId(),d,r.status(),r.note()));return Entry.of(repository.save(record),student);}
}

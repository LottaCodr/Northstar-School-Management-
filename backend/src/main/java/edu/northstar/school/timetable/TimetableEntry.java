package edu.northstar.school.timetable;

import jakarta.persistence.*;
import java.time.LocalTime;
import java.util.UUID;

/** One weekly period: a subject taught to a class on a weekday at a time, in a room. */
@Entity
@Table(name = "timetable_entries", indexes = {
        @Index(name = "idx_timetable_class_day", columnList = "class_id,day_of_week"),
        @Index(name = "idx_timetable_teacher_day", columnList = "teacher_id,day_of_week")
})
public class TimetableEntry {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "class_id", nullable = false) private UUID classId;
    @Column(name = "subject_id", nullable = false) private UUID subjectId;
    @Column(name = "teacher_id") private UUID teacherId;
    /** ISO day of week: 1 = Monday … 7 = Sunday. */
    @Column(name = "day_of_week", nullable = false) private int dayOfWeek;
    @Column(name = "start_time", nullable = false) private LocalTime startTime;
    @Column(name = "end_time", nullable = false) private LocalTime endTime;
    @Column(length = 60) private String room;

    protected TimetableEntry() { }

    public TimetableEntry(UUID classId, UUID subjectId, UUID teacherId, int dayOfWeek,
                          LocalTime startTime, LocalTime endTime, String room) {
        this.classId = classId; this.subjectId = subjectId; this.teacherId = teacherId;
        this.dayOfWeek = dayOfWeek; this.startTime = startTime; this.endTime = endTime; this.room = room;
    }

    public boolean overlaps(TimetableEntry other) {
        return this.dayOfWeek == other.dayOfWeek
                && this.startTime.isBefore(other.endTime) && other.startTime.isBefore(this.endTime);
    }

    public UUID getId() { return id; }
    public UUID getClassId() { return classId; }
    public UUID getSubjectId() { return subjectId; }
    public UUID getTeacherId() { return teacherId; }
    public int getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getRoom() { return room; }
}

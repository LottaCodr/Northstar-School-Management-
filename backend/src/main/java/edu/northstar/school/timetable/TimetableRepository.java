package edu.northstar.school.timetable;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface TimetableRepository extends JpaRepository<TimetableEntry, UUID> {
    List<TimetableEntry> findByClassIdOrderByDayOfWeekAscStartTimeAsc(UUID classId);
    List<TimetableEntry> findByClassIdAndDayOfWeek(UUID classId, int dayOfWeek);
    List<TimetableEntry> findByTeacherIdAndDayOfWeek(UUID teacherId, int dayOfWeek);
}

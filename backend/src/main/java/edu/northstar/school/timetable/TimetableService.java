package edu.northstar.school.timetable;

import edu.northstar.school.academics.SchoolClassRepository;
import edu.northstar.school.academics.SubjectRepository;
import edu.northstar.school.audit.AuditService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class TimetableService {
    private final TimetableRepository timetable;
    private final SchoolClassRepository classes;
    private final SubjectRepository subjects;
    private final AuditService audit;

    public TimetableService(TimetableRepository timetable, SchoolClassRepository classes,
                            SubjectRepository subjects, AuditService audit) {
        this.timetable = timetable; this.classes = classes; this.subjects = subjects; this.audit = audit;
    }

    public List<TimetableEntry> forClass(UUID classId) {
        return timetable.findByClassIdOrderByDayOfWeekAscStartTimeAsc(classId);
    }

    public TimetableEntry addEntry(TimetableEntry entry) {
        if (entry.getDayOfWeek() < 1 || entry.getDayOfWeek() > 7) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "dayOfWeek must be 1 (Mon) to 7 (Sun)");
        }
        if (!entry.getStartTime().isBefore(entry.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start time must be before end time");
        }
        if (!classes.existsById(entry.getClassId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown class");
        }
        if (!subjects.existsById(entry.getSubjectId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown subject");
        }
        for (TimetableEntry existing : timetable.findByClassIdAndDayOfWeek(entry.getClassId(), entry.getDayOfWeek())) {
            if (entry.overlaps(existing)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Overlaps an existing period for this class (" + existing.getStartTime() + "–" + existing.getEndTime() + ")");
            }
        }
        if (entry.getTeacherId() != null) {
            for (TimetableEntry existing : timetable.findByTeacherIdAndDayOfWeek(entry.getTeacherId(), entry.getDayOfWeek())) {
                if (entry.overlaps(existing)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "The teacher already has a period at that time (" + existing.getStartTime() + "–" + existing.getEndTime() + ")");
                }
            }
        }
        TimetableEntry saved = timetable.save(entry);
        audit.record("CREATE", "timetable_entry", saved.getId().toString(),
                "class=" + saved.getClassId() + " day=" + saved.getDayOfWeek() + " " + saved.getStartTime() + "–" + saved.getEndTime());
        return saved;
    }

    public void removeEntry(UUID id) {
        if (!timetable.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Timetable entry not found");
        }
        timetable.deleteById(id);
        audit.record("DELETE", "timetable_entry", id.toString(), "removed from timetable");
    }
}

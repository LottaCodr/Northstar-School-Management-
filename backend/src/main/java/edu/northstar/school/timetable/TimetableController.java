package edu.northstar.school.timetable;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/timetable")
public class TimetableController {
    private final TimetableService service;

    public TimetableController(TimetableService service) { this.service = service; }

    public record EntryRequest(@NotNull UUID classId, @NotNull UUID subjectId, UUID teacherId,
                               @Min(1) @Max(7) int dayOfWeek,
                               @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                               @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
                               @Size(max = 60) String room) { }

    /** Any signed-in staff member may read a class timetable. */
    @GetMapping
    public List<TimetableEntry> forClass(@RequestParam UUID classId) {
        return service.forClass(classId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TimetableEntry add(@Valid @RequestBody EntryRequest r) {
        return service.addEntry(new TimetableEntry(r.classId(), r.subjectId(), r.teacherId(),
                r.dayOfWeek(), r.startTime(), r.endTime(), r.room()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void remove(@PathVariable UUID id) {
        service.removeEntry(id);
    }
}

package edu.northstar.school.academics;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "academic_years", indexes = @Index(name = "idx_academic_year_name", columnList = "name", unique = true))
public class AcademicYear {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, unique = true, length = 32) private String name;   // e.g. "2026–27"
    @Column(name = "start_date", nullable = false) private LocalDate startDate;
    @Column(name = "end_date", nullable = false) private LocalDate endDate;
    @Column(name = "is_current", nullable = false) private boolean current;   // "current" is a SQL keyword — explicit column name keeps PostgreSQL happy

    protected AcademicYear() { }

    public AcademicYear(String name, LocalDate startDate, LocalDate endDate, boolean current) {
        this.name = name; this.startDate = startDate; this.endDate = endDate; this.current = current;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public boolean isCurrent() { return current; }
    public void setCurrent(boolean current) { this.current = current; }
}

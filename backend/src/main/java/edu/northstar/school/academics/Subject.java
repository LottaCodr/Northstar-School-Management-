package edu.northstar.school.academics;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "subjects", indexes = @Index(name = "idx_subject_code", columnList = "code", unique = true))
public class Subject {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, unique = true, length = 16) private String code;    // e.g. "MATH-8"
    @Column(nullable = false, length = 120) private String title;                  // e.g. "Mathematics"

    protected Subject() { }

    public Subject(String code, String title) { this.code = code; this.title = title; }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
}

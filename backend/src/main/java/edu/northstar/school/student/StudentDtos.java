package edu.northstar.school.student;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class StudentDtos {
    private StudentDtos() { }
    public record CreateRequest(@NotBlank @Size(max=32) String studentNumber, @NotBlank @Size(max=80) String firstName, @NotBlank @Size(max=80) String lastName, @NotBlank @Email @Size(max=120) String email, @NotBlank @Size(max=32) String grade, @NotBlank @Size(max=32) String className) { }
    public record UpdateRequest(@NotBlank @Size(max=80) String firstName, @NotBlank @Size(max=80) String lastName, @NotBlank @Email @Size(max=120) String email, @NotBlank @Size(max=32) String grade, @NotBlank @Size(max=32) String className, Student.StudentStatus status) { }
    public record Response(UUID id, String studentNumber, String firstName, String lastName, String email, String grade, String className, Student.StudentStatus status, Instant createdAt) {
        public static Response from(Student s) { return new Response(s.getId(),s.getStudentNumber(),s.getFirstName(),s.getLastName(),s.getEmail(),s.getGrade(),s.getClassName(),s.getStatus(),s.getCreatedAt()); }
    }
}

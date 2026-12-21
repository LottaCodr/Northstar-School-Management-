package edu.northstar.school;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class StudentApiTest {
    @Autowired MockMvc mvc;

    private String adminToken() throws Exception {
        return TestSupport.login(mvc, "admin", "admin123");
    }

    @Test
    void adminCanCreateAndListStudents() throws Exception {
        mvc.perform(post("/api/v1/students").header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNumber":"NS-TEST-1","firstName":"Test","lastName":"Student",
                                 "email":"test.student@northstar.edu","grade":"Grade 7","className":"7A · Gold"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentNumber").value("NS-TEST-1"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mvc.perform(get("/api/v1/students?q=NS-TEST-1").header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].studentNumber").value("NS-TEST-1"));
    }

    @Test
    void duplicateStudentNumberConflicts() throws Exception {
        String token = adminToken();
        String body = """
                {"studentNumber":"NS-DUP-1","firstName":"A","lastName":"B",
                 "email":"a.b@northstar.edu","grade":"Grade 5","className":"5A · Green"}
                """;
        mvc.perform(post("/api/v1/students").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/students").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void validationErrorsReturnFieldDetails() throws Exception {
        mvc.perform(post("/api/v1/students").header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNumber":"NS-BAD-1","firstName":"A","lastName":"B",
                                 "email":"not-an-email","grade":"Grade 5","className":"5A · Green"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.email").exists());
    }

    @Test
    void teacherCannotCreateStudents_negativeAuthorization() throws Exception {
        String teacherToken = TestSupport.login(mvc, "teacher", "teacher123");
        mvc.perform(post("/api/v1/students").header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNumber":"NS-FORBID","firstName":"A","lastName":"B",
                                 "email":"a.b@northstar.edu","grade":"Grade 5","className":"5A · Green"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void deletingUnknownStudentReturns404() throws Exception {
        mvc.perform(delete("/api/v1/students/00000000-0000-0000-0000-000000000000")
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isNotFound());
    }
}

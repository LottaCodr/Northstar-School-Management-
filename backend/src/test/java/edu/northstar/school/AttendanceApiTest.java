package edu.northstar.school;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AttendanceApiTest {
    @Autowired MockMvc mvc;

    @Test
    void bulkRegisterIsIdempotentPerStudentAndDay() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String teacher = TestSupport.login(mvc, "teacher", "teacher123");
        String studentId = TestSupport.createStudent(mvc, admin, "NS-ATT-1");

        mvc.perform(post("/api/v1/attendance/register").header("Authorization", "Bearer " + teacher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entries\":[{\"studentId\":\"" + studentId + "\",\"status\":\"PRESENT\"}]}"))
                .andExpect(status().isCreated());

        // Re-marking the same student for the same day revises instead of duplicating.
        mvc.perform(post("/api/v1/attendance/register").header("Authorization", "Bearer " + teacher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entries\":[{\"studentId\":\"" + studentId + "\",\"status\":\"LATE\",\"note\":\"Arrived 08:40\"}]}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/attendance?date=" + LocalDate.now()).header("Authorization", "Bearer " + teacher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.studentId=='" + studentId + "')]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.studentId=='" + studentId + "')].status", contains("LATE")));
    }

    @Test
    void futureAttendanceIsRejected() throws Exception {
        String teacher = TestSupport.login(mvc, "teacher", "teacher123");
        String tomorrow = LocalDate.now().plusDays(1).toString();
        mvc.perform(post("/api/v1/attendance?date=" + tomorrow).header("Authorization", "Bearer " + teacher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"" + java.util.UUID.randomUUID() + "\",\"status\":\"PRESENT\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void financeRoleCannotMarkAttendance_negativeAuthorization() throws Exception {
        String finance = TestSupport.login(mvc, "finance", "finance123");
        mvc.perform(post("/api/v1/attendance").header("Authorization", "Bearer " + finance)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"" + java.util.UUID.randomUUID() + "\",\"status\":\"PRESENT\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void summaryCountsTodaysRegister() throws Exception {
        String teacher = TestSupport.login(mvc, "teacher", "teacher123");
        mvc.perform(get("/api/v1/attendance/summary").header("Authorization", "Bearer " + teacher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.present").isNumber())
                .andExpect(jsonPath("$.absent").isNumber());
    }
}

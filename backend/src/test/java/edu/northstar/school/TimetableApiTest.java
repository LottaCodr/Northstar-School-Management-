package edu.northstar.school;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Timetable: read for staff, admin-only writes, overlap conflict detection. */
@SpringBootTest
@AutoConfigureMockMvc
class TimetableApiTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    @Autowired MockMvc mvc;

    private String class8aId(String adminToken) throws Exception {
        MvcResult res = mvc.perform(get("/api/v1/academics/classes").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        for (JsonNode c : MAPPER.readTree(res.getResponse().getContentAsString())) {
            if ("8A · Blue".equals(c.path("name").asText())) return c.path("id").asText();
        }
        fail("Seed class 8A · Blue not found");
        return null;
    }

    private String mathSubjectId(String adminToken) throws Exception {
        MvcResult res = mvc.perform(get("/api/v1/academics/subjects").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        for (JsonNode s : MAPPER.readTree(res.getResponse().getContentAsString())) {
            if ("MATH".equals(s.path("code").asText())) return s.path("id").asText();
        }
        fail("Seed subject MATH not found");
        return null;
    }

    @Test
    void seededTimetableIsReadableByStaff() throws Exception {
        String teacher = TestSupport.login(mvc, "teacher", "teacher123");
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String classId = class8aId(admin);
        MvcResult res = mvc.perform(get("/api/v1/timetable?classId=" + classId).header("Authorization", "Bearer " + teacher))
                .andExpect(status().isOk()).andReturn();
        assertTrue(MAPPER.readTree(res.getResponse().getContentAsString()).size() >= 6);
    }

    @Test
    void overlapIsRejectedAndSaturdayIsAllowed() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String classId = class8aId(admin);
        String mathId = mathSubjectId(admin);

        // Monday 08:00–09:30 already exists (seeded) → 409
        mvc.perform(post("/api/v1/timetable").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classId\":\"" + classId + "\",\"subjectId\":\"" + mathId + "\",\"dayOfWeek\":1,"
                                + "\"startTime\":\"08:30\",\"endTime\":\"10:00\"}"))
                .andExpect(status().isConflict());

        // Saturday is free → 201
        mvc.perform(post("/api/v1/timetable").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classId\":\"" + classId + "\",\"subjectId\":\"" + mathId + "\",\"dayOfWeek\":6,"
                                + "\"startTime\":\"09:00\",\"endTime\":\"10:00\",\"room\":\"Room 4\"}"))
                .andExpect(status().isCreated());

        // End before start → 400
        mvc.perform(post("/api/v1/timetable").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classId\":\"" + classId + "\",\"subjectId\":\"" + mathId + "\",\"dayOfWeek\":6,"
                                + "\"startTime\":\"11:00\",\"endTime\":\"10:00\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void teacherCannotModifyTimetable() throws Exception {
        String teacher = TestSupport.login(mvc, "teacher", "teacher123");
        mvc.perform(post("/api/v1/timetable").header("Authorization", "Bearer " + teacher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classId\":\"" + java.util.UUID.randomUUID() + "\",\"subjectId\":\"" + java.util.UUID.randomUUID()
                                + "\",\"dayOfWeek\":2,\"startTime\":\"12:00\",\"endTime\":\"13:00\"}"))
                .andExpect(status().isForbidden());
    }
}

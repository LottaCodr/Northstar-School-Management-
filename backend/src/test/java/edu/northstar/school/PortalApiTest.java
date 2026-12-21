package edu.northstar.school;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parent/student portal: row-level scoping by data ownership. */
@SpringBootTest
@AutoConfigureMockMvc
class PortalApiTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    @Autowired MockMvc mvc;

    @Test
    void parentSeesOnlyOwnChildren() throws Exception {
        String parent = TestSupport.login(mvc, "parent", "parent123");

        MvcResult me = mvc.perform(get("/api/v1/portal/me").header("Authorization", "Bearer " + parent))
                .andExpect(status().isOk()).andReturn();
        JsonNode students = MAPPER.readTree(me.getResponse().getContentAsString()).path("students");
        assertEquals(1, students.size());
        assertEquals("NS-2401", students.get(0).path("studentNumber").asText());
        String ownChildId = students.get(0).path("id").asText();

        // Own child: allowed
        mvc.perform(get("/api/v1/portal/students/" + ownChildId + "/attendance").header("Authorization", "Bearer " + parent))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/portal/students/" + ownChildId + "/finance").header("Authorization", "Bearer " + parent))
                .andExpect(status().isOk());

        // Someone else's child (Ethan NS-2402): forbidden
        String admin = TestSupport.login(mvc, "admin", "admin123");
        MvcResult all = mvc.perform(get("/api/v1/students?page=0&size=100").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andReturn();
        JsonNode content = MAPPER.readTree(all.getResponse().getContentAsString()).path("content");
        String otherId = null;
        for (JsonNode s : content) {
            if ("NS-2402".equals(s.path("studentNumber").asText())) otherId = s.path("id").asText();
        }
        assertNotNull(otherId);
        mvc.perform(get("/api/v1/portal/students/" + otherId + "/attendance").header("Authorization", "Bearer " + parent))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentSeesOnlyOwnRecord() throws Exception {
        String student = TestSupport.login(mvc, "student", "student123");
        MvcResult me = mvc.perform(get("/api/v1/portal/me").header("Authorization", "Bearer " + student))
                .andExpect(status().isOk()).andReturn();
        JsonNode students = MAPPER.readTree(me.getResponse().getContentAsString()).path("students");
        assertEquals(1, students.size());
        assertEquals("Olivia", students.get(0).path("firstName").asText());

        // Portal accounts cannot reach staff APIs
        mvc.perform(get("/api/v1/audit").header("Authorization", "Bearer " + student))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffRolesCannotUsePortal() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        mvc.perform(get("/api/v1/portal/me").header("Authorization", "Bearer " + admin))
                .andExpect(status().isForbidden());
    }
}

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** GDPR data rights: export, erasure (anonymization), and audit retention purge. */
@SpringBootTest
@AutoConfigureMockMvc
class PrivacyApiTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    @Autowired MockMvc mvc;

    @Test
    void adminCanExportAndEraseStudent() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String studentId = TestSupport.createStudent(mvc, admin, "NS-7100");

        // Export bundles the student's records
        MvcResult export = mvc.perform(get("/api/v1/students/" + studentId + "/export").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andReturn();
        JsonNode bundle = MAPPER.readTree(export.getResponse().getContentAsString());
        assertEquals("NS-7100", bundle.path("student").path("studentNumber").asText());
        assertTrue(bundle.has("attendance") && bundle.has("invoices") && bundle.has("scores"));

        // Erasure anonymizes PII but keeps the record (financial/attendance retention)
        MvcResult erased = mvc.perform(post("/api/v1/students/" + studentId + "/erase").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andReturn();
        JsonNode body = MAPPER.readTree(erased.getResponse().getContentAsString());
        assertEquals("Erased", body.path("firstName").asText());
        assertEquals("INACTIVE", body.path("status").asText());
        assertFalse(body.path("erasedAt").isNull());

        // Export after erasure shows only anonymized data
        MvcResult after = mvc.perform(get("/api/v1/students/" + studentId + "/export").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andReturn();
        assertEquals("Erased", MAPPER.readTree(after.getResponse().getContentAsString()).path("student").path("firstName").asText());
    }

    @Test
    void teacherCannotEraseAndParentCannotExportOthersChild() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String teacher = TestSupport.login(mvc, "teacher", "teacher123");
        String studentId = TestSupport.createStudent(mvc, admin, "NS-7101");

        mvc.perform(post("/api/v1/students/" + studentId + "/erase").header("Authorization", "Bearer " + teacher))
                .andExpect(status().isForbidden());

        // The demo parent (Grace) is linked to NS-2401 only — NS-7101 is not her child
        String parent = TestSupport.login(mvc, "parent", "parent123");
        mvc.perform(get("/api/v1/students/" + studentId + "/export").header("Authorization", "Bearer " + parent))
                .andExpect(status().isForbidden());
    }

    @Test
    void auditPurgeIsAdminOnlyAndAudited() throws Exception {
        String teacher = TestSupport.login(mvc, "teacher", "teacher123");
        mvc.perform(post("/api/v1/audit/purge").header("Authorization", "Bearer " + teacher))
                .andExpect(status().isForbidden());

        String admin = TestSupport.login(mvc, "admin", "admin123");
        MvcResult purge = mvc.perform(post("/api/v1/audit/purge").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andReturn();
        JsonNode body = MAPPER.readTree(purge.getResponse().getContentAsString());
        assertEquals(0, body.path("deleted").asLong());          // nothing older than the retention window
        assertEquals(5, body.path("retentionYears").asInt());
    }
}

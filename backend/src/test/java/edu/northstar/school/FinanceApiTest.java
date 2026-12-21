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

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class FinanceApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void invoiceLifecycleAndBalance() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String finance = TestSupport.login(mvc, "finance", "finance123");
        String studentId = TestSupport.createStudent(mvc, admin, "NS-FIN-1");

        // Issue an invoice for 100.00
        MvcResult invoiceResult = mvc.perform(post("/api/v1/invoices").header("Authorization", "Bearer " + finance)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceNumber\":\"INV-T-1\",\"studentId\":\"" + studentId + "\","
                                + "\"description\":\"Term 1 tuition\",\"amount\":100.00,\"currency\":\"NGN\","
                                + "\"dueDate\":\"" + LocalDate.now().plusDays(14) + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ISSUED"))
                .andReturn();
        String invoiceId = mapper.readTree(invoiceResult.getResponse().getContentAsString()).path("id").asText();

        // Balance starts at 100 outstanding
        mvc.perform(get("/api/v1/invoices/balance/" + studentId).header("Authorization", "Bearer " + finance))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outstanding").value(100.00));

        // Pay it off
        mvc.perform(post("/api/v1/payments").header("Authorization", "Bearer " + finance)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"" + studentId + "\",\"invoiceId\":\"" + invoiceId + "\","
                                + "\"receiptNumber\":\"RCPT-T-1\",\"description\":\"Term 1 tuition\",\"amount\":100.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentName").value("Test Person"));

        // Balance is now zero
        mvc.perform(get("/api/v1/invoices/balance/" + studentId).header("Authorization", "Bearer " + finance))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outstanding").value(0))
                .andExpect(jsonPath("$.totalPaid").value(100.00));
    }

    @Test
    void duplicateReceiptNumberConflicts() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String finance = TestSupport.login(mvc, "finance", "finance123");
        String studentId = TestSupport.createStudent(mvc, admin, "NS-FIN-2");
        String body = "{\"studentId\":\"" + studentId + "\",\"receiptNumber\":\"RCPT-DUP-1\","
                + "\"description\":\"Materials\",\"amount\":25.00}";
        mvc.perform(post("/api/v1/payments").header("Authorization", "Bearer " + finance)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/payments").header("Authorization", "Bearer " + finance)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void paymentForOtherStudentsInvoiceIsRejected() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String finance = TestSupport.login(mvc, "finance", "finance123");
        String studentA = TestSupport.createStudent(mvc, admin, "NS-FIN-3A");
        String studentB = TestSupport.createStudent(mvc, admin, "NS-FIN-3B");

        MvcResult invoiceResult = mvc.perform(post("/api/v1/invoices").header("Authorization", "Bearer " + finance)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceNumber\":\"INV-T-3\",\"studentId\":\"" + studentA + "\","
                                + "\"description\":\"Tuition\",\"amount\":50.00,\"dueDate\":\"" + LocalDate.now().plusDays(7) + "\"}"))
                .andExpect(status().isCreated()).andReturn();
        String invoiceId = mapper.readTree(invoiceResult.getResponse().getContentAsString()).path("id").asText();

        mvc.perform(post("/api/v1/payments").header("Authorization", "Bearer " + finance)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"" + studentB + "\",\"invoiceId\":\"" + invoiceId + "\","
                                + "\"receiptNumber\":\"RCPT-T-3\",\"description\":\"Wrong student\",\"amount\":50.00}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void parentRoleCannotAccessFinance_negativeAuthorization() throws Exception {
        String parent = TestSupport.login(mvc, "parent", "parent123");
        mvc.perform(get("/api/v1/payments").header("Authorization", "Bearer " + parent))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/invoices").header("Authorization", "Bearer " + parent))
                .andExpect(status().isForbidden());
    }

    @Test
    void dashboardAggregatesAllPayments() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        mvc.perform(get("/api/v1/dashboard").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").isNumber())
                .andExpect(jsonPath("$.totalCollected").isNumber())
                .andExpect(jsonPath("$.totalInvoiced").isNumber())
                .andExpect(jsonPath("$.attendanceToday.present").isNumber());
    }

    @Test
    void auditTrailRecordsWrites_adminOnly() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String teacher = TestSupport.login(mvc, "teacher", "teacher123");
        TestSupport.createStudent(mvc, admin, "NS-AUD-1");

        mvc.perform(get("/api/v1/audit").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.entityType=='Student')]").exists());

        // Non-admins cannot read the audit log
        mvc.perform(get("/api/v1/audit").header("Authorization", "Bearer " + teacher))
                .andExpect(status().isForbidden());
    }
}

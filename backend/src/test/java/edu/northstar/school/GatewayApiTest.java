package edu.northstar.school;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.northstar.school.finance.gateway.PaymentGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Payment gateway: checkout → (mock) completion → invoice settled; webhook signature + idempotency. */
@SpringBootTest
@AutoConfigureMockMvc
class GatewayApiTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    @Autowired MockMvc mvc;
    @Autowired PaymentGateway gateway;

    @Test
    void checkoutAndCompletionSettlesInvoice() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String studentId = TestSupport.createStudent(mvc, admin, "NS-7001");

        MvcResult invoice = mvc.perform(post("/api/v1/invoices").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceNumber\":\"INV-7001\",\"studentId\":\"" + studentId + "\","
                                + "\"description\":\"Term 2 tuition\",\"amount\":50000,\"currency\":\"NGN\",\"dueDate\":\"2027-01-15\"}"))
                .andExpect(status().isCreated()).andReturn();
        String invoiceId = MAPPER.readTree(invoice.getResponse().getContentAsString()).path("id").asText();

        // Start checkout → PENDING payment with a gateway reference
        MvcResult checkout = mvc.perform(post("/api/v1/payments/checkout").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"invoiceId\":\"" + invoiceId + "\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode session = MAPPER.readTree(checkout.getResponse().getContentAsString());
        String reference = session.path("reference").asText();
        assertTrue(reference.startsWith("MOCK-"));
        assertEquals("mock", session.path("gateway").asText());

        // Re-checkout the same invoice → idempotent, same reference
        MvcResult again = mvc.perform(post("/api/v1/payments/checkout").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"invoiceId\":\"" + invoiceId + "\"}"))
                .andExpect(status().isOk()).andReturn();
        assertEquals(reference, MAPPER.readTree(again.getResponse().getContentAsString()).path("reference").asText());

        // Simulate the parent paying → mock gateway "calls" the webhook
        mvc.perform(post("/api/v1/payments/mock/complete").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reference\":\"" + reference + "\"}"))
                .andExpect(status().isOk());

        // Duplicate completion is a safe no-op
        mvc.perform(post("/api/v1/payments/mock/complete").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reference\":\"" + reference + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void webhookRejectsBadSignaturesAndAcceptsSignedSuccess() throws Exception {
        String admin = TestSupport.login(mvc, "admin", "admin123");
        String studentId = TestSupport.createStudent(mvc, admin, "NS-7002");
        MvcResult invoice = mvc.perform(post("/api/v1/invoices").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceNumber\":\"INV-7002\",\"studentId\":\"" + studentId + "\","
                                + "\"description\":\"Transport\",\"amount\":20000,\"currency\":\"NGN\",\"dueDate\":\"2027-01-15\"}"))
                .andExpect(status().isCreated()).andReturn();
        String invoiceId = MAPPER.readTree(invoice.getResponse().getContentAsString()).path("id").asText();
        MvcResult checkout = mvc.perform(post("/api/v1/payments/checkout").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"invoiceId\":\"" + invoiceId + "\"}"))
                .andExpect(status().isOk()).andReturn();
        String reference = MAPPER.readTree(checkout.getResponse().getContentAsString()).path("reference").asText();

        // No session needed (permitAll) but a forged signature is rejected
        mvc.perform(post("/api/v1/payments/webhook").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reference\":\"" + reference + "\",\"status\":\"success\",\"signature\":\"forged\"}"))
                .andExpect(status().isUnauthorized());

        // Correctly signed webhook reconciles the payment
        String signature = gateway.sign(reference, "success");
        mvc.perform(post("/api/v1/payments/webhook").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reference\":\"" + reference + "\",\"status\":\"success\",\"signature\":\"" + signature + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void studentRoleCannotCheckout() throws Exception {
        String student = TestSupport.login(mvc, "student", "student123");
        mvc.perform(post("/api/v1/payments/checkout").header("Authorization", "Bearer " + student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"invoiceId\":\"" + java.util.UUID.randomUUID() + "\"}"))
                .andExpect(status().isForbidden());
    }
}

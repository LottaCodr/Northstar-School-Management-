package edu.northstar.school;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared test helpers: real login flow so tests exercise the security chain end-to-end. */
final class TestSupport {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TestSupport() { }

    static String login(MockMvc mvc, String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode body = MAPPER.readTree(result.getResponse().getContentAsString());
        return body.path("token").asText();
    }

    static String createStudent(MockMvc mvc, String adminToken, String studentNumber) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/students").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentNumber\":\"" + studentNumber + "\",\"firstName\":\"Test\",\"lastName\":\"Person\","
                                + "\"email\":\"" + studentNumber.toLowerCase() + "@northstar.edu\",\"grade\":\"Grade 6\",\"className\":\"6A · Blue\"}"))
                .andExpect(status().isCreated()).andReturn();
        return MAPPER.readTree(result.getResponse().getContentAsString()).path("id").asText();
    }
}

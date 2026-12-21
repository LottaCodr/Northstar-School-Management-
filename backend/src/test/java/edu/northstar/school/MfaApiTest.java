package edu.northstar.school;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.northstar.school.security.AppUser;
import edu.northstar.school.security.AppUserRepository;
import edu.northstar.school.security.TotpService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** TOTP MFA: setup → enable → password-only login returns a challenge → code completes login. */
@SpringBootTest
@AutoConfigureMockMvc
class MfaApiTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder passwords;
    @Autowired TotpService totp;

    @Test
    void fullMfaLifecycle() throws Exception {
        // Dedicated user so other test classes' seeded logins are untouched.
        if (users.findByUsername("mfa.tester").isEmpty()) {
            users.save(new AppUser("mfa.tester", passwords.encode("tester123"), "MFA Tester", AppUser.UserRole.ADMIN));
        }
        String token = TestSupport.login(mvc, "mfa.tester", "tester123");

        // Setup → secret issued (not yet active)
        MvcResult setup = mvc.perform(post("/api/v1/auth/mfa/setup").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        JsonNode setupBody = MAPPER.readTree(setup.getResponse().getContentAsString());
        String secret = setupBody.path("secret").asText();
        assertFalse(secret.isBlank());
        assertTrue(setupBody.path("otpauthUri").asText().contains(secret));

        // Wrong code cannot enable
        mvc.perform(post("/api/v1/auth/mfa/enable").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + wrongCode(secret) + "\"}"))
                .andExpect(status().isUnauthorized());

        // Correct code enables
        mvc.perform(post("/api/v1/auth/mfa/enable").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + totp.currentCode(secret) + "\"}"))
                .andExpect(status().isOk());

        // Login now requires the second factor
        MvcResult login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"mfa.tester\",\"password\":\"tester123\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode loginBody = MAPPER.readTree(login.getResponse().getContentAsString());
        assertTrue(loginBody.path("mfaRequired").asBoolean());
        assertTrue(loginBody.path("token").isNull());
        String mfaToken = loginBody.path("mfaToken").asText();
        assertFalse(mfaToken.isBlank());

        // The challenge token is NOT a bearer token
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + mfaToken))
                .andExpect(status().isUnauthorized());

        // Wrong TOTP code → 401; correct code → full token
        mvc.perform(post("/api/v1/auth/mfa/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mfaToken\":\"" + mfaToken + "\",\"code\":\"" + wrongCode(secret) + "\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/mfa/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mfaToken\":\"" + mfaToken + "\",\"code\":\"" + totp.currentCode(secret) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(result -> assertFalse(MAPPER.readTree(result.getResponse().getContentAsString()).path("token").asText().isBlank()));

        // Disable (with a valid code) restores password-only login
        String mfaBearer = loginWithMfa("mfa.tester", "tester123", secret);
        mvc.perform(post("/api/v1/auth/mfa/disable").header("Authorization", "Bearer " + mfaBearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + totp.currentCode(secret) + "\"}"))
                .andExpect(status().isOk());

        MvcResult plain = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"mfa.tester\",\"password\":\"tester123\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode plainBody = MAPPER.readTree(plain.getResponse().getContentAsString());
        assertFalse(plainBody.path("mfaRequired").asBoolean());
        assertFalse(plainBody.path("token").asText().isBlank());
    }

    /** A code that is guaranteed NOT to be the current valid code for the secret. */
    private String wrongCode(String secret) {
        int real = Integer.parseInt(totp.currentCode(secret));
        return String.format("%06d", (real + 1) % 1_000_000);
    }

    /** Completes the two-step login for an MFA-enabled account and returns the bearer token. */
    private String loginWithMfa(String username, String password, String secret) throws Exception {
        MvcResult login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn();
        String mfaToken = MAPPER.readTree(login.getResponse().getContentAsString()).path("mfaToken").asText();
        MvcResult verified = mvc.perform(post("/api/v1/auth/mfa/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mfaToken\":\"" + mfaToken + "\",\"code\":\"" + totp.currentCode(secret) + "\"}"))
                .andExpect(status().isOk()).andReturn();
        return MAPPER.readTree(verified.getResponse().getContentAsString()).path("token").asText();
    }
}

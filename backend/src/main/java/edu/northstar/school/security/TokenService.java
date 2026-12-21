package edu.northstar.school.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Minimal HS256 (HMAC-SHA256) bearer-token service built on JDK crypto only.
 *
 * This deliberately avoids an external JWT dependency. The token format is the
 * standard JWT layout (header.payload.signature) so swapping in a library such as
 * jjwt — or delegating to an OIDC provider — later is a drop-in change.
 *
 * The signing secret comes from {@code school.security.token-secret}
 * (env {@code NORTHSTAR_TOKEN_SECRET}); a documented dev default exists for local
 * work and MUST be overridden in shared environments.
 */
@Service
public class TokenService {
    private static final String HEADER = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] secret;
    private final long ttlSeconds;
    private final ObjectMapper mapper;

    public TokenService(@Value("${school.security.token-secret}") String secret,
                        @Value("${school.security.token-ttl-minutes:720}") long ttlMinutes,
                        ObjectMapper mapper) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlMinutes * 60;
        this.mapper = mapper;
    }

    public record AuthenticatedUser(String username, String displayName, String role) { }

    /** Short-lived pre-auth token issued after a correct password when MFA is enabled. */
    public String issueMfaChallenge(AppUser user) {
        long now = Instant.now().getEpochSecond();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", user.getUsername());
        payload.put("purpose", "mfa");
        payload.put("iat", now);
        payload.put("exp", now + 300); // 5 minutes to enter the authenticator code
        return encode(payload);
    }

    /** Validates an MFA challenge token; returns the username it was issued for. */
    public Optional<String> verifyMfaChallenge(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return Optional.empty();
            String signingInput = parts[0] + "." + parts[1];
            if (!MessageDigest.isEqual(sign(signingInput), Base64.getUrlDecoder().decode(parts[2]))) return Optional.empty();
            JsonNode claims = mapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            if (!"mfa".equals(claims.path("purpose").asText(null))) return Optional.empty();
            if (claims.path("exp").asLong(0) < Instant.now().getEpochSecond()) return Optional.empty();
            return Optional.ofNullable(claims.path("sub").asText(null));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public String issue(AppUser user) {
        long now = Instant.now().getEpochSecond();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", user.getUsername());
        payload.put("name", user.getDisplayName());
        payload.put("role", user.getRole().name());
        payload.put("iat", now);
        payload.put("exp", now + ttlSeconds);
        return encode(payload);
    }

    private String encode(Map<String, Object> payload) {
        try {
            String body = base64Url(mapper.writeValueAsBytes(payload));
            String signingInput = HEADER + "." + body;
            return signingInput + "." + base64Url(sign(signingInput));
        } catch (Exception e) {
            throw new IllegalStateException("Could not issue token", e);
        }
    }

    public Optional<AuthenticatedUser> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return Optional.empty();
            String signingInput = parts[0] + "." + parts[1];
            byte[] expected = sign(signingInput);
            byte[] actual = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(expected, actual)) return Optional.empty();
            JsonNode claims = mapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            // MFA challenge tokens are not bearer tokens — they only prove the password step.
            if (claims.path("purpose").asText(null) != null) return Optional.empty();
            long exp = claims.path("exp").asLong(0);
            if (exp < Instant.now().getEpochSecond()) return Optional.empty();
            String sub = claims.path("sub").asText(null);
            String role = claims.path("role").asText(null);
            if (sub == null || role == null) return Optional.empty();
            return Optional.of(new AuthenticatedUser(sub, claims.path("name").asText(sub), role));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public long getTtlSeconds() { return ttlSeconds; }

    private byte[] sign(String input) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}

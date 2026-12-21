package edu.northstar.school.security;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Instant;

/**
 * TOTP (RFC 6238) multi-factor codes, implemented on JDK crypto only —
 * compatible with Google Authenticator, Authy, 1Password, etc.
 * Secrets are random 160-bit values stored Base32-encoded.
 */
@Service
public class TotpService {
    private static final int SECRET_BYTES = 20;
    private static final int CODE_DIGITS = 6;
    private static final long STEP_SECONDS = 30;
    /** Accept codes from the previous/current/next 30-second window (clock skew). */
    private static final int WINDOW = 1;
    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private final SecureRandom random = new SecureRandom();

    public String generateSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        random.nextBytes(bytes);
        return base32Encode(bytes);
    }

    /** otpauth:// URI for manual entry or QR rendering by an authenticator app. */
    public String otpauthUri(String issuer, String username, String secret) {
        return "otpauth://totp/" + issuer + ":" + username
                + "?secret=" + secret + "&issuer=" + issuer + "&digits=" + CODE_DIGITS;
    }

    /** The code for the current time window — used by tests and setup diagnostics. */
    public String currentCode(String secret) {
        return hotp(secret, Instant.now().getEpochSecond() / STEP_SECONDS);
    }

    public boolean verify(String secret, String code) {
        if (secret == null || code == null) return false;
        String normalized = code.replaceAll("\\s", "");
        if (!normalized.matches("\\d{6}")) return false;
        long counter = Instant.now().getEpochSecond() / STEP_SECONDS;
        for (long offset = -WINDOW; offset <= WINDOW; offset++) {
            if (hotp(secret, counter + offset).equals(normalized)) return true;
        }
        return false;
    }

    private String hotp(String base32Secret, long counter) {
        try {
            byte[] key = base32Decode(base32Secret);
            byte[] message = new byte[8];
            for (int i = 7; i >= 0; i--) { message[i] = (byte) (counter & 0xFF); counter >>= 8; }
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(message);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24) | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8) | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, CODE_DIGITS);
            return String.format("%0" + CODE_DIGITS + "d", otp);
        } catch (Exception e) {
            throw new IllegalStateException("Could not compute TOTP", e);
        }
    }

    static String base32Encode(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        int buffer = 0, bits = 0;
        for (byte b : bytes) {
            buffer = (buffer << 8) | (b & 0xFF);
            bits += 8;
            while (bits >= 5) {
                out.append(BASE32_ALPHABET.charAt((buffer >> (bits - 5)) & 0x1F));
                bits -= 5;
            }
        }
        if (bits > 0) out.append(BASE32_ALPHABET.charAt((buffer << (5 - bits)) & 0x1F));
        return out.toString();
    }

    static byte[] base32Decode(String base32) {
        String clean = base32.toUpperCase().replaceAll("[=\\s]", "");
        int[] buffer = {0};
        int[] bits = {0};
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        for (char c : clean.toCharArray()) {
            int value = BASE32_ALPHABET.indexOf(c);
            if (value < 0) throw new IllegalArgumentException("Invalid Base32 secret");
            buffer[0] = (buffer[0] << 5) | value;
            bits[0] += 5;
            if (bits[0] >= 8) {
                out.write((buffer[0] >> (bits[0] - 8)) & 0xFF);
                bits[0] -= 8;
            }
        }
        return out.toByteArray();
    }
}

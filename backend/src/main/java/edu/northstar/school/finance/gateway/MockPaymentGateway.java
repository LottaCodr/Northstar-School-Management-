package edu.northstar.school.finance.gateway;

import edu.northstar.school.finance.Invoice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Development gateway: produces deterministic references and a local "checkout" URL
 * (the simulator endpoint), and signs webhooks exactly like a real provider would so
 * the webhook verification path is exercised end-to-end. Enabled by default; replace
 * by setting {@code school.payments.gateway} and providing another {@link PaymentGateway} bean.
 */
@Component
@ConditionalOnProperty(name = "school.payments.gateway", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {
    private final byte[] secret;

    public MockPaymentGateway(@Value("${school.payments.webhook-secret}") String webhookSecret) {
        this.secret = webhookSecret.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String name() { return "mock"; }

    @Override
    public CheckoutSession initiate(Invoice invoice) {
        String reference = "MOCK-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase();
        return new CheckoutSession(reference,
                "/api/v1/payments/mock/complete",
                Instant.now().plus(30, ChronoUnit.MINUTES));
    }

    @Override
    public boolean verifyWebhookSignature(String reference, String status, String signature) {
        if (signature == null) return false;
        return MessageDigest.isEqual(sign(reference, status).getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String sign(String reference, String status) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal((reference + "|" + status).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign webhook payload", e);
        }
    }
}

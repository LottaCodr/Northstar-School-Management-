package edu.northstar.school.finance.gateway;

import edu.northstar.school.finance.Payment;
import edu.northstar.school.security.AppUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class GatewayController {
    private final GatewayPaymentService gatewayPayments;
    private final PaymentGateway gateway;

    public GatewayController(GatewayPaymentService gatewayPayments, PaymentGateway gateway) {
        this.gatewayPayments = gatewayPayments; this.gateway = gateway;
    }

    public record CheckoutRequest(@NotNull UUID invoiceId) { }
    public record WebhookPayload(@NotBlank String reference, @NotBlank String status, @NotBlank String signature) { }
    public record WebhookAck(boolean received) { }

    /** Starts an online checkout for an invoice. Parents may only pay their own child's invoices. */
    @PostMapping("/checkout")
    @PreAuthorize("hasAnyRole('FINANCE','ADMIN','PARENT')")
    public GatewayPaymentService.CheckoutResponse checkout(Authentication auth, @Valid @RequestBody CheckoutRequest request) {
        return gatewayPayments.checkout(request.invoiceId(), auth.getName(), role(auth));
    }

    /**
     * Gateway callback (permitAll in SecurityConfig) — authenticated by the provider's
     * HMAC signature instead of a user session. Duplicate deliveries are idempotent.
     */
    @PostMapping("/webhook")
    public WebhookAck webhook(@Valid @RequestBody WebhookPayload payload) {
        if (!gateway.verifyWebhookSignature(payload.reference(), payload.status(), payload.signature())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook signature");
        }
        if ("success".equalsIgnoreCase(payload.status())) {
            gatewayPayments.complete(payload.reference());
        }
        return new WebhookAck(true);
    }

    /**
     * Mock-gateway simulator: stands in for the parent paying on the checkout page and the
     * provider then calling our webhook. Only exists while the mock gateway is active.
     */
    @RestController
    @RequestMapping("/api/v1/payments")
    @ConditionalOnProperty(name = "school.payments.gateway", havingValue = "mock", matchIfMissing = true)
    public static class MockSimulatorController {
        private final PaymentGateway gateway;
        private final GatewayPaymentService gatewayPayments;

        public MockSimulatorController(PaymentGateway gateway, GatewayPaymentService gatewayPayments) {
            this.gateway = gateway; this.gatewayPayments = gatewayPayments;
        }

        public record CompleteRequest(@NotBlank String reference) { }

        @PostMapping("/mock/complete")
        public Payment complete(@Valid @RequestBody CompleteRequest request) {
            // Exactly what the real provider does: sign the callback, then reconcile.
            String signature = gateway.sign(request.reference(), "success");
            if (!gateway.verifyWebhookSignature(request.reference(), "success", signature)) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Gateway signing failed");
            }
            return gatewayPayments.complete(request.reference());
        }
    }

    private AppUser.UserRole role(Authentication auth) {
        String role = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_")).map(a -> a.substring(5))
                .findFirst().orElseThrow();
        return AppUser.UserRole.valueOf(role);
    }
}

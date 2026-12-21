package edu.northstar.school.finance.gateway;

import edu.northstar.school.finance.Invoice;

import java.time.Instant;

/**
 * Abstraction over a payment gateway (Paystack, Flutterwave, Stripe, …).
 * The default {@link MockPaymentGateway} lets the whole checkout → webhook → reconcile
 * flow run in development without real money or external calls; a production adapter
 * only needs to implement this interface and be enabled via {@code school.payments.gateway}.
 */
public interface PaymentGateway {
    String name();

    /** Starts a checkout for the outstanding balance of an invoice. */
    CheckoutSession initiate(Invoice invoice);

    /** Verifies the HMAC signature a gateway sends with its webhook callback. */
    boolean verifyWebhookSignature(String reference, String status, String signature);

    /** Signs a webhook payload — used by the mock gateway's simulator endpoint. */
    String sign(String reference, String status);

    record CheckoutSession(String reference, String redirectUrl, Instant expiresAt) { }
}

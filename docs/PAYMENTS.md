# Payment gateway integration

The finance module supports **online checkout** against unpaid invoices through a
gateway abstraction. The default `mock` gateway runs the whole flow locally without
real money or external calls.

## Flow

1. `POST /api/v1/payments/checkout` `{invoiceId}` (FINANCE/ADMIN, or PARENT for their
   own child's invoice) → creates a `PENDING` payment with a `gateway_reference` and
   returns `{reference, redirectUrl, amount, currency, gateway}`.
   Re-checkout of the same invoice returns the existing pending reference (idempotent).
2. The parent pays on the gateway's hosted page (`redirectUrl`).
3. The gateway calls `POST /api/v1/payments/webhook` `{reference, status, signature}`
   — permitAll, but authenticated by an **HMAC-SHA256 signature** over
   `reference|status` using `school.payments.webhook-secret`. `success` marks the
   payment `PAID` and applies it to the invoice (status → `PARTIALLY_PAID`/`PAID`).
   Duplicate webhook deliveries are safe: completion is idempotent on the reference.

## Mock gateway (development)

- `school.payments.gateway=mock` (default). `MockPaymentGateway` issues `MOCK-*`
  references and signs webhooks exactly like a real provider.
- `POST /api/v1/payments/mock/complete` `{reference}` is the **simulator**: it stands
  in for "parent paid + provider called our webhook". It exists only while the mock
  gateway is active. The UI's "Pay online" buttons call checkout → mock/complete.

## Adding a real provider (Paystack, Flutterwave, Stripe…)

1. Implement `PaymentGateway` (`initiate`, `verifyWebhookSignature`, `sign`) as a new
   bean gated on `school.payments.gateway=<name>`, calling the provider's API with
   keys from a secrets manager.
2. Point the provider's webhook URL at `/api/v1/payments/webhook` and store its
   signing secret in `NORTHSTAR_PAYMENTS_WEBHOOK_SECRET`.
3. Delete/ignore the simulator; it is disabled automatically when the gateway property
   is not `mock`.

## Reconciliation rules

- Receipt numbers for gateway payments are `GW-<reference>` and stay stable across
  retries.
- A `PENDING` payment does not count toward `totalCollected` (only `PAID` sums).
- Cash/manual payments (`POST /api/v1/payments`) are unchanged and remain available to
  FINANCE/ADMIN alongside online checkout.

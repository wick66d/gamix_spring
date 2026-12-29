# Gamix - Digital & In-Game Goods Marketplace

![CI](https://github.com/wick66d/gamix_spring/actions/workflows/ci.yml/badge.svg)

Full-stack marketplace for digital and in-game goods: a **Spring Modulith** modular monolith backend (**Java 21**, **Spring Boot 4**, **PostgreSQL 17**, **Keycloak**) paired with an **Angular 21** frontend in `frontend/`.

Verified sellers publish manual-trade or auto-delivery listings, buyers pay via a pluggable `PaymentGateway` or internal marketplace balance, encrypted delivery codes are handed over on payment, funds move through a double-entry escrow ledger, and disputes/refunds handle delivery failures before payouts.

> **Status:** personal project in active development, not deployed. Payments, refunds, and payouts currently use mock providers.

## Engineering Highlights

- **Enforced Modular Monolith:** 11 Spring Modulith modules whose boundaries and dependency direction are verified on every build (`ModularityTest`).
- **Double-Entry Escrow & Reversal Ledger:** Immutable `LedgerAccount`, `LedgerPosting`, and `LedgerTransfer` records track `ORDER_PAID`, `ORDER_COMPLETED`, and `ORDER_REFUNDED`. Refunds before completion unwind escrow (`SELLER_PENDING` + `PLATFORM_PENDING`); post-completion refunds reverse `SELLER_AVAILABLE` and recognized fee revenue (`COMMISSION_REVENUE`, `BUYER_FEE_REVENUE`).
- **Disputes & Refunds:** Buyers can dispute `IN_FULFILLMENT` or `DELIVERED` orders with state-validated reasons (`LATE_DELIVERY`, `NOT_RECEIVED`, `NOT_AS_DESCRIBED`, `CODE_NOT_WORKING`, `ACCOUNT_RECOVERED`, `OTHER`). Sellers have 48h to accept or contest before `DisputeDeadlineJob` auto-resolves for the buyer. Admin seller-win rulings complete delivered orders or return undelivered orders to `IN_FULFILLMENT` with a new `deliverBy` deadline. Failed external refunds can be retried by admins, and unstarted `CONFIRMED` orders auto-refund past `acceptBy`.
- **Concurrency & Idempotency:** Combines JPA `@Version` optimistic locking, PostgreSQL `PESSIMISTIC_WRITE` row locks (inventory, seller balances, refund retries), UUID `Idempotency-Key` headers on payment/payout/admin-refund endpoints, and deterministic keys for system and dispute refunds.
- **Encrypted Auto-Delivery Codes:** Delivery secrets are encrypted at rest with **AES-256-GCM** (random 12-byte IV, `v1:` format) and deduplicated via **HMAC-SHA256** fingerprints. Reveal responses enforce `Cache-Control: no-store`.
- **Read-Side Search Projections:** The `search` module maintains query-optimized catalog tables updated from `store` domain events, plus a full `SearchProjectionRebuilder`.
- **Deterministic Time & Scheduled Jobs:** Injected `java.time.Clock` (tested with `MutableClock`) drives order payment expiration, `acceptBy` auto-refunds, auto-completion (24h auto-delivery / 72h manual), payment timeouts, and 48h dispute deadlines.

## Architecture & Modules

Each direct sub-package of `com.wick66d.gamix_spring` is a Spring Modulith module. Cross-module calls use base-package interfaces, synchronous `@EventListener` events, or `@NamedInterface` packages.

```mermaid
flowchart LR
    dispute --> order
    dispute --> payment
    payment --> order
    payment --> ledger
    payment --> seller
    payout --> ledger
    payout --> seller
    ledger --> order
    order --> store
    store --> seller
    store --> identity
    seller --> identity
    search --> store
```

| Module | Responsibilities |
|---|---|
| `identity` | OAuth2 Resource Server security, Keycloak JWT role mapping, automatic user provisioning (`UserProvisioningFilter`), `UserDirectory` |
| `seller` | Seller onboarding (`DRAFT`, `PENDING_REVIEW`, `VERIFIED`, `REJECTED`, `SUSPENDED`), admin verification, `SellerEligibility` |
| `store` | Catalog (`Product`, `Category`, `Platform`, `Region`), listing moderation/lifecycle, inventory reservations, encrypted delivery codes, minimum price floors |
| `order` | Order state machine (including `DISPUTED`, `REFUND_PENDING`, `REFUNDED`), audit history, category fee policy, `acceptBy`/`deliverBy` deadlines, expiration & auto-complete jobs |
| `payment` | External and internal-balance payments, `PaymentGateway` port (mock adapter), full refunds (`Refund`, `OrderRefunds`), admin retry & post-completion refunds, payment timeout & `acceptBy` expiration jobs |
| `dispute` | Buyer dispute opening, seller accept/contest, admin resolution, `DisputeDeadlineJob` for unanswered disputes |
| `ledger` | Double-entry accounts, postings, and transfers; `ORDER_PAID`, `ORDER_COMPLETED`, and `ORDER_REFUNDED` handlers; balance holds, settlements, releases, and debits |
| `payout` | Seller withdrawals (`PayoutGateway` port, idempotent starts, hold/settle/release coordination with `ledger`) |
| `search` | Public read-side catalog projections updated from `store` events, plus full rebuilder |
| `shared` / `exception` | Shared `Currency`, domain exceptions, `GlobalExceptionHandler` |

## Core Flows

1. **Purchase & Fulfillment:** Buyer orders (`/orders/buy-now`) reserving stock -> pays externally (`/payments/orders/{orderId}`) or from balance (`/payments/orders/{orderId}/balance`) with `Idempotency-Key`. Auto-delivery orders assign encrypted codes immediately; manual-trade orders move through `CONFIRMED` -> `IN_FULFILLMENT` -> `DELIVERED` -> `COMPLETED` (manual or auto-completed).
2. **Disputes & Refunds:**
   - Unstarted `CONFIRMED` orders past `acceptBy` are automatically refunded by `OrderAcceptByExpirationJob`.
   - Buyers can open a dispute (`/orders/{orderId}/dispute`) during `IN_FULFILLMENT` or `DELIVERED`; seller accepts (triggers refund), ignores past 48h (auto-refund), or contests for admin review (`/admin/disputes/...`).
   - Balance refunds settle immediately back to the buyer's available balance; external refunds go through `PaymentGateway.refund()`, with admin retry (`/admin/refunds/orders/{orderId}/retry`) if a provider fails. Admins can also refund completed orders (`/admin/refunds/orders/{orderId}`).
3. **Onboarding & Catalog:** Users apply to become sellers -> admins verify -> sellers publish listings -> `store` events sync `search`.
4. **Payouts:** Verified sellers withdraw (`/payout/start`) with `Idempotency-Key` -> `ledger` locks `SELLER_AVAILABLE` (`FOR UPDATE`) and holds funds in `SELLER_PAYOUT_PENDING` -> settled on success or released on failure.

## Tech Stack & Testing

- **Backend:** Java 21, Spring Boot 4.0.8, Spring Modulith 2.1.1, Spring Security (OAuth2/OIDC), PostgreSQL 17, Hibernate (`ddl-auto: validate`), Flyway (33 migrations), MapStruct, Lombok, Actuator.
- **Frontend (`frontend/`):** Angular 21, `oidc-client-ts`, Vitest - buyer, seller, and admin views proxying `/api` to the backend.
- **Auth & Infra:** Keycloak with a preconfigured local `gamix` realm and custom login theme in `docker/keycloak`.
- **Verification (GitHub Actions CI):**
  - Backend: **49 test classes (510+ tests)** across pure domain unit tests, Mockito service tests, `@WebMvcTest` slices, `@SpringBootTest` + Testcontainers PostgreSQL 17 integration/invariant tests, `SellerBalancesConcurrencyTest` (`@RepeatedTest(20)`), and `ModularityTest`.
  - Frontend: **15 Vitest spec files** + production `ng build`.

## Running Locally

**Prerequisites:** Java 21, Docker (for Postgres, Keycloak, and Testcontainers), Node 24 (only if running the frontend).

```bash
# 1. Start PostgreSQL 17 (:5432) and Keycloak (:8085, auto-imports gamix realm)
docker compose up -d

# 2. Run backend (local profile enables seeding, search sync, mock gateways)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local      # Windows: mvnw.cmd ...

# 3. Optional: run Angular frontend (:4200, proxies /api -> :8080)
cd frontend && npm ci && npm start
```

**Run full verification:**

```bash
./mvnw verify                                   # Windows: mvnw.cmd verify
./mvnw test -Dtest=ModularityTest               # Module boundaries only
cd frontend && npm test -- --watch=false        # Frontend tests
```

**Profiles:** `application.yaml` holds shared defaults (fees, minimum prices, order/dispute windows, `ddl-auto: validate`); `application-local.yaml` configures local Docker/mock gateways; `application-prod.yaml` reads DB, JWT, gateway, and AES/HMAC keys from environment variables.

## Roadmap

- [ ] Real payment, refund, and payout gateway adapter implementing `PaymentGateway` / `PayoutGateway`
- [ ] Partial refund support if needed alongside full refunds

## License

All rights reserved. Shared for portfolio review only. See [LICENSE.md](LICENSE.md).

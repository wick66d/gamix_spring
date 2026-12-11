# Gamix — Digital & In-Game Goods Marketplace Backend

Backend service for a digital and in-game goods marketplace built as a **Spring Modulith** modular monolith using **Java 21**, **Spring Boot 4**, **PostgreSQL 17**, and **Keycloak**.

Verified sellers publish listings for digital or in-game goods, buyers purchase through a pluggable `PaymentGateway` (currently a mock provider) or their internal marketplace balance, auto-delivery listings hand over encrypted digital codes upon payment, and funds move through a double-entry escrow ledger before seller payouts.

---
> **Status:** personal project in active development. Not deployed. Payments and payouts use mock providers.
---

## Key Engineering Highlights

- **Enforced Modular Architecture.** Boundaries and dependency direction are verified automatically on every build via Spring Modulith (`ModularityTest`).
- **Persistence & Testing.** Schema managed via **Flyway migrations**, backed by **350+ automated tests** across 36 test classes using real PostgreSQL 17 containers (Testcontainers) in GitHub Actions CI.
- **Double-Entry Escrow Ledger.** Clearing, pending escrow, available seller balances, fee revenue, and pending payouts as immutable transfers (`LedgerAccount`, `LedgerPosting`, `LedgerTransfer`). Integration tests verify zero-sum accounting invariants across multi-step lifecycles.
- **Concurrency & Idempotency.** Combines JPA optimistic locking (`@Version`), PostgreSQL row-level pessimistic locking (`PESSIMISTIC_WRITE`), and UUID `Idempotency-Key` headers on payment and payout endpoints. Verified by a repeated concurrent race test (`SellerBalancesConcurrencyTest`).
- **Encrypted Auto-Delivery Codes.** Digital delivery secrets are encrypted at rest with **AES-256-GCM** (random 12-byte IV, versioned `v1:` format) and deduplicated via deterministic **HMAC-SHA256** fingerprints without storing plaintext secrets. Reveal responses enforce `Cache-Control: no-store`.
- **Read-Side Search Projections.** Decoupled `search` module maintains query-optimized catalog projections updated from `store` domain events, with a full projection rebuilder (`SearchProjectionRebuilder`).
- **Deterministic Time & Scheduled Workflows.** Injects `java.time.Clock` across all domain/service code (tested via `MutableClock`) to drive order payment expiration, delivery auto-completion windows (24h auto-delivery / 72h manual trade), and payment timeout jobs.

---

## Architecture & Module Boundaries

Each direct sub-package under `com.wick66d.gamix_spring` is a Spring Modulith module. Cross-module calls go strictly through base-package interfaces/events or explicit `@NamedInterface` packages.

```mermaid
flowchart LR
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
| `identity` | OAuth2 Resource Server security config, Keycloak JWT role mapping, automatic local user provisioning (`UserProvisioningFilter`), `UserDirectory` |
| `seller` | Seller onboarding lifecycle (`DRAFT`,`PENDING_REVIEW`, `VERIFIED`, `REJECTED`, `SUSPENDED`), admin verification, `SellerEligibility` |
| `store` | Catalog (`Product`, `Category`, `Platform`, `Region`), listing lifecycle & moderation, inventory reservations, encrypted delivery codes, minimum price policy |
| `order` | Order state machine, audit status history, configurable category fee policy, expiration & auto-complete scheduled jobs |
| `payment` | External checkout & internal balance payments, `PaymentGateway` abstraction (`mock` provider for local/test), idempotency key enforcement, payment expiration job |
| `ledger` | Double-entry accounts, postings, and transfers; synchronous order event handlers (`ORDER_PAID`, `ORDER_COMPLETED`); seller balance holds, settlements, releases, and balance debits |
| `payout` | Seller withdrawal lifecycle (`PayoutGateway` abstraction, idempotent starts, hold/settle/release coordination with `ledger`) |
| `search` | Public read-side catalog projections (`SearchProduct`, `SearchListing`, etc.), event projection handlers, full catalog rebuilder |
| `shared` / `exception` | Shared `Currency` value type, domain exceptions, centralized `GlobalExceptionHandler` |

---

## Core Workflows

1. **Seller Onboarding & Listing Publication:** Users apply to become sellers → admins verify profiles → verified sellers create draft listings and submit listings for moderation/publication → `store` emits events updating `search` projections.
2. **Purchase & Payment:** Buyer places an order (`/orders/buy-now`) which reserves listing inventory → pays via external gateway (`/payments/orders/{orderId}`) or internal balance (`/payments/orders/{orderId}/balance`) with an `Idempotency-Key`.
3. **Fulfillment & Settlement:**
   - **Auto-delivery:** Reserved encrypted codes are assigned immediately upon payment; buyer reveals codes via `POST /orders/{orderId}/delivery`.
   - **Manual trade:** Seller starts fulfillment and marks delivered; buyer confirms delivery (or `OrderAutocompleteJob` completes it after the configured window).
   - **Ledger:** `OrderPaidEvent` moves funds into `SELLER_PENDING` + `PLATFORM_PENDING` escrow; `OrderCompletedEvent` releases net earnings to `SELLER_AVAILABLE` and recognizes platform fee revenue.
4. **Seller Payout:** Verified seller requests withdrawal (`/payout/start`) with `Idempotency-Key` → `ledger` locks `SELLER_AVAILABLE` row (`FOR UPDATE`) and moves funds to `SELLER_PAYOUT_PENDING` → settled to `PROVIDER` on success or released back to `SELLER_AVAILABLE` on failure.

---

## Design Decisions

- **Modular monolith over microservices.** Started with RabbitMQ + an outbox between services;
  replaced it with Spring Modulith events once the operational cost outweighed the benefit
  for a single-team project. Module boundaries are still enforced by tests.
- **Identity entities exposed as a named interface.** `store` and `seller` keep JPA associations
  to `User` instead of raw IDs; revisit if `identity` ever becomes a separate service.
- **Synchronous event listeners.** Ledger postings run in the publisher's transaction,
  so an order can't be marked paid without its ledger entries.

---

## Tech Stack

- **Language & Framework:** Java 21, Spring Boot 4.0.8, Spring Modulith 2.1.1, Spring Security (OAuth2 Resource Server)
- **Data & Migrations:** PostgreSQL 17, Spring Data JPA / Hibernate (`ddl-auto: validate`), Flyway (23 migrations)
- **Identity Provider:** Keycloak (preconfigured local dev realm & theme in `docker/keycloak`)
- **Utilities:** MapStruct 1.5.5, Lombok, Spring Boot Actuator
- **Testing & CI:** JUnit 5, Mockito, `@WebMvcTest` / MockMvc, Testcontainers (PostgreSQL 17), GitHub Actions

---

## Testing Strategy

The test suite contains **36 test classes (350+ test methods)** covering five layers:

| Layer | Examples | Setup |
|---|---|---|
| Domain Unit | `OrderTest`, `ListingTest`, `PaymentTest`, `PayoutTest`, `SellerTest`, `DeliverySecretCipherTest`, `FeePolicyInvariantTest` | Pure JUnit 5 (no Spring context) |
| Service Unit | `OrderServiceTest`, `PaymentServiceTest`, `PayoutServiceTest`, `ListingServiceTest`, `SellerProfileServiceTest` | JUnit 5 + Mockito |
| Controller Slice | `ListingSellerControllerTest`, `ListingAdminControllerTest`, `SellerProfileControllerTest`, `AdminSellerProfileControllerTest` | `@WebMvcTest` + MockMvc + Security |
| Integration & Invariants | `PaymentWorkflowIntegrationTest`, `BalancePaymentIntegrationTest`, `AutoDeliveryIntegrationTest`, `LedgerInvariantIntegrationTest`, `PayoutServiceIntegrationTest`, `DeliveryCodeIntegrationTest`, `SearchProjectionRebuilderIntegrationTest` | `@SpringBootTest` + Testcontainers PostgreSQL 17 |
| Concurrency & Architecture | `SellerBalancesConcurrencyTest` (`@RepeatedTest(20)` racing threads), `ModularityTest` | Testcontainers / Spring Modulith |

---

## Running Locally

![CI](https://github.com/wick66d/gamix_spring/actions/workflows/ci.yml/badge.svg)

### Prerequisites
- Java 21
- Docker (required for local Postgres/Keycloak and for Testcontainers integration tests)

### 1. Start Local Infrastructure
```bash
docker compose up -d
```
This starts:
- PostgreSQL 17 on `localhost:5432` (`store_db`)
- Keycloak on `http://localhost:8085` (automatically imports the `gamix` dev realm)

### 2. Run the Application (`local` profile)
```bash
# Linux / macOS
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Windows
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local
```
The `local` profile enables catalog seeding, startup search projection sync, and mock payment/payout providers.

### 3. Run the Full Verification Suite
```bash
# Linux / macOS
./mvnw verify

# Windows
mvnw.cmd verify
```
Run only module boundary checks:
```bash
./mvnw test -Dtest=ModularityTest
```

---

## Configuration Profiles

- `application.yaml`: Shared defaults (fee rates, minimum price floors, auto-complete windows, `ddl-auto: validate`, error stacktraces disabled).
- `application-local.yaml`: Local development defaults (Docker Postgres/Keycloak, dev-only encryption keys, mock payment/payout gateways).
- `application-prod.yaml`: Externalizes all database credentials, JWT issuer/JWKS URIs, gateway providers, and AES/HMAC keys via environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_ISSUER_URI`, `JWT_JWK_SET_URI`, `PAYMENT_PROVIDER`, `PAYOUT_PROVIDER`, `GAMIX_DELIVERY_ENCRYPTION_KEY`, `GAMIX_DELIVERY_FINGERPRINT_KEY`).

---

## Roadmap / In Progress

- [ ] Buyer disputes and full/partial refund workflow (ledger reversal + order state transitions)
- [ ] Real payment & payout gateway adapter alongside the existing `PaymentGateway` / `PayoutGateway` ports

---

## License
All rights reserved. Shared for portfolio review only. See [LICENSE](LICENSE).

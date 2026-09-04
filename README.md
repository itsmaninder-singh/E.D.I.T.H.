# E.D.I.T.H. — Emergency/encrypted Decentralized Intelligent Transaction Hub
#Offline upi-backend


A Spring Boot backend for a UPI-style payment system that keeps working even when the sender or
receiver has no internet connection. Payments are signed and hybrid-encrypted on the sender's side,
relayed hop-by-hop across a simulated device mesh (or handed over as a QR code), and settled the
moment any device in the chain reaches connectivity.

Built as a from-scratch learning project — every design decision below was made deliberately, and
the README says so where it matters.

---

## What this is

Two people in a basement with zero signal should still be able to send money to each other, with
that payment settling safely once *either* phone reconnects — without trusting whichever stranger's
device happened to relay the packet in between.

This repo is the backend that makes that possible: authentication, wallets, a transaction engine,
an offline payment engine with real hybrid encryption, fraud detection, reconciliation, and a full
admin/audit layer — all in a single, readable Spring Boot MVC codebase.

---

## Features

**Core banking**
- JWT auth (access + refresh tokens), BCrypt password hashing, role-based access control
- Wallets with daily spending limits, freeze/unfreeze, optimistic locking
- UPI ID (VPA) registration
- Idempotent transaction engine — safe under concurrent duplicate submissions, backed by a database
  unique constraint (not just an in-memory guard)

**Offline payment engine**
- Hybrid RSA-2048 + AES-256-GCM envelope encryption — a payment is encrypted for the *server's*
  public key, so relaying devices can carry it without ever being able to read it
- Ciphertext-hash idempotency and a replay-protection freshness window
- A Bluetooth-mesh simulator (gossip rounds, bridge-node uploads) for demoing the full offline flow
  without needing real BLE hardware
- A QR-code fallback transport for the same encrypted packets, with both camera-scan and
  paste-to-submit paths

**Safety & operations**
- Rule-based fraud detection (transaction velocity, large-amount thresholds) with automatic wallet
  freeze and alerting
- Full audit trail (logins, payments, admin actions, fraud events)
- A reconciliation engine that recomputes every wallet's balance from its transaction history on a
  schedule and flags drift
- Admin APIs: transaction search, reverse, user blacklist, fraud alert review, audit log viewer
- Analytics: daily volume, top senders, success rate, average payment, peak hour
- Live WebSocket push for balance and wallet-status changes
- Favorite contacts, CSV transaction export

**Production-adjacent**
- Flyway-managed schema, environment-based config profiles (`dev` / `prod`), Dockerfile,
  `docker-compose.yml`, per-request rate limiting

---

## Tech stack

Java 21 · Spring Boot 3.5 · Spring Security · Spring Data JPA · PostgreSQL · Flyway · JJWT ·
WebSocket (STOMP over SockJS) · Maven

---

## Architecture

Deliberately a **single-module, layered MVC** project (`Controller → Service → Repository → Entity`)
rather than a hexagonal/multi-module split. That's a considered choice, not a shortcut: this project
doubles as a learning vehicle for Spring Boot fundamentals, and a flatter structure is easier to read
top-to-bottom and easier to defend line-by-line in an interview.

```
com.upi.simple
├── controller/    REST endpoints
├── service/       business logic — this is where the interesting decisions live
├── repository/    Spring Data JPA interfaces
├── entity/        JPA entities (e.g. Wallet.debit()/.credit() enforce balance & limit rules directly)
├── dto/           request/response records
├── security/      JWT issuing/validation, auth filter, rate limiting
├── crypto/        the hybrid RSA+AES envelope encryption
├── mesh/          the Bluetooth-mesh simulator
├── config/        SecurityConfig, DemoDataSeeder, WebSocketConfig, ReconciliationScheduler
└── exception/     a flat exception hierarchy + a single GlobalExceptionHandler
```

Some specific decisions worth knowing about if you're reading the code:

- **Idempotency is enforced at the database, not in memory.** Payment submission first attempts to
  `saveAndFlush` the transaction row; a unique-constraint violation is the *actual* signal that a
  concurrent duplicate won the race, not a `ConcurrentHashMap` guess. An earlier in-memory-only
  version had a real race window between the guard and the DB write — the DB-constraint approach
  closes it.
- **Fraud detection and notifications hook into one place** — `PaymentService.settle()` — so both
  the online payment path and the offline mesh/QR path get the same checks for free, instead of
  duplicating the logic per entry point.
- **`Wallet.openingBalance`** exists specifically so the reconciliation engine has a correct baseline
  for demo-seeded accounts (which start with a balance but no transaction history to derive it from)
  — without it, reconciliation would flag every seeded account as a false-positive mismatch on day one.

---

## Getting started

**Prerequisites:** Java 21, Maven, Docker Desktop (for PostgreSQL).

```bash
docker compose up -d          # starts Postgres
mvn clean install
mvn spring-boot:run
```

Swagger UI: `http://localhost:8080/swagger-ui.html`

### Demo accounts

Seeded automatically on first startup — no manual registration needed to try things out:

| Email | Password | Role | VPA | Starting balance |
|---|---|---|---|---|
| alice@demo.com | demo1234 | USER | alice@demo | ₹5,000 |
| bob@demo.com | demo1234 | USER | bob@demo | ₹1,000 |
| carol@demo.com | demo1234 | USER | carol@demo | ₹2,500 |
| admin@demo.com | demo1234 | ADMIN | admin@demo | ₹0 |

---

## API overview

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `/login`, `/refresh` |
| Wallet | `GET /api/wallets/me` |
| UPI IDs | `POST /api/upi-ids` |
| Payments | `POST /api/payments`, `GET /api/payments/{id}`, `GET /api/payments/export` |
| Contacts | `POST/GET/DELETE /api/contacts` |
| Offline engine | `GET /api/offline/server-key`, `POST /api/offline/packets` (real ingest endpoint) |
| Offline demo (mesh) | `POST /api/offline/demo/send`, `/mesh/gossip`, `/mesh/flush`, `/mesh/reset` |
| Offline demo (QR) | `POST /api/offline/demo/build-packet` |
| Admin | wallet freeze/unfreeze/blacklist, transaction search/reverse, fraud alerts, audit logs, reconciliation |
| Analytics | daily volume, top users, success rate, average payment, peak hour |

`/api/offline/**` is intentionally public (no JWT) — a relaying device has no user session of its
own; authenticity comes from the encrypted payload itself, not a bearer token.

---

## Testing

```bash
mvn test
```

Includes concurrency tests that fire multiple simultaneous duplicate submissions (both online
payments and offline mesh packets) at the same idempotency key and assert the money moves exactly
once — the actual scenario the database-constraint design above exists to survive.

---

## What's deliberately out of scope

- **No real Bluetooth (BLE) hardware integration.** The mesh simulator proves the encryption,
  idempotency, and settlement logic end-to-end without needing a native mobile app. A real BLE
  client (Android/iOS) would be a separate project talking to the same `/api/offline/packets`
  endpoint.
- **No Kafka/Redis.** Notifications and idempotency use in-process mechanisms (WebSocket push,
  a database unique constraint) that are correct at this scale; swapping in Redis-backed
  idempotency or Kafka-based events would be a natural next step, not a missing requirement.

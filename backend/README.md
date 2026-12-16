# Wallet Service

A backend for digital wallets, built to practise the problems that matter in fintech systems: **security, money handling, concurrency, idempotency, and reliable events**.

The project is built in phases. This repository currently contains **Phase 1**.

## Tech stack
Java 17 · Spring Boot 3 · Spring Security (JWT, resource server) · Spring Data JPA · H2 · JUnit 5 · Mockito · MockMvc · GitHub Actions

## Phase 1 features

- **Registration and login** with BCrypt-hashed passwords and signed JWT access tokens (HS256, 1 hour expiry).
- **Role-based tokens**: the token carries a `roles` claim that is mapped to Spring authorities.
- **One wallet per user**, created in the same transaction as the account.
- **Deposits** with a history of every change (an append-only transaction table with the balance after each entry).
- **Safe concurrency**: wallets use optimistic locking (`@Version`), so two simultaneous updates can never silently overwrite each other.
- **Consistent errors** using RFC 7807 problem details.

## API

| Method | URL | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | none | Create an account and its wallet (201) |
| POST | `/api/auth/login` | none | Returns a bearer token (200) |
| GET | `/api/wallets/me` | token | Current wallet and balance |
| POST | `/api/wallets/me/deposit` | token | Add money (`{"amount": 100.50}`) |
| GET | `/api/wallets/me/transactions` | token | History, newest first |

Errors: 400 validation, 401 missing or invalid token or wrong credentials, 409 duplicate email or concurrent update.

## Run locally

Requirements: Java 17 and Maven.

```bash
mvn spring-boot:run
```

Set `JWT_SECRET` (at least 32 characters) in any real environment. A development default is used otherwise.

## Try it

```bash
# register and log in
curl -i -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"email":"sai@example.com","password":"password123","fullName":"Sai"}'

TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"sai@example.com","password":"password123"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['accessToken'])")

# use the wallet
curl -X POST localhost:8080/api/wallets/me/deposit -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"amount": 250.75}'
curl localhost:8080/api/wallets/me -H "Authorization: Bearer $TOKEN"
curl localhost:8080/api/wallets/me/transactions -H "Authorization: Bearer $TOKEN"
```

## Tests

```bash
mvn test
```

- Unit tests for the wallet and auth services (Mockito).
- Full-stack tests with real security and a real JWT flow: login, deposits, unauthorised access, validation errors, and users being unable to see each other's wallets.
- A **concurrency test** that fires simultaneous deposits at one wallet and checks the final balance equals exactly the accepted deposits, so a lost update would fail the build.

## Design decisions

- **BigDecimal for money**, stored as `DECIMAL(19,2)`. Floating point is never used for amounts, and requests with more than 2 decimal places are rejected.
- **The user id comes from the token, never from the request.** All wallet endpoints use `/me`, so there is no way to ask for someone else's wallet.
- **Same error for unknown email and wrong password** on login, so attackers cannot discover which emails have accounts.
- **Self-registration can only create `USER` accounts.** Admin accounts must be created another way.
- **Optimistic locking over database locks** for deposits: contention on one wallet is rare, and a conflict is returned as a 409 for the client to retry.
- **Stateless security**: no sessions or cookies, so CSRF protection is disabled on purpose.
- **Wallet stores `userId` instead of a JPA relation** to keep the two areas decoupled.

## Roadmap

| Phase | Scope |
|---|---|
| 1 (done) | Users, JWT security, wallets, deposits, history, tests |
| 2 | Transfers between wallets with a double-entry ledger, `Idempotency-Key` header, deadlock-safe locking |
| 3 | Kafka events for completed and failed transfers, transactional outbox, notification consumer |
| 4 | Redis rate limiting, circuit breaker around a mock fraud check, metrics and health checks, PostgreSQL + Flyway, Docker Compose |
| 5 | Testcontainers integration tests, load test of concurrent transfers, final README with diagrams |

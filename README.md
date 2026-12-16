# Wallet Platform

A full-stack digital wallet: a **Spring Boot** backend and a **React + TypeScript** frontend. It is built to practise the problems that matter in fintech systems: authentication, money handling, concurrency, idempotency, and reliable events.

The project is built in phases. This repository currently contains **Phase 1**.

```
wallet-platform/
├── backend/    Spring Boot 3, Java 17, JWT security, JPA
└── frontend/   React 18, TypeScript, Vite, React Router, Vitest
```

## Architecture

```mermaid
flowchart LR
    Browser["React app (Vite)"] -->|"/api, Bearer JWT"| API["Spring Boot API"]
    API --> Security["Spring Security: JWT check"]
    Security --> Controllers --> Services --> Repos["JPA repositories"]
    Repos --> DB[("H2 database")]
```

In development the Vite dev server forwards `/api` requests to the backend, so the browser talks to a single origin and no CORS setup is needed.

## Features (Phase 1)

**Backend**
- Registration and login with BCrypt-hashed passwords and signed JWT access tokens
- One wallet per user, created in the same transaction as the account
- Deposits with an append-only transaction history
- Optimistic locking (`@Version`) so simultaneous updates are never silently lost
- Consistent RFC 7807 error responses

**Frontend**
- Register, login, and a protected dashboard
- Balance, deposit form with validation, and transaction history table
- Session handling: the token survives a page refresh, and an expired token logs the user out with a message
- Accessible forms (labels, `aria-invalid`, `role="alert"`)

## Run locally

Requirements: Java 17, Maven, Node 20+.

```bash
# terminal 1: backend on http://localhost:8080
cd backend
mvn spring-boot:run

# terminal 2: frontend on http://localhost:5173
cd frontend
npm install
npm run dev
```

Open http://localhost:5173, create an account, and add some money.

## Tests

```bash
cd backend && mvn test        # unit tests, full-stack security tests, concurrency test
cd frontend && npm test       # component and flow tests with React Testing Library
```

CI runs both on every push (`.github/workflows/ci.yml`).

## Frontend design notes

| Concept | Where |
|---|---|
| Context API for global state | `auth/AuthContext.tsx` (token, login, logout) with `useMemo` / `useCallback` to avoid needless re-renders |
| Custom hook | `hooks/useWallet.ts` (loading, error, parallel requests with `Promise.all`) |
| Routing and route protection | `App.tsx`, `auth/ProtectedRoute.tsx` (redirects to `/login` and returns the user afterwards) |
| Code splitting | `React.lazy` + `Suspense` for the dashboard (it builds into its own chunk) |
| Controlled forms and validation | `pages/RegisterPage.tsx`, `pages/DashboardPage.tsx` (browser checks first, server errors shown per field) |
| Central API layer | `api/client.ts` (one place for headers, error parsing, 401 handling) |
| Accessibility | `components/TextField.tsx` |
| Testing | `src/test/*.test.tsx` (user-centred queries, mocked `fetch`, whole flows rendered through the router) |

**Trade-off:** the token is kept in `sessionStorage`, which is simple but readable by any script on the page (XSS). A production app would use an `httpOnly` cookie or a backend-for-frontend instead.

## Backend design notes

See [`backend/README.md`](backend/README.md) for money handling, locking, and security decisions.

## Roadmap

| Phase | Scope |
|---|---|
| 1 (done) | Users, JWT security, wallets, deposits, history, React UI, tests |
| 2 | Transfers between wallets with a double-entry ledger, `Idempotency-Key` header, deadlock-safe locking, transfer screen |
| 3 | Kafka events for completed and failed transfers, transactional outbox, notification consumer |
| 4 | Redis rate limiting, circuit breaker around a mock fraud check, metrics and health checks, PostgreSQL + Flyway, Docker Compose |
| 5 | Testcontainers integration tests, load test of concurrent transfers, final diagrams and write-up |

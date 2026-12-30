# Panel Q&A Bank — Phase 13

## Architecture
1. **Why `SINGLE_TABLE` inheritance for `Account`, not `JOINED`?** — One `account` table with nullable `overdraft_limit` for savings avoids schema churn across phases.
2. **Why does `BankService` still call `Account.deposit()`?** — Domain classes enforce business rules; JPA entities mirror state via `BankMapper`.
3. **Difference between `BankService` and `JpaBankingService`?** — `BankService` is the facade; `JpaBankingService` handles `@Transactional` + pessimistic locking.
4. **Why two entry points (`Main.java` and `BankApplication.java`)?** — `Main` runs the console UI; `BankApplication` boots Spring Boot.

## Security
5. **Where is the JWT issued and verified?** — Issued in `AuthController` via `JwtService.issue`; verified on every request by `JwtAuthFilter`.
6. **How do you prevent forged tokens?** — HS256 signature verified with `BANK_JWT_SECRET`; tampering yields `401`.
7. **What happens when a token expires?** — `JwtAuthFilter` catches `JwtException`, request stays anonymous → `401` → frontend logs out to `#/login`.
8. **If someone edits `localStorage` role to `ADMIN`, does the backend trust it?** — No; the server checks the signed JWT claim, not `localStorage`.
9. **Why `localStorage` instead of cookies?** — Simpler for this scope; `HttpOnly` + `SameSite=Strict` cookies are a future hardening step.
10. **Is the JWT secret in Git?** — No; `.env.example` has placeholders only, real secrets live in `.env` (gitignored) or env vars.

## Persistence / DB
11. **How do you prevent concurrent transfer corruption?** — `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) locked in deterministic account-number order.
12. **How does transaction rollback work?** — `@Transactional` rolls back both balance updates and transaction inserts if an exception propagates.
13. **How do you prevent N+1 queries?** — `LEFT JOIN FETCH` / `JOIN FETCH` queries in `AccountJpaRepository` and `TransactionJpaRepository`.
14. **What does `@Version` on `AccountEntity` do?** — Optimistic locking; concurrent edits throw `409 CONCURRENT_MODIFICATION`.
15. **Explain idempotency.** — SHA-256 request hash + `Idempotency-Key` stored in `idempotency_key` inside the same DB transaction; retries replay the cached response.
16. **What is `balance_after` for?** — Immutable audit trail recording the account balance after every transaction.

## Testing
17. **How many tests?** — 28 tests (10 Mockito unit tests + 18 Spring Boot MockMvc integration tests on H2).
18. **Do you test security?** — Yes: unauthenticated `401`, bad token `401`, `CUSTOMER`/`TELLER` `403`, allowed `200`.
19. **Do you test idempotency?** — Yes: `transferWithIdempotencyKey_returnsSameResponseOnRetry` verifies a single debit.

## Deployment
20. **Can you deploy on a fresh machine?** — Yes: `docker compose up --build -d` starts MySQL, Spring Boot API, and nginx SPA.
21. **What if MySQL starts slowly?** — Compose healthchecks gate `bankops-api` and `bankops-web` startup.
22. **How would you handle prod migrations?** — Currently `ddl-auto=validate`; Flyway/Liquibase is the next-step upgrade.

## Team / Process
23. **Who wrote what?** — *(Personalize with team member names and roles.)*
24. **What was the hardest phase?** — Phase 9 (JPA migration) while keeping Phase 1–3 domain rules intact via `Account.rehydrate()`.
25. **What would you do differently?** — Move idempotency to an interceptor, use `JOINED` inheritance if normalized schema is prioritized, and add Testcontainers for real MySQL CI tests.

# OOP Bank — Banking Operations Portal

Full-stack banking app: **Spring Boot 3.3.5** REST API + **Spring Security 6 JWT (RBAC)** + **MySQL 8** + responsive **Web Components SPA**.

**Status:** Phases 1–12 complete.

---

## Quick Start (Docker)

```bash
cp .env.example .env
# Edit .env — set MYSQL_ROOT_PASSWORD and BANK_JWT_SECRET (32+ chars)
docker compose up --build -d
docker compose ps
```

Open **http://localhost:8081**

---

## Manual Setup (No Docker)

**Prerequisites:** Java 17+, Maven 3.9+, MySQL 8.

1. Run your SQL schema scripts in MySQL (`schema.sql`, `schema_v4.sql`, `sql/schema_v10.sql`, and ensure `customer.role` includes `TELLER`).
2. Set environment variables and start the app:
   ```powershell
   $env:BANK_DB_PASSWORD = "admin"
   & "C:\Program Files\apache-maven-3.9.16\bin\mvn.cmd" spring-boot:run
   ```
3. Open **http://localhost:8090/**

### Seeded Demo Users (dev/default/test profiles)

| Email | Password | Role |
|---|---|---|
| `admin@bank.local` | `admin123` | `ADMIN` |
| `teller@bank.local` | `teller123` | `TELLER` |
| `alice@mail.com` | `alice123` | `CUSTOMER` |

---

## Run Tests

```bash
mvn clean test
mvn -Dtest=BankServiceTest test
mvn -Dtest=ApiIntegrationTest test
```

Tests run against an in-memory **H2** database (`application-test.properties`) — no MySQL required.

---

## Smoke Test

```bash
BASE_URL=http://localhost:8090 ./scripts/smoke-test.sh
```

See [docs/API.md](docs/API.md) for the complete endpoint reference and RBAC matrix.

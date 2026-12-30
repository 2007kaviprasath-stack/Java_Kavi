# Phase 13 — Project Presentation & Live Demonstration

**No code changes.** Everything is built and running on `http://localhost:8081` (Docker Compose) or `http://localhost:8090` (manual Spring Boot).

## 18-Minute Run-of-Show

| Time | Segment | Presenter | Content |
|---|---|---|---|
| 0:00–1:30 | Intro + problem | Team Lead | Who we are, 1-slide problem, what the stack does |
| 1:30–4:00 | Architecture | Backend Lead | Phase 1→12 journey; layered diagram |
| 4:00–8:00 | DB/API live flow | DB + Backend | Open account → show row in MySQL → show Network tab `POST /api/v1/accounts` → `201` |
| 8:00–11:30 | Auth/RBAC live | Backend/QA | Three logins, one `403` denial, JWT decoded in DevTools |
| 11:30–15:00 | Failure & recovery | QA | Idempotency replay (see `docs/FAILURE_SCENARIO.md`) |
| 15:00–17:00 | Lessons + tech debt | Team | What we'd improve, what's next |
| 17:00–18:00 | Buffer | All | Hand off to panel Q&A |

## Pre-Demo Setup (3 Windows)
1. **Browser:** `http://localhost:8081/` (DevTools → Network tab open, *Preserve log* checked, logged-out state)
2. **Terminal:** `scripts/demo-scratch.sh` ready
3. **MySQL:** `USE bank;` ready

## Seeded Logins
- **ADMIN:** `admin@bank.local` / `admin123`
- **TELLER:** `teller@bank.local` / `teller123`
- **CUSTOMER:** `alice@mail.com` / `alice123`

# API Reference — OOP Bank

Base path: `/api/v1`. All endpoints except health and auth require:
`Authorization: Bearer <jwt>` (obtained from `POST /api/v1/auth/login`).

## Common Shapes

**Error payload (`4xx` / `5xx`):**
```json
{ "code": "ACCOUNT_NOT_FOUND", "message": "Account not found: ACC9999", "field": "accountNumber" }
```

**Paged response envelope:**
```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 42,
  "totalPages": 3,
  "first": true,
  "last": false
}
```

## Endpoints & RBAC Matrix

| Endpoint | ADMIN | TELLER | CUSTOMER | Unauth |
|---|---|---|---|---|
| `POST /api/v1/auth/login` | ✓ | ✓ | ✓ | ✓ |
| `POST /api/v1/auth/register` | ✓ | ✓ | ✓ | ✓ |
| `GET /api/health`, `GET /api/v1/health` | ✓ | ✓ | ✓ | ✓ |
| `GET /api/v1/accounts` (paged/filtered) | ✓ | ✓ | ✓ | `401` |
| `GET /api/v1/accounts/{number}` | ✓ | ✓ | ✓ | `401` |
| `GET /api/v1/accounts/{number}/transactions` (paged) | ✓ | ✓ | ✓ | `401` |
| `POST /api/v1/accounts` | ✓ | ✓ | `403` | `401` |
| `PATCH /api/v1/accounts/{number}` | ✓ | ✓ | `403` | `401` |
| `DELETE /api/v1/accounts/{number}` | ✓ | `403` | `403` | `401` |
| `POST /api/v1/accounts/{number}/interest` | ✓ | ✓ | `403` | `401` |
| `POST /api/v1/transactions/deposit` | ✓ | ✓ | `403` | `401` |
| `POST /api/v1/transactions/withdraw` | ✓ | ✓ | `403` | `401` |
| `POST /api/v1/transactions/transfer` (`Idempotency-Key`) | ✓ | ✓ | ✓ | `401` |
| `GET /api/v1/reports/**` | ✓ | ✓ | `403` | `401` |

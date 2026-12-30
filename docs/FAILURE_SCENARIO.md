# Failure & Recovery Scenario — Idempotency Replay

Demonstrates how a retried transfer with the same `Idempotency-Key` returns the cached response with **only one debit** in MySQL.

```bash
BASE_URL=http://localhost:8081

# 1. Login as CUSTOMER
TOKEN=$(curl -s -X POST "$BASE_URL/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@mail.com","password":"alice123"}' \
  | python -c "import sys,json;print(json.load(sys.stdin)['token'])")

# 2. First transfer with Idempotency-Key
KEY="demo-idem-$(date +%s)"
curl -i -X POST "$BASE_URL/api/v1/transactions/transfer" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: $KEY" \
  -H "Content-Type: application/json" \
  -d '{"fromAccount":"ACC1001","toAccount":"ACC1002","amount":100}'

# 3. Retry with the SAME Idempotency-Key -> same response, NO second debit
curl -i -X POST "$BASE_URL/api/v1/transactions/transfer" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: $KEY" \
  -H "Content-Type: application/json" \
  -d '{"fromAccount":"ACC1001","toAccount":"ACC1002","amount":100}'
```

**Verify in MySQL:**
```sql
USE bank;
SELECT key_value, endpoint, created_at, expires_at
FROM idempotency_key ORDER BY created_at DESC LIMIT 5;
```
Expected: **1 row** for that key, and **only 1** debit on `ACC1001`.

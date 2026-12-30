#!/usr/bin/env bash
# Phase 13 — live demo helper commands
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8081}"

echo "=== 1. Health ==="
curl -s "$BASE_URL/api/v1/health"; echo

echo "=== 2. Login as CUSTOMER ==="
CUST_TOKEN=$(curl -s -X POST "$BASE_URL/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@mail.com","password":"alice123"}' \
  | python -c "import sys,json;print(json.load(sys.stdin)['token'])")
echo "Token acquired (len=${#CUST_TOKEN})"

echo "=== 3. RBAC Proof (CUSTOMER -> reports should be 403) ==="
curl -s -o /dev/null -w "HTTP %{http_code}\n" \
  -H "Authorization: Bearer $CUST_TOKEN" \
  "$BASE_URL/api/v1/reports/totals-by-type"

echo "=== 4. Idempotency Replay Demo ==="
KEY="demo-idem-$(date +%s)"
echo "Key: $KEY"
curl -s -X POST "$BASE_URL/api/v1/transactions/transfer" \
  -H "Authorization: Bearer $CUST_TOKEN" \
  -H "Idempotency-Key: $KEY" \
  -H "Content-Type: application/json" \
  -d '{"fromAccount":"ACC1001","toAccount":"ACC1002","amount":100}'; echo
curl -s -X POST "$BASE_URL/api/v1/transactions/transfer" \
  -H "Authorization: Bearer $CUST_TOKEN" \
  -H "Idempotency-Key: $KEY" \
  -H "Content-Type: application/json" \
  -d '{"fromAccount":"ACC1001","toAccount":"ACC1002","amount":100}'; echo

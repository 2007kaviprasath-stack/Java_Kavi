#!/usr/bin/env bash
# Phase 12 — end-to-end smoke test.
# Usage:
#   local dev:      BASE_URL=http://localhost:8090 ./scripts/smoke-test.sh
#   docker-compose: BASE_URL=http://localhost:8081 ./scripts/smoke-test.sh

set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8090}"

pass=0; fail=0

log() { echo -e "\n\033[1;36m▸ $*\033[0m"; }
ok()  { echo -e "  \033[32m✔\033[0m $1"; pass=$((pass+1)); }
bad() { echo -e "  \033[31m✘\033[0m $1"; fail=$((fail+1)); }

require() {
    local expected=$1 got=$2 label=$3
    if [ "$got" = "$expected" ]; then ok "$label ($expected)"; else bad "$label (want $expected, got $got)"; fi
}

http() {
    local method=$1 path=$2 token=${3:-} body=${4:-}
    local args=(-s -o /dev/null -w '%{http_code}' -X "$method" "$BASE_URL$path")
    [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
    [ -n "$body" ]  && args+=(-H 'Content-Type: application/json' -d "$body")
    curl "${args[@]}"
}

json() {
    local method=$1 path=$2 token=${3:-} body=${4:-}
    local args=(-s -X "$method" "$BASE_URL$path")
    [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
    [ -n "$body" ]  && args+=(-H 'Content-Type: application/json' -d "$body")
    curl "${args[@]}"
}

login() {
    local email=$1 pw=$2
    json POST /api/v1/auth/login "" "{\"email\":\"$email\",\"password\":\"$pw\"}" \
        | python -c "import sys,json;print(json.load(sys.stdin)['token'])"
}

log "1. Health"
require 200 "$(http GET /api/health)" "/api/health public"

log "2. Auth required"
require 401 "$(http GET /api/v1/accounts)" "no auth -> 401"
require 401 "$(http GET /api/v1/accounts not-a-jwt)" "bad token -> 401"

log "3. Seed users login"
ADMIN=$(login admin@bank.local admin123)
TELLER=$(login teller@bank.local teller123)
CUST=$(login alice@mail.com alice123)
[ -n "$ADMIN" ]  && ok "admin login"    || bad "admin login"
[ -n "$TELLER" ] && ok "teller login"   || bad "teller login"
[ -n "$CUST" ]   && ok "customer login" || bad "customer login"

log "4. RBAC matrix"
require 200 "$(http GET /api/v1/accounts "$CUST")" "customer read accounts"
require 403 "$(http POST /api/v1/transactions/deposit "$CUST" '{"accountNumber":"x","amount":1}')" "customer deposit denied"
require 403 "$(http DELETE /api/v1/accounts/x "$CUST")" "customer delete denied"
require 403 "$(http GET /api/v1/reports/totals-by-type "$CUST")" "customer reports denied"
require 403 "$(http DELETE /api/v1/accounts/x "$TELLER")" "teller delete denied"
require 200 "$(http GET /api/v1/reports/totals-by-type "$TELLER")" "teller reports allowed"

log "5. Frontend"
require 200 "$(http GET /index.html)" "SPA index.html served"
require 200 "$(http GET /styles/tokens.css)" "tokens.css served"
require 200 "$(http GET /api/bankApi.js)" "bankApi.js served"

echo
echo "════════════════════════════════════════════"
printf "  PASS: %d   FAIL: %d\n" "$pass" "$fail"
echo "════════════════════════════════════════════"
[ "$fail" -eq 0 ] || exit 1

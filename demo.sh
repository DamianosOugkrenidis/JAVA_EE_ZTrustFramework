#!/bin/sh
# Self-contained risk-adaptive demo: injects the four attack signals against the
# risk engine and shows the resulting dynamic decision via OPA. Runs inside Docker.
set -eu

RISK_URL="${RISK_URL:-http://ztrust-risk-java:8080}"
OPA_URL="${OPA_URL:-http://opa:8181}"
FRONTEND="cluster.local/ns/default/sa/frontend-sa"
LEGIT="cluster.local/ns/default/sa/telecom-client"

echo "============================================================"
echo "  ZTrust - self-contained Docker demo"
echo "============================================================"
echo ""

post_signal() {
  curl -s -X POST "$RISK_URL/v1/signals" \
    -H 'content-type: application/json' \
    -d "{\"spiffeId\":\"$FRONTEND\",\"type\":\"$1\",\"source\":\"manual\"}" >/dev/null
  score=$(curl -s "$RISK_URL/v1/risk?spiffe_id=$FRONTEND" | sed -n 's/.*"score":\([0-9.]*\).*/\1/p')
  level=$(curl -s "$RISK_URL/v1/risk?spiffe_id=$FRONTEND" | sed -n 's/.*"level":"\([A-Z]*\)".*/\1/p')
  printf "  signal=%-20s -> score=%-7s level=%s\n" "$1" "$score" "$level"
}

echo "-- reset --"
curl -s -X POST "$RISK_URL/v1/admin/reset" >/dev/null || true

echo "-- inject attack signals (frontend-sa) --"
post_signal privilege_escalation
post_signal lateral_movement
post_signal credential_theft
post_signal recon_scan

echo ""
echo "-- policy decision (OPA ext_authz) --"
decide() {
  curl -s -X POST "$OPA_URL/v1/data/envoy/authz/allow" \
    -H 'content-type: application/json' \
    -d "{\"input\":{\"attributes\":{\"request\":{\"http\":{\"method\":\"$2\",\"path\":\"$3\",\"headers\":{}}},\"source\":{\"principal\":\"$1\"},\"destination\":{\"principal\":\"cluster.local/ns/default/sa/telecom-sa\"}}}}"
}
ATT=$(decide "$FRONTEND" GET /api/nodes)
LEG=$(decide "$LEGIT" GET /api/nodes)
echo "  frontend-sa (attacked)  : $ATT"
echo "  telecom-client (clean)  : $LEG"

case "$ATT" in
  *'"allow":false'*) echo "  RESULT: attacker DENIED (dynamic risk gate) - OK";;
  *) echo "  RESULT: unexpected (attacker not denied)"; exit 1;;
esac
case "$LEG" in
  *'"allow":true'*) echo "  RESULT: legit identity ALLOWED - OK";;
  *) echo "  RESULT: unexpected (legit not allowed)"; exit 1;;
esac

echo ""
echo "Demo complete. Same valid mTLS identity: blocked when risky, allowed when clean."

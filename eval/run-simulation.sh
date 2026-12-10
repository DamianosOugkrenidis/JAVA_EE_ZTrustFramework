#!/usr/bin/env bash
set -euo pipefail
URL="${ZTRUST_URL:-http://localhost:8080}"
FRONTEND="${FRONTEND:-cluster.local/ns/default/sa/frontend-sa}"
STEP="${STEP:-3}"

show_risk() {
  curl -s "$URL/v1/risk?spiffe_id=$1" | head -c 400
  echo
}

echo "=== Live risk simulation for $FRONTEND ==="
echo "Baseline:"
show_risk "$FRONTEND"
sleep "$STEP"

echo "Injecting credential_theft signal ..."
curl -s -X POST "$URL/v1/signals" -H 'content-type: application/json' \
  -d "{\"spiffeId\":\"$FRONTEND\",\"type\":\"credential_theft\",\"source\":\"simulation\"}" >/dev/null
show_risk "$FRONTEND"
sleep "$STEP"

echo "Injecting lateral_movement signal ..."
curl -s -X POST "$URL/v1/signals" -H 'content-type: application/json' \
  -d "{\"spiffeId\":\"$FRONTEND\",\"type\":\"lateral_movement\",\"source\":\"simulation\"}" >/dev/null
show_risk "$FRONTEND"

echo "Risk summary:"
curl -s "$URL/v1/risk/summary"
echo

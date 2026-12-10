#!/usr/bin/env bash
set -euo pipefail
URL="${ZTRUST_URL:-http://localhost:8080}"
BENIGN="${BENIGN:-200}"
ATTACK="${ATTACK:-100}"
DURATION="${DURATION:-90}"
AGGREGATION="${AGGREGATION:-saturating}"
QUARANTINE="${QUARANTINE:-300}"

echo "Calling $URL/v1/eval/run ..."
curl -s -X POST "$URL/v1/eval/run" -H 'content-type: application/json' \
  -d "{\"benign\":$BENIGN,\"attack\":$ATTACK,\"duration\":$DURATION,\"aggregation\":\"$AGGREGATION\",\"quarantine\":$QUARANTINE}"
echo

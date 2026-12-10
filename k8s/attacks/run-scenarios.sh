#!/usr/bin/env bash
# Runs the ZTrust attack scenarios from the compromised-identity pod.
#   ./run-scenarios.sh                 # Falco mode (real OS commands)
#   ./run-scenarios.sh --inject        # also inject the matching signals
#   ./run-scenarios.sh --inject --only 2   # single scenario
#   INJECT=1 ./run-scenarios.sh        # env-var form (back-compat)
set -uo pipefail

NS="${NS:-default}"
ATTACKER="${ATTACKER:-deploy/zt-attacker}"
TARGET="${TARGET:-http://ztrust-telecom.default.svc.cluster.local:5001/api/nodes}"
FRONTEND="${FRONTEND:-cluster.local/ns/default/sa/frontend-sa}"
RISK_URL="${RISK_URL:-http://ztrust-risk-java.risk.svc.cluster.local:8080}"
INJECT="${INJECT:-0}"
ONLY=0

while [ $# -gt 0 ]; do
  case "$1" in
    --inject) INJECT=1 ;;
    --only) shift; ONLY="${1:-0}" ;;
    *) ;;
  esac
  shift
done

exec_in() { kubectl exec -n "$NS" "$ATTACKER" -c attacker -- sh -c "$1" 2>/dev/null || true; }
inject() {
  [ "$INJECT" != "1" ] && return 0
  local body="{\"spiffeId\":\"$FRONTEND\",\"type\":\"$1\",\"source\":\"falco\"}"
  exec_in "printf '%s' '$body' > /tmp/zt-sig.json; curl -s -X POST $RISK_URL/v1/signals -H 'content-type: application/json' --data @/tmp/zt-sig.json" >/dev/null
  echo "    injected signal: $1"
}
edge() { echo "    target response: HTTP $(exec_in "curl -s -o /dev/null -w '%{http_code}' --max-time 5 $TARGET")"; }

run_one() {
  case "$1" in
    1) echo "=== Scenario 1: privilege escalation ==="
       exec_in "nsenter --help >/dev/null 2>&1; capsh --print >/dev/null 2>&1; echo done" >/dev/null
       inject privilege_escalation; edge ;;
    2) echo "=== Scenario 2: lateral movement ==="
       exec_in "nc -w1 -z ztrust-telecom.default.svc.cluster.local 5001; socat -h >/dev/null 2>&1; echo done" >/dev/null
       inject lateral_movement; edge ;;
    3) echo "=== Scenario 3: stolen credential ==="
       exec_in "cat /var/run/secrets/kubernetes.io/serviceaccount/token >/dev/null 2>&1; ls -la /run/secrets/workload-spiffe-uds >/dev/null 2>&1; echo done" >/dev/null
       inject credential_theft; edge ;;
    4) echo "=== Scenario 4: reconnaissance scan ==="
       exec_in "nmap -Pn -p 5001 ztrust-telecom.default.svc.cluster.local >/dev/null 2>&1; echo done" >/dev/null
       inject recon_scan; edge ;;
  esac
}

if [ "$ONLY" -ge 1 ] 2>/dev/null && [ "$ONLY" -le 4 ]; then
  run_one "$ONLY"
else
  for n in 1 2 3 4; do run_one "$n"; done
fi

echo
echo "Current risk summary:"
exec_in "curl -s '$RISK_URL/v1/risk/summary'"
echo

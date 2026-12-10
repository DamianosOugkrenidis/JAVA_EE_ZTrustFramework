#!/usr/bin/env bash
set -uo pipefail
RISK_URL="${RISK_URL:-http://localhost:8090}"
SKIP_SPIRE="${SKIP_SPIRE:-0}"
SKIP_FALCO="${SKIP_FALCO:-0}"

passed=0
failed=0

check() {
  local name="$1" ok="$2" detail="${3:-}"
  if [ "$ok" = "1" ]; then
    passed=$((passed + 1))
    echo "  [PASS] $name"
  else
    failed=$((failed + 1))
    echo "  [FAIL] $name $detail"
  fi
}

echo "=== ZTrust end-to-end acceptance ==="

echo "[1] Cluster & mesh"
RISK_PHASE=$(kubectl get pods -n risk -l app=ztrust-risk-java -o jsonpath='{.items[0].status.phase}' 2>/dev/null)
check "risk engine pod Running" "$([ "$RISK_PHASE" = "Running" ] && echo 1 || echo 0)"
RISK_SC=$(kubectl get pods -n risk -l app=ztrust-risk-java -o jsonpath='{.items[0].spec.containers[*].name} {.items[0].spec.initContainers[*].name}' 2>/dev/null)
check "risk engine sidecar present" "$(echo "$RISK_SC" | grep -q istio-proxy && echo 1 || echo 0)"

T_PHASE=$(kubectl get pods -n default -l app=ztrust-telecom -o jsonpath='{.items[0].status.phase}' 2>/dev/null)
check "telecom pod Running" "$([ "$T_PHASE" = "Running" ] && echo 1 || echo 0)"
T_SC=$(kubectl get pods -n default -l app=ztrust-telecom -o jsonpath='{.items[0].spec.containers[*].name} {.items[0].spec.initContainers[*].name}' 2>/dev/null)
check "telecom sidecar present" "$(echo "$T_SC" | grep -q istio-proxy && echo 1 || echo 0)"

echo "[2] STRICT mTLS"
MTLS=$(kubectl get peerauthentication -n default default -o jsonpath='{.spec.mtls.mode}' 2>/dev/null)
check "default ns STRICT mTLS" "$([ "$MTLS" = "STRICT" ] && echo 1 || echo 0)"

if [ "$SKIP_SPIRE" != "1" ]; then
  echo "[3] SPIRE SVIDs"
  ENTRIES=$(kubectl exec -n spire-server spire-server-0 -c spire-server -- /opt/spire/bin/spire-server entry show 2>/dev/null)
  check "telecom-sa SVID issued" "$(echo "$ENTRIES" | grep -q "sa/telecom-sa" && echo 1 || echo 0)"
  check "risk-java-sa SVID issued" "$(echo "$ENTRIES" | grep -q "sa/ztrust-risk-java-sa" && echo 1 || echo 0)"
fi

echo "[4] OPA provider"
ACTION=$(kubectl get authorizationpolicy -n default risk-adaptive-authz -o jsonpath='{.spec.action}' 2>/dev/null)
check "risk-adaptive-authz is CUSTOM" "$([ "$ACTION" = "CUSTOM" ] && echo 1 || echo 0)"
PROVIDER=$(kubectl get authorizationpolicy -n default risk-adaptive-authz -o jsonpath='{.spec.provider.name}' 2>/dev/null)
check "provider is opa-ext-authz" "$([ "$PROVIDER" = "opa-ext-authz" ] && echo 1 || echo 0)"

if [ "$SKIP_FALCO" != "1" ]; then
  echo "[5] Runtime sensor (Falco)"
  FALCO_READY=$(kubectl get pods -n falco -l app.kubernetes.io/name=falco --field-selector=status.phase=Running --no-headers 2>/dev/null | wc -l)
  check "Falco agent Running" "$([ "$FALCO_READY" -ge 1 ] && echo 1 || echo 0)"
  KICK_READY=$(kubectl get pods -n falco -l app.kubernetes.io/name=falcosidekick --field-selector=status.phase=Running --no-headers 2>/dev/null | wc -l)
  check "Falcosidekick Running" "$([ "$KICK_READY" -ge 1 ] && echo 1 || echo 0)"
fi

echo "[6] Dynamic decision (live)"
WHO=$(kubectl exec -n default deploy/zt-legit -c legit -- wget -qO- http://ztrust-telecom:5001/api/whoami 2>/dev/null)
check "legit client allowed (LOW)" "$(echo "$WHO" | grep -q '"risk_level":"LOW"' && echo 1 || echo 0)"
CODE=$(kubectl exec -n default deploy/zt-attacker -c attacker -- sh -c "curl -s -o /dev/null -w '%{http_code}' http://ztrust-telecom:5001/api/secret" 2>/dev/null)
check "attacker denied (403)" "$(echo "$CODE" | grep -q 403 && echo 1 || echo 0)"

echo "[6] Risk engine API"
HEALTH=$(kubectl exec -n default deploy/zt-legit -c legit -- curl -s -o /dev/null -w '%{http_code}' http://ztrust-risk-java.risk.svc.cluster.local:8080/healthz 2>/dev/null || true)
check "risk engine /healthz (in-cluster)" "$([ "$HEALTH" = "200" ] && echo 1 || echo 0)"

echo ""
echo "=== $passed passed, $failed failed ==="
if [ "$failed" -gt 0 ]; then exit 1; fi
echo "ALL CHECKS PASSED"

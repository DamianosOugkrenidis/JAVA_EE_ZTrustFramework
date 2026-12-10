#!/usr/bin/env bash
# ZTrust Command Center - cross-platform (Linux/macOS/WSL)
set -uo pipefail
cd "$(dirname "$0")"

RISK_NS="${RISK_NS:-risk}"
DEF_NS="${DEF_NS:-default}"
LEGIT="${LEGIT:-deploy/zt-legit}"
ATTACKER="${ATTACKER:-deploy/zt-attacker}"

E=$'\033'
R="${E}[0m"; B="${E}[1m"
CY="${E}[96m"; BL="${E}[94m"; GR="${E}[92m"; YE="${E}[93m"; RD="${E}[91m"; MG="${E}[95m"; WH="${E}[97m"; GY="${E}[90m"

banner() {
    clear
    printf '%s\n' "${CY}  ==========================================================================${R}"
    printf '%s\n' "${B}${MG}                     ZTRUST  -  COMMAND CENTER${R}"
    printf '%s\n' "${WH}          Risk-Adaptive Zero Trust  |  SPIFFE . mTLS . OPA . Envoy${R}"
    printf '%s\n' "${CY}  ==========================================================================${R}"
}

pod_running() { kubectl get pods -n "$1" --no-headers 2>/dev/null | grep -q "$2.*Running" && printf '%s' "${GR}(o)${R}" || printf '%s' "${RD}(x)${R}"; }

status() {
    printf '%s\n' "${BL}  +-- CLUSTER STATUS -------------------------------------------------------+${R}"
    printf "  |  Context     : %s\n" "$(kubectl config current-context 2>/dev/null)"
    printf "  |  %s Risk Engine  (Java EE / WildFly)\n" "$(pod_running $RISK_NS ztrust-risk-java)"
    printf "  |  %s Telecom API  (%s)\n" "$(pod_running $DEF_NS ztrust-telecom)" "$DEF_NS"
    printf "  |  %s SPIRE        (SPIFFE identities)\n" "$(pod_running spire-server spire-server)"
    printf "  |  %s Falco        (runtime sensor)\n" "$(pod_running falco falco-)"
    printf '%s\n' "${BL}  +--------------------------------------------------------------------------+${R}"
    echo
}

menu() {
    echo
    printf '%s\n' "${MG}  +- CHECKS -----------------------------------------------------------------+${R}"
    printf '%s\n' "  |  [1]  End-to-End Acceptance (verify.sh)          14 checks"
    printf '%s\n' "  |  [2]  Cluster / Mesh / SPIFFE State"
    printf '%s\n' "${MG}  +- ATTACK SCENARIOS -------------------------------------------------------+${R}"
    printf '%s\n' "${YE}  |  [3]  Scenario 1:  Compromised pod (privilege escalation)${R}"
    printf '%s\n' "${YE}  |  [4]  Scenario 2:  Lateral movement${R}"
    printf '%s\n' "${YE}  |  [5]  Scenario 3:  Stolen credential${R}"
    printf '%s\n' "${YE}  |  [6]  Scenario 4:  Reconnaissance scan${R}"
    printf '%s\n' "${YE}  |  [7]  ALL scenarios (inject)${R}"
    printf '%s\n' "${GR}  |  [8]  ALL scenarios one-by-one                       [DEMO]${R}"
    printf '%s\n' "${MG}  +- RISK / DECISION --------------------------------------------------------+${R}"
    printf '%s\n' "  |  [9]  Live Risk Scores (all identities)"
    printf '%s\n' "  |  [10] Reset Risk State"
    printf '%s\n' "  |  [11] Decision check for an identity"
    printf '%s\n' "${MG}  +- EVALUATION / METRICS ---------------------------------------------------+${R}"
    printf '%s\n' "  |  [12] Monte-Carlo Eval (containment/MTTD/FPR)"
    printf '%s\n' "  |  [13] Live Risk Simulation"
    printf '%s\n' "  |  [14] Benchmark k6 (static vs adaptive)"
    printf '%s\n' "${MG}  +- SENSORS / DEPLOY -------------------------------------------------------+${R}"
    printf '%s\n' "  |  [15] Falco: status + live detection test"
    printf '%s\n' "  |  [16] Tetragon: install"
    printf '%s\n' "  |  [17] Full Deploy (deploy-kind)"
    printf '%s\n' "${GR}  |  [18] FULL SHOW (everything automatic)               [SHOW]${R}"
    printf '%s\n' "${MG}  +--------------------------------------------------------------------------+${R}"
}

reset_risk() {
    kubectl exec -n "$DEF_NS" "$LEGIT" -c legit -- sh -c \
        "curl -s -X POST http://ztrust-risk-java.$RISK_NS:8080/v1/admin/reset -o /dev/null" >/dev/null 2>&1 || true
}

risk_json() { kubectl exec -n "$DEF_NS" "$LEGIT" -c legit -- curl -s "http://ztrust-risk-java.$RISK_NS:8080/v1/risk?spiffe_id=$1" 2>/dev/null; }

bar() {
    local v="$1" color="$2" w=36 f e
    f=$(awk "BEGIN{printf \"%d\", ($v/100)*$w}")
    [ "$f" -gt "$w" ] && f=$w
    [ "$f" -lt 0 ] && f=0
    e=$((w - f))
    printf "%s" "$color"; printf '#%.0s' $(seq 1 "$f" 2>/dev/null); printf "%s" "$GY"; printf '.%.0s' $(seq 1 "$e" 2>/dev/null); printf "%s" "$R"
}

show_risk() {
    local front="cluster.local/ns/default/sa/frontend-sa" lcid="cluster.local/ns/default/sa/telecom-client"
    local fj lj fs fl ls ll fc lc
    fj=$(risk_json "$front"); lj=$(risk_json "$lcid")
    fs=$(printf '%s' "$fj" | grep -o '"score":[0-9.]*' | head -1 | cut -d: -f2)
    fl=$(printf '%s' "$fj" | grep -o '"level":"[A-Z]*"' | head -1 | cut -d'"' -f4)
    ls=$(printf '%s' "$lj" | grep -o '"score":[0-9.]*' | head -1 | cut -d: -f2)
    ll=$(printf '%s' "$lj" | grep -o '"level":"[A-Z]*"' | head -1 | cut -d'"' -f4)
    fc="$GR"; [ "$fl" = "MEDIUM" ] && fc="$YE"; [ "$fl" = "HIGH" ] && fc="$RD"
    lc="$GR"; [ "$ll" = "MEDIUM" ] && lc="$YE"; [ "$ll" = "HIGH" ] && lc="$RD"
    printf '%s\n' "${BL}  +- RISK DASHBOARD ---------------------------------------------------------+${R}"
    printf "  |  frontend-sa (attacker)  level=%s%s%s  score=%s\n" "$fc" "$fl" "$R" "${fs:-0}"
    printf "  |  %s\n" "$(bar "${fs:-0}" "$fc")"
    printf "  |  telecom-client (legit)  level=%s%s%s  score=%s\n" "$lc" "$ll" "$R" "${ls:-0}"
    printf "  |  %s\n" "$(bar "${ls:-0}" "$lc")"
    printf '%s\n' "${BL}  +--------------------------------------------------------------------------+${R}"
}

scenario() {
    local n="$1"
    powershell -ExecutionPolicy Bypass -File "k8s/attacks/run-scenarios.ps1" -Inject -Only "$n" >/dev/null 2>&1 \
      || bash k8s/attacks/run-scenarios.sh --inject --only "$n" >/dev/null 2>&1 || true
}

pause() { echo; printf '%s' "${GY}  Press ENTER...${R}"; read -r _; }

full_show() {
    echo; printf '%s\n' "${GR}  === FULL SHOW - RISK-ADAPTIVE ZERO TRUST =====${R}"; echo
    reset_risk; sleep 1; show_risk
    local i=1
    for label in "Compromised pod (privilege escalation)" "Lateral movement" "Stolen credential" "Reconnaissance scan"; do
        echo; printf '%s\n' "${YE}  -- STEP $i/4 : $label ----------------------------${R}"
        scenario "$i"; sleep 1; show_risk; i=$((i+1))
    done
    echo; printf '%s\n' "${RD}  -- ENFORCEMENT (Envoy ext_authz) -----------------------------------------${R}"
    local att lgc
    att=$(kubectl exec -n "$DEF_NS" "$ATTACKER" -c attacker -- sh -c "curl -s -o /dev/null -w '%{http_code}' http://ztrust-telecom:5001/api/nodes" 2>/dev/null)
    lg=$(kubectl exec -n "$DEF_NS" "$LEGIT" -c legit -- sh -c "curl -s -o /dev/null -w '%{http_code}' http://ztrust-telecom:5001/api/nodes" 2>/dev/null)
    case "$att" in *403*) printf '%s\n' "${GR}    [OK]   Attacker (HIGH risk)  -> HTTP $att  DENIED${R}";; *) printf '%s\n' "${RD}    [FAIL] Attacker -> HTTP $att${R}";; esac
    case "$lg" in *200*) printf '%s\n' "${GR}    [OK]   Legit (LOW risk)     -> HTTP $lg  ALLOWED${R}";; *) printf '%s\n' "${RD}    [FAIL] Legit -> HTTP $lg${R}";; esac
    echo; printf '%s\n' "${GR}  PROOF: the SAME valid identity passes once and is blocked later - driven by dynamic risk.${R}"
}

while true; do
    banner; status; menu; echo
    printf '%s' "${B}${YE}  ztrust > ${R}"; read -r ch
    case "$ch" in
        1) echo; bash verify.sh; pause ;;
        2) echo; kubectl get pods -A -o wide; echo; kubectl get peerauthentication -A; echo; kubectl get clusterspiffeid; pause ;;
        3) reset_risk; scenario 1; show_risk; pause ;;
        4) reset_risk; scenario 2; show_risk; pause ;;
        5) reset_risk; scenario 3; show_risk; pause ;;
        6) reset_risk; scenario 4; show_risk; pause ;;
        7) reset_risk; for n in 1 2 3 4; do scenario "$n"; done; show_risk; pause ;;
        8) reset_risk; for n in 1 2 3 4; do scenario "$n"; sleep 1; show_risk; done; pause ;;
        9) echo; show_risk; kubectl exec -n "$DEF_NS" "$LEGIT" -c legit -- curl -s "http://ztrust-risk-java.$RISK_NS:8080/v1/risk/summary"; pause ;;
        10) reset_risk; printf '%s\n' "${GR}  Risk state reset.${R}"; pause ;;
        11) printf '  SPIFFE ID: '; read -r sp; [ -z "$sp" ] && sp="cluster.local/ns/default/sa/frontend-sa"; risk_json "$sp"; echo; pause ;;
        12) bash eval/run-evaluation.sh; pause ;;
        13) bash eval/run-simulation.sh; pause ;;
        14) bash bench/run-benchmark.sh; pause ;;
        15) reset_risk; kubectl get pods -n falco; kubectl exec -n "$DEF_NS" "$ATTACKER" -c attacker -- sh -c "nsenter --help >/dev/null 2>&1; echo done" >/dev/null 2>&1; sleep 8; kubectl logs -n falco -l app.kubernetes.io/name=falco -c falco --tail=40 2>/dev/null | grep -E "ZTrust|Privilege"; show_risk; pause ;;
        16) bash k8s/tetragon/install.sh; pause ;;
        17) bash deploy-kind.sh; pause ;;
        18) full_show; pause ;;
        0) break ;;
        *) printf '%s\n' "${RD}  Invalid choice.${R}"; sleep 1 ;;
    esac
done
echo; printf '%s\n' "${CY}  Goodbye.${R}"; echo

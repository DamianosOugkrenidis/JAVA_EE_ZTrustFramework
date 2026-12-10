#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DURATION="${DURATION:-60s}"
RATE="${RATE:-50}"

echo "Publishing k6 script ConfigMap ..."
kubectl create configmap ztrust-k6-script -n default \
  --from-file=k6.js="$here/k6.js" --dry-run=client -o yaml | kubectl apply -f -

run_phase() {
  local mode="$1"
  echo "=== Phase: $mode ==="
  kubectl delete job ztrust-k6 -n default --ignore-not-found >/dev/null
  kubectl create -f "$here/k6-job.yaml"
  kubectl set env job/ztrust-k6 -n default MODE="$mode" DURATION="$DURATION" RATE="$RATE" >/dev/null
  kubectl wait --for=condition=complete job/ztrust-k6 -n default --timeout=300s
  kubectl logs -n default job/ztrust-k6
}

run_phase static
run_phase adaptive

echo "Compare the p50/p95/p99 latency between the two phases."

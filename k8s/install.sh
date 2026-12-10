#!/usr/bin/env bash
# Deploys the Java EE risk-adaptive plane manifests to the current cluster.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"

kubectl apply -f "$HERE/00-namespace.yaml"
kubectl apply -f "$HERE/risk-java.yaml"
kubectl apply -f "$HERE/networkpolicy.yaml"
kubectl apply -f "$HERE/autoscaling.yaml"
kubectl apply -f "$HERE/opa-deploy/"
kubectl apply -f "$HERE/istio/"
kubectl apply -f "$HERE/spire/"
kubectl apply -f "$HERE/monitoring/"
kubectl apply -f "$HERE/jaeger.yaml"
kubectl apply -f "$HERE/telecom/"
kubectl apply -f "$HERE/attacks/"

echo "Java EE risk plane applied."
echo "Runtime sensors (optional):"
echo "  bash k8s/falco/install.sh      # Falco + Falcosidekick -> /v1/signals/falco"
echo "  bash k8s/tetragon/install.sh   # Tetragon TracingPolicies -> /v1/signals/tetragon"
echo "Port-forward with:"
echo "  kubectl -n risk port-forward svc/ztrust-risk-java 8090:8080"


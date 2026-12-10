#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

helm repo add cilium https://helm.cilium.io
helm repo update

helm upgrade --install tetragon cilium/tetragon \
    --namespace kube-system \
    --values "$here/tetragon-values.yaml" \
    --wait --timeout 6m

kubectl apply -f "$here/tracing-policies.yaml"

echo "Tetragon installed. TracingPolicies applied in namespace default."
echo "Events are exported as JSON; forward them to /v1/signals/tetragon."

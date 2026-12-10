#!/usr/bin/env bash
set -euo pipefail
cluster="${1:-ztrust-java}"
root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "Creating kind cluster '$cluster' ..."
kind create cluster --name "$cluster" --wait 120s

echo "Installing Istio + SPIRE + OPA + risk plane ..."
"$root/k8s/istio/install.sh"
"$root/k8s/spire/install.sh"

kubectl label ns default risk istio-injection=enabled --overwrite

"$root/k8s/build-images.sh" "$cluster"
"$root/k8s/install.sh"

echo "Cluster '$cluster' ready. Run ./verify.sh for acceptance checks."

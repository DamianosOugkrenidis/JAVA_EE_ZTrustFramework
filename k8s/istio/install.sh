#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

istioctl install -f "$here/istio-extauthz.yaml" -y --set profile=demo

echo "Istio installed with the OPA external-authorizer extension provider."
echo "Label the mesh namespaces: kubectl label ns default risk istio-injection=enabled --overwrite"

$ErrorActionPreference = "Stop"

helm repo add spiffe https://spiffe.github.io/helm-charts-hardened
helm repo update

helm upgrade --install spire-crds spiffe/spire-crds --namespace spire-server --create-namespace
helm upgrade --install spire spiffe/spire --namespace spire-server

Write-Host "SPIRE installed. Trust domain: example.org (see k8s/spire/clusterspiffeid.yaml)"

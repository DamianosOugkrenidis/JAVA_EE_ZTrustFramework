$ErrorActionPreference = "Stop"
$here = $PSScriptRoot

helm repo add cilium https://helm.cilium.io
helm repo update

helm upgrade --install tetragon cilium/tetragon `
    --namespace kube-system `
    --values "$here\tetragon-values.yaml" `
    --wait --timeout 6m

kubectl apply -f "$here\tracing-policies.yaml"

Write-Host "Tetragon installed. TracingPolicies applied in namespace default."
Write-Host "Events are exported as JSON; forward them to /v1/signals/tetragon."

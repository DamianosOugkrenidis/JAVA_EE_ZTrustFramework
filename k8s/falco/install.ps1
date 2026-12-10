$ErrorActionPreference = "Stop"
$here = $PSScriptRoot

helm repo add falcosecurity https://falcosecurity.github.io/charts
helm repo update

helm upgrade --install falco falcosecurity/falco `
    --namespace falco --create-namespace `
    --values "$here\falco-values.yaml" `
    --wait --timeout 5m

Write-Host "Falco + Falcosidekick installed. Webhook -> http://ztrust-risk.risk.svc.cluster.local:8080/v1/alerts"

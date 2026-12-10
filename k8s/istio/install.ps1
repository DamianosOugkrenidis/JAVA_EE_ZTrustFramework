$ErrorActionPreference = "Stop"
$here = $PSScriptRoot

istioctl install -f "$here\istio-extauthz.yaml" -y --set profile=demo

Write-Host "Istio installed with the OPA external-authorizer extension provider."
Write-Host "Label the mesh namespaces: kubectl label ns default risk istio-injection=enabled --overwrite"

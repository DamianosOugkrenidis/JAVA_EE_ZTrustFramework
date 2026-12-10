$ErrorActionPreference = "Stop"
$here = $PSScriptRoot

kubectl apply -f "$here\00-namespace.yaml"
kubectl apply -f "$here\risk-java.yaml"
kubectl apply -f "$here\networkpolicy.yaml"
kubectl apply -f "$here\autoscaling.yaml"
kubectl apply -f "$here\opa-deploy"
kubectl apply -f "$here\istio"
kubectl apply -f "$here\spire"
kubectl apply -f "$here\monitoring"
kubectl apply -f "$here\jaeger.yaml"
kubectl apply -f "$here\telecom"
kubectl apply -f "$here\attacks"

Write-Host "Java EE risk plane applied."
Write-Host "Runtime sensors (optional):"
Write-Host "  .\k8s\falco\install.ps1      # Falco + Falcosidekick -> /v1/signals/falco"
Write-Host "  .\k8s\tetragon\install.ps1   # Tetragon TracingPolicies -> /v1/signals/tetragon"
Write-Host "Port-forward: kubectl -n risk port-forward svc/ztrust-risk-java 8090:8080"


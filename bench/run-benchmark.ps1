param(
    [string]$Duration = "60s",
    [int]$Rate = 50
)
$ErrorActionPreference = "Stop"
$here = $PSScriptRoot
$root = Split-Path -Parent $here

Write-Host "Publishing k6 script ConfigMap ..."
kubectl create configmap ztrust-k6-script -n default `
    --from-file=k6.js="$here\k6.js" --dry-run=client -o yaml | kubectl apply -f -

function Run-Phase([string]$mode) {
    Write-Host "=== Phase: $mode ==="
    kubectl delete job ztrust-k6 -n default --ignore-not-found | Out-Null
    kubectl create -f "$here\k6-job.yaml"
    kubectl set env job/ztrust-k6 -n default MODE=$mode DURATION=$Duration RATE=$Rate | Out-Null
    kubectl wait --for=condition=complete job/ztrust-k6 -n default --timeout=300s
    kubectl logs -n default job/ztrust-k6
}

Run-Phase "static"
Run-Phase "adaptive"

Write-Host "Compare the p50/p95/p99 latency between the two phases."

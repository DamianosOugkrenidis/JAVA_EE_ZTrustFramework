<#
.SYNOPSIS
    Runs the ZTrust attack scenarios from the compromised-identity pod.

.DESCRIPTION
    Two modes:
      * Falco mode (default): runs the actual OS-level attack commands inside the
        attacker pod so the runtime sensor (Falco) detects them end to end.
      * Deterministic mode (-Inject): also POSTs the matching risk signal directly
        to the risk engine, so the authorization effect is reproducible without
        the sensor.

.PARAMETER Only
    Run a single scenario by number (1-4). Omit to run all four.

.EXAMPLE
    .\run-scenarios.ps1 -Inject
    .\run-scenarios.ps1 -Inject -Only 2
    .\run-scenarios.ps1 -ShowRisk
#>
param(
    [switch]$Inject,
    [int]$Only = 0,
    [switch]$ShowRisk,
    [string]$Attacker = "deploy/zt-attacker",
    [string]$Ns = "default",
    [string]$Target = "http://ztrust-telecom.default.svc.cluster.local:5001/api/nodes",
    [string]$Frontend = "cluster.local/ns/default/sa/frontend-sa",
    [string]$RiskUrl = "http://ztrust-risk-java.risk.svc.cluster.local:8080"
)

$ErrorActionPreference = "Stop"

function Exec([string]$cmd) {
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    $out = kubectl exec -n $Ns $Attacker -c attacker -- sh -c $cmd 2>$null
    $ErrorActionPreference = $prev
    return $out
}

function Inject-Signal([string]$type) {
    $body = "{`"spiffeId`":`"$Frontend`",`"type`":`"$type`",`"source`":`"falco`"}"
    $b64 = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($body))
    Exec "echo $b64 | base64 -d > /tmp/zt-sig.json; curl -s -X POST $RiskUrl/v1/signals -H 'content-type: application/json' --data @/tmp/zt-sig.json" | Out-Null
    Write-Host "    injected signal: $type"
}

function Show-Edge() {
    $code = Exec "curl -s -o /dev/null -w '%{http_code}' --max-time 5 $Target"
    Write-Host "    target response: HTTP $code"
}

function Show-Risk {
    Write-Host ""
    Write-Host "Current risk state:"
    Exec "curl -s '$RiskUrl/v1/risk/summary'"
    $front = Exec "curl -s '$RiskUrl/v1/risk?spiffe_id=$Frontend'"
    Write-Host ""
    Write-Host "Attacker identity ($Frontend):"
    Write-Host "    $front"
}

$scenarios = @{
    1 = @{ Name = "privilege escalation"; Attack = "nsenter --help >/dev/null 2>&1; capsh --print >/dev/null 2>&1; echo done"; Signal = "privilege_escalation" }
    2 = @{ Name = "lateral movement"; Attack = "nc -w1 -z ztrust-telecom.default.svc.cluster.local 5001; socat -h >/dev/null 2>&1; echo done"; Signal = "lateral_movement" }
    3 = @{ Name = "stolen credential"; Attack = "cat /var/run/secrets/kubernetes.io/serviceaccount/token >/dev/null 2>&1; ls -la /run/secrets/workload-spiffe-uds >/dev/null 2>&1; echo done"; Signal = "credential_theft" }
    4 = @{ Name = "reconnaissance scan"; Attack = "nmap -Pn -p 5001 ztrust-telecom.default.svc.cluster.local >/dev/null 2>&1; echo done"; Signal = "recon_scan" }
}

if ($ShowRisk) {
    Show-Risk
    return
}

$ids = if ($Only -ge 1 -and $Only -le 4) { @($Only) } else { @(1, 2, 3, 4) }

foreach ($i in $ids) {
    $s = $scenarios[$i]
    Write-Host "=== Scenario $i`: $($s.Name) ==="
    Exec $s.Attack | Out-Null
    if ($Inject) { Inject-Signal $s.Signal }
    Show-Edge
}

Show-Risk
Write-Host ""
Write-Host "Tip: run .\eval\run-evaluation.ps1 for the measured metrics."

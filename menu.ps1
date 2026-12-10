#Requires -Version 5.1
param(
    [string]$RiskNs = "risk",
    [string]$DefNs = "default",
    [string]$RiskSvc = "ztrust-risk-java",
    [string]$Legit = "deploy/zt-legit",
    [string]$Attacker = "deploy/zt-attacker"
)

$ErrorActionPreference = "Continue"
$Host.UI.RawUI.WindowTitle = "ZTrust Command Center"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$E = [char]27
$C = @{
    Reset   = "$E[0m"
    Bold    = "$E[1m"
    Dim     = "$E[2m"
    Cyan    = "$E[96m"
    Blue    = "$E[94m"
    Green   = "$E[92m"
    Yellow  = "$E[93m"
    Red     = "$E[91m"
    Magenta = "$E[95m"
    White   = "$E[97m"
    Gray    = "$E[90m"
}

function CC([string]$text, [string]$color) { Write-Host "$($C[$color])$text$($C.Reset)" }
function Line([string]$text, [string]$color = "White") { Write-Host "$($C[$color])$text$($C.Reset)" }

function Banner {
    Clear-Host
    CC "  ==========================================================================" "Cyan"
    Line "                     ZTRUST  -  COMMAND CENTER" "Magenta"
    Line "          Risk-Adaptive Zero Trust  |  SPIFFE . mTLS . OPA . Envoy" "White"
    CC "  ==========================================================================" "Cyan"
}

function New-Bar([double]$value, [double]$max = 100, [int]$width = 36, [string]$color = "Green") {
    $filled = [int]([Math]::Round(($value / $max) * $width))
    if ($filled -gt $width) { $filled = $width }
    if ($filled -lt 0) { $filled = 0 }
    $empty = $width - $filled
    return ("$($C[$color])" + ("#" * $filled) + "$($C.Gray)" + ("." * $empty) + "$($C.Reset)")
}

function Dot([bool]$ok) { if ($ok) { return "$($C.Green)(o)$($C.Reset)" } else { return "$($C.Red)(x)$($C.Reset)" } }

function PodRunning([string]$ns, [string]$match) {
    $out = kubectl get pods -n $ns --no-headers 2>$null
    if ($out) {
        $found = $out | Where-Object { $_ -match $match -and $_ -match "Running" } | Select-Object -First 1
        if ($found) { return $true }
    }
    return $false
}

function Show-Status {
    CC "  +-- CLUSTER STATUS -------------------------------------------------------+" "Blue"
    $ctx = (kubectl config current-context 2>$null)
    Line "  |  Context     : $ctx" "White"
    $risk = PodRunning $RiskNs "ztrust-risk-java"
    $tele = PodRunning $DefNs "ztrust-telecom"
    $spire = PodRunning "spire-server" "spire-server"
    $falco = PodRunning "falco" "falco-"
    Write-Host "  |  $(Dot $risk) Risk Engine  (Java EE / WildFly)"
    Write-Host "  |  $(Dot $tele) Telecom API  ($DefNs)"
    Write-Host "  |  $(Dot $spire) SPIRE        (SPIFFE identities)"
    Write-Host "  |  $(Dot $falco) Falco        (runtime sensor)"
    CC "  +--------------------------------------------------------------------------+" "Blue"
    Write-Host ""
}

function Show-Menu {
    Write-Host ""
    CC "  +- CHECKS -----------------------------------------------------------------+" "Magenta"
    Line "  |  [1]  End-to-End Acceptance (verify.ps1)         14 checks" "White"
    Line "  |  [2]  Cluster / Mesh / SPIFFE State" "White"
    CC "  +- ATTACK SCENARIOS -------------------------------------------------------+" "Magenta"
    Line "  |  [3]  Scenario 1:  Compromised pod (privilege escalation)" "Yellow"
    Line "  |  [4]  Scenario 2:  Lateral movement" "Yellow"
    Line "  |  [5]  Scenario 3:  Stolen credential" "Yellow"
    Line "  |  [6]  Scenario 4:  Reconnaissance scan" "Yellow"
    Line "  |  [7]  ALL scenarios (inject)" "Yellow"
    Line "  |  [8]  ALL scenarios one-by-one                       [DEMO]" "Green"
    CC "  +- RISK / DECISION --------------------------------------------------------+" "Magenta"
    Line "  |  [9]  Live Risk Scores (all identities)" "White"
    Line "  |  [10] Reset Risk State" "White"
    Line "  |  [11] Decision check for an identity" "White"
    CC "  +- EVALUATION / METRICS ---------------------------------------------------+" "Magenta"
    Line "  |  [12] Monte-Carlo Eval (containment/MTTD/FPR)" "White"
    Line "  |  [13] Live Risk Simulation" "White"
    Line "  |  [14] Benchmark k6 (static vs adaptive)" "White"
    CC "  +- SENSORS / DEPLOY -------------------------------------------------------+" "Magenta"
    Line "  |  [15] Falco: status + live detection test" "White"
    Line "  |  [16] Tetragon: install" "White"
    Line "  |  [17] Full Deploy (deploy-kind)" "White"
    Line "  |  [18] FULL SHOW (everything automatic)               [SHOW]" "Green"
    CC "  +--------------------------------------------------------------------------+" "Magenta"
}

function Pause-Menu { Write-Host ""; Line "  Press ENTER to return to menu..." "Gray"; [void][System.Console]::ReadLine() }
function Header([string]$title) { Write-Host ""; CC ("  === $title =====") "Green"; Write-Host "" }

function Reset-Risk {
    kubectl exec -n $DefNs $Legit -c legit -- sh -c "curl -s -X POST http://ztrust-risk-java.$RiskNs`:8080/v1/admin/reset -o /dev/null" 2>$null | Out-Null
}

function Get-RiskJson([string]$spiffeId) {
    return (kubectl exec -n $DefNs $Legit -c legit -- curl -s "http://ztrust-risk-java.$RiskNs`:8080/v1/risk?spiffe_id=$spiffeId" 2>$null)
}

function Show-RiskVisual {
    $front = "cluster.local/ns/default/sa/frontend-sa"
    $lcid = "cluster.local/ns/default/sa/telecom-client"
    $fj = Get-RiskJson $front | ConvertFrom-Json
    $lj = Get-RiskJson $lcid | ConvertFrom-Json
    CC "  +- RISK DASHBOARD ---------------------------------------------------------+" "Blue"
    $fc = if ($fj.level -eq "HIGH") { "Red" } elseif ($fj.level -eq "MEDIUM") { "Yellow" } else { "Green" }
    $lc = if ($lj.level -eq "HIGH") { "Red" } elseif ($lj.level -eq "MEDIUM") { "Yellow" } else { "Green" }
    Write-Host "  |  frontend-sa (attacker)  level=$($C[$fc])$($fj.level)$($C.Reset)  score=$($fj.score.ToString('0.0'))"
    Write-Host "  |  $(New-Bar $fj.score 100 36 $fc)"
    Write-Host "  |  telecom-client (legit)  level=$($C[$lc])$($lj.level)$($C.Reset)  score=$($lj.score.ToString('0.0'))"
    Write-Host "  |  $(New-Bar $lj.score 100 36 $lc)"
    CC "  +--------------------------------------------------------------------------+" "Blue"
}

function Do-Scenario([int]$n, [switch]$Quiet) {
    $names = @{ 1 = "privilege escalation"; 2 = "lateral movement"; 3 = "stolen credential"; 4 = "reconnaissance scan" }
    if (-not $Quiet) { CC "  >> Scenario $n : $($names[$n])" "Yellow" }
    Start-Sleep -Milliseconds 250
    powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\k8s\attacks\run-scenarios.ps1" -Inject -Only $n 2>$null | Out-Null
}

function Start-PF {
    $inUse = (netstat -ano 2>$null | Select-String ":18080.*LISTENING")
    if (-not $inUse) {
        Start-Process -WindowStyle Minimized -FilePath "kubectl" -ArgumentList "port-forward -n $RiskNs svc/$RiskSvc 18080:8080"
        Start-Sleep -Seconds 4
    }
}

function Run-Show {
    Header "FULL SHOW - RISK-ADAPTIVE ZERO TRUST"
    Line "  A valid mTLS/SPIFFE identity (frontend-sa) is compromised." "White"
    Line "  We watch: signal -> score -> decision -> enforcement, step-by-step." "Gray"
    Write-Host ""
    Line "  Reset risk state..." "Gray"
    Reset-Risk
    Start-Sleep -Milliseconds 800
    Show-RiskVisual
    $labels = @("Compromised pod (privilege escalation)", "Lateral movement", "Stolen credential", "Reconnaissance scan")
    for ($i = 1; $i -le 4; $i++) {
        Write-Host ""
        CC "  -- STEP $i/4 : $($labels[$i-1]) ----------------------------" "Yellow"
        Do-Scenario $i -Quiet
        Start-Sleep -Milliseconds 500
        Show-RiskVisual
    }
    Write-Host ""
    CC "  -- ENFORCEMENT (Envoy ext_authz) -----------------------------------------" "Red"
    $att = kubectl exec -n $DefNs $Attacker -c attacker -- sh -c "curl -s -o /dev/null -w '%{http_code}' http://ztrust-telecom:5001/api/nodes" 2>$null
    $lg = kubectl exec -n $DefNs $Legit -c legit -- sh -c "curl -s -o /dev/null -w '%{http_code}' http://ztrust-telecom:5001/api/nodes" 2>$null
    if ("$att" -match "403") { Line "    [OK]   Attacker (HIGH risk)  -> HTTP $att  DENIED" "Green" } else { Line "    [FAIL] Attacker -> HTTP $att" "Red" }
    if ("$lg" -match "200") { Line "    [OK]   Legit (LOW risk)     -> HTTP $lg  ALLOWED" "Green" } else { Line "    [FAIL] Legit -> HTTP $lg" "Red" }
    Write-Host ""
    Line "  PROOF: the SAME valid identity passes once and is blocked later - driven by dynamic risk." "Green"
}

while ($true) {
    Banner
    Show-Status
    Show-Menu
    Write-Host ""
    Write-Host -NoNewline "$($C.Bold)$($C.Yellow)  ztrust > $($C.Reset)"
    $choice = [System.Console]::ReadLine()
    switch ($choice) {
        "1"  { Header "END-TO-END ACCEPTANCE"; powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\verify.ps1"; Pause-Menu }
        "2"  { Header "CLUSTER / MESH / SPIFFE"; kubectl get pods -A -o wide; Write-Host ""; kubectl get peerauthentication -A; Write-Host ""; kubectl get clusterspiffeid; Pause-Menu }
        "3"  { Header "SCENARIO 1"; Reset-Risk; Do-Scenario 1; Show-RiskVisual; Pause-Menu }
        "4"  { Header "SCENARIO 2"; Reset-Risk; Do-Scenario 2; Show-RiskVisual; Pause-Menu }
        "5"  { Header "SCENARIO 3"; Reset-Risk; Do-Scenario 3; Show-RiskVisual; Pause-Menu }
        "6"  { Header "SCENARIO 4"; Reset-Risk; Do-Scenario 4; Show-RiskVisual; Pause-Menu }
        "7"  { Header "ALL SCENARIOS (INJECT)"; Reset-Risk; 1..4 | ForEach-Object { Do-Scenario $_ }; Show-RiskVisual; Pause-Menu }
        "8"  { Header "ALL SCENARIOS ONE-BY-ONE"; Reset-Risk; 1..4 | ForEach-Object { Do-Scenario $_; Start-Sleep -Milliseconds 400; Show-RiskVisual }; Pause-Menu }
        "9"  { Header "LIVE RISK SCORES"; Show-RiskVisual; kubectl exec -n $DefNs $Legit -c legit -- curl -s "http://ztrust-risk-java.$RiskNs`:8080/v1/risk/summary"; Pause-Menu }
        "10" { Header "RESET RISK STATE"; Reset-Risk; Line "  Risk state reset." "Green"; Pause-Menu }
        "11" { Header "DECISION CHECK"; Write-Host -NoNewline "  SPIFFE ID: "; $sp = [System.Console]::ReadLine(); if (-not $sp) { $sp = "cluster.local/ns/default/sa/frontend-sa" }; Get-RiskJson $sp; Pause-Menu }
        "12" { Header "MONTE-CARLO EVAL"; Start-PF; powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\eval\run-evaluation.ps1" -Url "http://localhost:18080"; Pause-Menu }
        "13" { Header "LIVE RISK SIMULATION"; Start-PF; powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\eval\run-simulation.ps1" -Url "http://localhost:18080"; Pause-Menu }
        "14" { Header "BENCHMARK k6"; powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\bench\run-benchmark.ps1"; Pause-Menu }
        "15" { Header "FALCO - LIVE DETECTION"; Reset-Risk; kubectl get pods -n falco; Line "  Trigger: nsenter in zt-attacker..." "Gray"; kubectl exec -n $DefNs $Attacker -c attacker -- sh -c "nsenter --help >/dev/null 2>&1; echo done" 2>$null | Out-Null; Line "  Waiting 8s for Falco -> webhook..." "Gray"; Start-Sleep -Seconds 8; kubectl logs -n falco -l app.kubernetes.io/name=falco -c falco --tail=40 2>$null | Select-String "ZTrust","Privilege"; Show-RiskVisual; Pause-Menu }
        "16" { Header "TETRAGON INSTALL"; powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\k8s\tetragon\install.ps1"; Pause-Menu }
        "17" { Header "FULL DEPLOY"; powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\deploy-kind.ps1"; Pause-Menu }
        "18" { Run-Show; Pause-Menu }
        "0"  { break }
        default { Line "  Invalid choice." "Red"; Start-Sleep -Milliseconds 800 }
    }
    if ($choice -eq "0") { break }
}

Line "`n  Goodbye.`n" "Cyan"

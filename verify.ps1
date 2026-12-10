param(
    [string]$RiskUrl = "http://localhost:8090",
    [switch]$SkipSpire,
    [switch]$SkipFalco
)
$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$script:passed = 0
$script:failed = 0
$E = [char]27
$g = "$E[92m"; $r = "$E[91m"; $y = "$E[93m"; $c = "$E[96m"; $d = "$E[90m"; $z = "$E[0m"; $b = "$E[1m"

function Check([string]$name, $ok, [string]$detail = "") {
    $ok = [bool]$ok
    if ($ok) {
        $script:passed++
        Write-Host "  $g[$([char]0x2714)]$z $name"
    } else {
        $script:failed++
        Write-Host "  $r[$([char]0x2718)]$z $name $d$detail$z"
    }
}

Write-Host ""
Write-Host "$c  ================================================================$z"
Write-Host "$b                 ZTRUST  -  END-TO-END ACCEPTANCE$z"
Write-Host "$c  ================================================================$z"
Write-Host ""

Write-Host "$y[1] Cluster & mesh$z"
$pods = kubectl get pods -n risk -o json | ConvertFrom-Json
$riskPod = $pods.items | Where-Object { $_.metadata.labels.app -eq "ztrust-risk-java" } | Select-Object -First 1
Check "risk engine pod Running" ($riskPod.status.phase -eq "Running")
$riskProxy = @($riskPod.spec.containers.name) + @($riskPod.spec.initContainers.name)
Check "risk engine sidecar present" ($riskProxy -contains "istio-proxy")

$telecom = kubectl get pods -n default -l app=ztrust-telecom -o json | ConvertFrom-Json
$tPod = $telecom.items | Select-Object -First 1
Check "telecom pod Running" ($tPod.status.phase -eq "Running")
$tProxy = @($tPod.spec.containers.name) + @($tPod.spec.initContainers.name)
Check "telecom sidecar present" ($tProxy -contains "istio-proxy")

Write-Host "$y[2] STRICT mTLS$z"
$pa = kubectl get peerauthentication -n default default -o json | ConvertFrom-Json
Check "default ns STRICT mTLS" ($pa.spec.mtls.mode -eq "STRICT")

if (-not $SkipSpire) {
    Write-Host "$y[3] SPIRE SVIDs$z"
    $entries = (kubectl exec -n spire-server spire-server-0 -c spire-server -- /opt/spire/bin/spire-server entry show 2>$null) -join "`n"
    Check "telecom-sa SVID issued" ($entries.Contains("sa/telecom-sa"))
    Check "risk-java-sa SVID issued" ($entries.Contains("sa/ztrust-risk-java-sa"))
}

Write-Host "$y[4] OPA provider$z"
$ap = kubectl get authorizationpolicy -n default risk-adaptive-authz -o json | ConvertFrom-Json
Check "risk-adaptive-authz is CUSTOM" ($ap.spec.action -eq "CUSTOM")
Check "provider is opa-ext-authz" ($ap.spec.provider.name -eq "opa-ext-authz")

if (-not $SkipFalco) {
    Write-Host "$y[5] Runtime sensor (Falco)$z"
    $falcoPods = kubectl get pods -n falco -l app.kubernetes.io/name=falco -o json 2>$null | ConvertFrom-Json
    $falcoReady = ($falcoPods.items | Where-Object { $_.status.phase -eq "Running" } | Measure-Object).Count
    Check "Falco agent Running" ($falcoReady -ge 1)
    $falcoKicks = kubectl get pods -n falco -l app.kubernetes.io/name=falcosidekick -o json 2>$null | ConvertFrom-Json
    $kickReady = ($falcoKicks.items | Where-Object { $_.status.phase -eq "Running" } | Measure-Object).Count
    Check "Falcosidekick Running" ($kickReady -ge 1)
}

Write-Host "$y[6] Dynamic decision (live)$z"
$whoPre = kubectl exec -n default deploy/zt-legit -c legit -- wget -qO- http://ztrust-telecom:5001/api/whoami 2>$null
Check "legit client allowed (LOW)" ($whoPre -match '"risk_level":"LOW"')

$attackerCode = kubectl exec -n default deploy/zt-attacker -c attacker -- sh -c "curl -s -o /dev/null -w '%{http_code}' http://ztrust-telecom:5001/api/secret" 2>$null
Check "attacker denied (403)" ($attackerCode -match "403")

Write-Host "$y[7] Risk engine API$z"
$riskHealth = kubectl exec -n default deploy/zt-legit -c legit -- curl -s -o /dev/null -w "%{http_code}" http://ztrust-risk-java.risk.svc.cluster.local:8080/healthz 2>$null
Check "risk engine /healthz (in-cluster)" ($riskHealth -match "200")

Write-Host ""
Write-Host "$c  ================================================================$z"
Write-Host ("$b                  {0} PASSED  |  {1} FAILED$z" -f $script:passed, $script:failed)
Write-Host "$c  ================================================================$z"
if ($script:failed -gt 0) { Write-Host "$r  RESULT: FAILED$z`n"; exit 1 }
Write-Host "$g  RESULT: ALL CHECKS PASSED$z`n"

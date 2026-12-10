param(
    [string]$Url = "http://localhost:8080",
    [string]$Frontend = "cluster.local/ns/default/sa/frontend-sa",
    [int]$StepSeconds = 3
)
$ErrorActionPreference = "Stop"

function Show-Risk([string]$id) {
    try {
        $r = Invoke-RestMethod -Uri "$Url/v1/risk?spiffe_id=$id" -TimeoutSec 5
        Write-Host ("    score={0} level={1}" -f $r.score, $r.level)
    } catch {
        Write-Host "    (risk query failed: $($_.Exception.Message))"
    }
}

Write-Host "=== Live risk simulation for $Frontend ==="
Write-Host "Baseline:"
Show-Risk $Frontend
Start-Sleep -Seconds $StepSeconds

Write-Host "Injecting credential_theft signal ..."
$signal = @{ spiffeId = $Frontend; type = "credential_theft"; source = "simulation" } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "$Url/v1/signals" -ContentType "application/json" -Body $signal | Out-Null
Show-Risk $Frontend
Start-Sleep -Seconds $StepSeconds

Write-Host "Injecting lateral_movement signal ..."
$signal = @{ spiffeId = $Frontend; type = "lateral_movement"; source = "simulation" } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "$Url/v1/signals" -ContentType "application/json" -Body $signal | Out-Null
Show-Risk $Frontend

Write-Host "Risk summary:"
Invoke-RestMethod -Uri "$Url/v1/risk/summary" | ConvertTo-Json -Depth 5

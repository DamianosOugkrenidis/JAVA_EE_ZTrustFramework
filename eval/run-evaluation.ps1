param(
    [string]$Url = "http://localhost:8080",
    [int]$Benign = 200,
    [int]$Attack = 100,
    [int]$Duration = 90,
    [string]$Aggregation = "saturating",
    [int]$Quarantine = 300
)
$ErrorActionPreference = "Stop"
$body = @{
    benign      = $Benign
    attack      = $Attack
    duration    = $Duration
    aggregation = $Aggregation
    quarantine  = $Quarantine
} | ConvertTo-Json

Write-Host "Calling $Url/v1/eval/run ..."
$r = Invoke-RestMethod -Method Post -Uri "$Url/v1/eval/run" -ContentType "application/json" -Body $body
$r | ConvertTo-Json -Depth 6
Write-Host ("Containment={0:P1}  FPR={1:P1}  MTTD={2}s" -f $r.containment, $r.fpr, $r.mttdMean)

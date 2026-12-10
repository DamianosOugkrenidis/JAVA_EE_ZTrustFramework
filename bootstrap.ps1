param(
    [switch]$Install
)
$ErrorActionPreference = "Continue"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

function Have([string]$name) { return [bool](Get-Command $name -ErrorAction SilentlyContinue) }
function OK([string]$t){ Write-Host "  [ok]   $t" -ForegroundColor Green }
function MISS([string]$t){ Write-Host "  [miss] $t" -ForegroundColor Red }

Write-Host "=============================================="
Write-Host "  ZTrust portable bootstrap (Windows)"
Write-Host "=============================================="

$missing = New-Object System.Collections.Generic.List[string]
function Check([string]$name) { if (Have $name) { OK $name } else { MISS $name; $missing.Add($name) } }

Write-Host "-- required --"
Check docker; Check kubectl; Check helm; Check kind; Check istioctl; Check java; Check mvn
Write-Host "-- optional --"
Check opa; Check k6; Check python

if ($missing.Count -eq 0) {
    Write-Host "All tools present. Run: .\menu.bat" -ForegroundColor Green
    exit 0
}

Write-Host ""
Write-Host "Missing: $($missing -join ', ')" -ForegroundColor Yellow

if ($Install) {
    if (Have winget) {
        Write-Host "Installing via winget..."
        $pkgs = @{
            "docker"   = "Docker.DockerDesktop"
            "kubectl"  = "Kubernetes.kubectl"
            "helm"     = "Helm.Helm"
            "kind"     = "Kubernetes.kind"
            "istioctl" = "Istio.IstioCtl"
            "java"     = "EclipseAdoptium.Temurin.17.JDK"
            "mvn"      = "Apache.Maven"
            "opa"      = "OpenPolicyAgent.Opa"
            "k6"       = "Grafana.k6"
            "python"   = "Python.Python.3.12"
        }
        foreach ($m in $missing) {
            if ($pkgs.ContainsKey($m)) {
                Write-Host "  winget install $($pkgs[$m]) ..."
                winget install --id $pkgs[$m] -e --accept-source-agreements --accept-package-agreements 2>$null
            }
        }
    } else {
        Write-Host "winget not available. Install manually (see README)." -ForegroundColor Yellow
    }
} else {
    Write-Host ""
    Write-Host "Re-run with -Install to attempt automatic installation (winget):" -ForegroundColor Yellow
    Write-Host "  .\bootstrap.ps1 -Install"
}

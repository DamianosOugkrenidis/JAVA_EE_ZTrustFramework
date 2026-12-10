$ErrorActionPreference = "Stop"
param(
    [string]$ClusterName = "ztrust-java"
)

Write-Host "Creating kind cluster '$ClusterName' ..."
kind create cluster --name $ClusterName --wait 120s

Write-Host "Installing Istio + SPIRE + OPA + risk plane ..."
& "$PSScriptRoot\k8s\istio\install.ps1"
& "$PSScriptRoot\k8s\spire\install.ps1"

kubectl label ns default risk istio-injection=enabled --overwrite

& "$PSScriptRoot\k8s\build-images.ps1" -ClusterName $ClusterName
& "$PSScriptRoot\k8s\install.ps1"

Write-Host "Cluster '$ClusterName' ready. Run .\verify.ps1 for acceptance checks."

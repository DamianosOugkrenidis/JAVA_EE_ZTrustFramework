$ErrorActionPreference = "Stop"
param(
    [string]$ClusterName = "ztrust-java"
)
$root = Split-Path -Parent $PSScriptRoot

Write-Host "Building ztrust-risk-java:latest ..."
docker build -t ztrust-risk-java:latest "$root"

Write-Host "Building ztrust-telecom-java:latest ..."
docker build -t ztrust-telecom-java:latest "$root\telecom"

Write-Host "Loading images into kind cluster '$ClusterName' ..."
kind load docker-image ztrust-risk-java:latest --name $ClusterName
kind load docker-image ztrust-telecom-java:latest --name $ClusterName

Write-Host "Images built and loaded."

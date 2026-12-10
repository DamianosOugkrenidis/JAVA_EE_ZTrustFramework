#!/usr/bin/env bash
set -euo pipefail
cluster="${1:-ztrust-java}"
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "Building ztrust-risk-java:latest ..."
docker build -t ztrust-risk-java:latest "$root"

echo "Building ztrust-telecom-java:latest ..."
docker build -t ztrust-telecom-java:latest "$root/telecom"

echo "Loading images into kind cluster '$cluster' ..."
kind load docker-image ztrust-risk-java:latest --name "$cluster"
kind load docker-image ztrust-telecom-java:latest --name "$cluster"

echo "Images built and loaded."

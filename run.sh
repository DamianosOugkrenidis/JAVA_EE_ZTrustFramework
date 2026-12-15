#!/usr/bin/env bash
# Portable execution: brings up the full ZTrust stack via Docker and runs the demo.
set -euo pipefail
cd "$(dirname "$0")"

if ! command -v docker >/dev/null 2>&1; then
    echo "[ERROR] Docker not found. Install Docker Desktop/Engine first."
    exit 1
fi
if ! docker info >/dev/null 2>&1; then
    echo "[ERROR] Docker daemon is not running. Start Docker and retry."
    exit 1
fi

echo "Building and starting the full stack (risk + OPA + telecom)..."
docker compose up -d --build

echo "Waiting for services to be ready..."
for i in $(seq 1 50); do
    if curl -sf "http://localhost:${RISK_PORT:-8080}/healthz" >/dev/null 2>&1; then
        break
    fi
    sleep 3
done

echo ""
echo "READY:"
echo "  Risk engine : http://localhost:${RISK_PORT:-8080}/healthz"
echo "  Dashboard   : http://localhost:${RISK_PORT:-8080}/dashboard"
echo "  OPA         : http://localhost:${OPA_PORT:-8181}/health"
echo "  Telecom     : http://localhost:${TELECOM_PORT:-5001}/healthz"
echo ""
echo "Running the risk-adaptive demo (4 scenarios)..."
docker compose --profile demo up --abort-on-container-exit demo

echo ""
echo "Stop with: docker compose down"

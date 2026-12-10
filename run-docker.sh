#!/usr/bin/env bash
# Portable local run without Kubernetes: risk engine + OPA + telecom via Docker Compose.
set -euo pipefail
cd "$(dirname "$0")"

echo "Building + starting ZTrust local stack (Docker Compose)..."
docker compose up -d --build

echo ""
echo "Waiting for services..."
for i in $(seq 1 30); do
    if curl -sf http://localhost:${RISK_PORT:-8080}/healthz >/dev/null 2>&1; then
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
echo "Stop with: docker compose down"

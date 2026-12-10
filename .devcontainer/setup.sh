#!/usr/bin/env bash
# Devcontainer post-create setup: installs the k8s tooling the base image lacks.
set -uo pipefail

echo "==> Installing kind..."
curl -Lo /tmp/kind https://kind.sigs.k8s.io/dl/latest/kind-linux-amd64
chmod +x /tmp/kind
sudo mv /tmp/kind /usr/local/bin/kind

echo "==> Installing istioctl..."
curl -sL https://istio.io/downloadIstioctl | sh -
sudo mv "$HOME/.istioctl/bin/istioctl" /usr/local/bin/istioctl 2>/dev/null || true

echo "==> Installing OPA..."
curl -sSL -o /tmp/opa https://openpolicyagent.org/downloads/latest/opa_linux_amd64_static
chmod +x /tmp/opa
sudo mv /tmp/opa /usr/local/bin/opa

echo "==> Installing k6..."
if command -v apt-get >/dev/null 2>&1; then
  sudo gpg -k
  sudo gpg --no-default-keyring --keyring /usr/share/keyrings/k6-archive-keyring.gpg \
      --keyserver hkp://keyserver.ubuntu.com:80 --recv-keys C5AD17C747E3415A3642D57D77C6C491D6AC1D69 || true
  echo "deb [signed-by=/usr/share/keyrings/k6-archive-keyring.gpg] https://dl.k6.io/deb stable main" \
      | sudo tee /etc/apt/sources.list.d/k6.list
  sudo apt-get update -qq && sudo apt-get install -y k6 || true
fi

echo "==> Warming Maven dependencies..."
mvn -B -q dependency:go-offline >/dev/null 2>&1 || true

echo "==> Tooling ready. Run: make help"

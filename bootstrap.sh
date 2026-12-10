#!/usr/bin/env bash
# ZTrust bootstrap: detect and (best-effort) install required tools.
set -uo pipefail

green() { printf '\033[92m%s\033[0m\n' "$1"; }
red()   { printf '\033[91m%s\033[0m\n' "$1"; }
yellow(){ printf '\033[93m%s\033[0m\n' "$1"; }
have()  { command -v "$1" >/dev/null 2>&1; }

echo "=============================================="
echo "  ZTrust portable bootstrap"
echo "=============================================="

MISSING=0
check() {
    if have "$1"; then green "  [ok]   $1"; else red "  [miss] $1"; MISSING=$((MISSING+1)); fi
}

echo "-- required --"
check docker
check kubectl
check helm
check kind
check istioctl
check java
check mvn
echo "-- optional --"
check opa
check k6
check python3

if [ "$MISSING" -eq 0 ]; then
    green "All tools present. Run: make kind-up && make verify"
    exit 0
fi

yellow ""
yellow "Missing tools detected. Auto-install where possible:"
yellow ""

OS="$(uname -s 2>/dev/null || echo unknown)"

install_linux() {
    have curl || { red "curl required to auto-install"; return; }
    if ! have kind; then
        echo "  installing kind..."
        curl -Lo ./kind https://kind.sigs.k8s.io/dl/latest/kind-linux-amd64 && chmod +x ./kind && sudo mv ./kind /usr/local/bin/kind || true
    fi
    if ! have kubectl; then
        echo "  installing kubectl..."
        curl -LO "https://dl.k8s.io/release/$(curl -L -s https://dl.k8s.io/release/stable.txt)/bin/linux/amd64/kubectl" && chmod +x kubectl && sudo mv kubectl /usr/local/bin/ || true
    fi
    if ! have helm; then
        echo "  installing helm..."
        curl -fsSL https://raw.githubusercontent.com/helm/helm/main/scripts/get-helm-3 | bash || true
    fi
    if ! have istioctl; then
        echo "  installing istioctl..."
        curl -sL https://istio.io/downloadIstioctl | sh - && sudo mv "$HOME/.istioctl/bin/istioctl" /usr/local/bin/ 2>/dev/null || true
    fi
    if ! have opa; then
        echo "  installing opa..."
        curl -sSL -o opa https://openpolicyagent.org/downloads/latest/opa_linux_amd64_static && chmod +x opa && sudo mv opa /usr/local/bin/opa || true
    fi
}

install_macos() {
    if have brew; then
        echo "  installing via Homebrew..."
        brew install kind kubectl helm istioctl opa k6 2>/dev/null || true
    else
        yellow "  Homebrew not found. Install from https://brew.sh then re-run."
    fi
}

case "$OS" in
    Linux) install_linux ;;
    Darwin) install_macos ;;
    *) yellow "Unknown OS. Install the tools manually (see README)." ;;
esac

echo ""
yellow "Java 17+ and Maven must be installed manually if missing."
yellow "Re-run this script to confirm."

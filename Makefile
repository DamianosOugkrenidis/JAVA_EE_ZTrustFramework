SHELL := /bin/sh
CLUSTER ?= ztrust-java
RISK_NS ?= risk
SENSORS ?= falco

.DEFAULT_GOAL := help
.PHONY: help test build package war docker-build kind-up kind-down deploy sensors verify eval bench demo menu clean opa-test yaml-check

help:
	@echo "ZTrust - portable targets (Windows: use 'make' via Git Bash/WSL, or run the .ps1/.bat)"
	@echo ""
	@echo "  make test          Run unit tests (Maven)"
	@echo "  make package       Build the WAR"
	@echo "  make docker-build  Build Docker images (risk + telecom)"
	@echo "  make kind-up       Create kind cluster + Istio + SPIRE + images"
	@echo "  make deploy        Apply all Kubernetes manifests"
	@echo "  make sensors       Install Falco (and TETRAGON=1 for Tetragon)"
	@echo "  make verify        End-to-end acceptance checks"
	@echo "  make eval          Monte-Carlo evaluation"
	@echo "  make bench         k6 static-vs-adaptive benchmark"
	@echo "  make demo          Full risk-adaptive demo (all scenarios)"
	@echo "  make opa-test      Run OPA policy tests"
	@echo "  make yaml-check    Validate all YAML manifests"
	@echo "  make menu          Launch the interactive command center"
	@echo "  make clean         Remove build artifacts"

test:
	mvn -B test

package:
	mvn -B -DskipTests package

war: package

docker-build:
	docker build -t ztrust-risk-java:latest .
	docker build -t ztrust-telecom-java:latest ./telecom

kind-up: docker-build
	kind create cluster --name $(CLUSTER) --wait 120s || true
	istioctl install -f k8s/istio/istio-extauthz.yaml -y --set profile=demo
	helm repo add spiffe https://spiffe.github.io/helm-charts-hardened
	helm repo update
	helm upgrade --install spire-crds spiffe/spire-crds -n spire-server --create-namespace
	helm upgrade --install spire spiffe/spire -n spire-server
	kubectl label ns default risk istio-injection=enabled --overwrite
	kind load docker-image ztrust-risk-java:latest ztrust-telecom-java:latest --name $(CLUSTER)
	$(MAKE) deploy

kind-down:
	kind delete cluster --name $(CLUSTER)

deploy:
	bash k8s/install.sh

sensors:
	bash k8s/falco/install.sh
	@if [ "$(TETRAGON)" = "1" ]; then bash k8s/tetragon/install.sh; fi

verify:
	bash verify.sh

eval:
	bash eval/run-evaluation.sh

bench:
	bash bench/run-benchmark.sh

demo:
	bash k8s/attacks/run-scenarios.sh --inject || true

opa-test:
	@command -v opa >/dev/null 2>&1 || { echo "OPA CLI required"; exit 1; }
	opa test k8s/opa -v

yaml-check:
	python3 -c "import glob,yaml; fs=glob.glob('k8s/**/*.yaml',recursive=True); [list(yaml.safe_load_all(open(f,encoding='utf-8'))) for f in fs]; print(len(fs),'YAML OK')"

menu:
	@if [ -n "$$WINDIR" ]; then cmd //c menu.bat; else bash menu.sh; fi

clean:
	mvn -B clean || true
	rm -rf target

# Changelog

All notable changes to this project are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.0.0] - 2026-12-10

### Added
- **Risk engine** (Jakarta EE 10 / WildFly 31): time-decayed risk scoring per
  SPIFFE identity with per-type half-life, additive/saturating aggregation,
  EWMA anomaly detection, burst correlation and explainability.
- **Policy decision core**: PBAC + RAdAC logic (identity + static allow-list +
  dynamic risk gate) with cached risk lookup and a fail-closed circuit breaker.
- **Evaluation engine**: Monte-Carlo simulation producing containment, MTTD,
  FPR and a threshold sweep.
- **REST API**: signals, risk assessment, authz check, policy/OPA export,
  quarantine, audit/decisions, findings, evaluation, metrics and dashboard.
- **Security filters**: security headers, rate limiting, API-key ingest, CORS.
- **Runtime sensors**: Falco (custom rules + Falcosidekick webhook) and
  Tetragon (TracingPolicies), both mapped to SPIFFE-tagged risk signals.
- **Telecom workload**: SIP, Diameter, MQTT, RTP/SRTP/RTCP parsers, VoLTE state
  machine, 5G slices and a gRPC telemetry server.
- **Kubernetes deployment**: OPA (envoy ext_authz), Istio, SPIRE, NetworkPolicies,
  autoscaling, monitoring and Jaeger, plus attack/legit fixtures.
- **Cross-platform tooling**: Makefile entrypoint, devcontainer, docker-compose
  local stack, bootstrap scripts, command-center menu (.bat/.ps1/.sh) and
  one-command deploy/verify scripts.
- **Documentation**: detailed README and a Java EE tutorial (Word/PDF).

### Verified (live, Kubernetes)
- 14/14 end-to-end acceptance checks
- 84/84 unit tests, 12/12 OPA policy tests, 28/28 YAML manifests
- 4/4 attack scenarios contained (HTTP 403)
- Dynamic deny: same valid identity passes at LOW, blocked at HIGH

[Unreleased]: https://github.com/DamianosOugkrenidis/JAVA_EE_ZTrustFramework/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/DamianosOugkrenidis/JAVA_EE_ZTrustFramework/releases/tag/v1.0.0

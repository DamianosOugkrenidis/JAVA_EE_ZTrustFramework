# Security Policy

## About this project

This is a research/prototype implementation of risk-adaptive Zero Trust. It
was built to study the idea, not to run production traffic. That said, the
security-relevant paths (mTLS verification, the OPA decision, the reason the
whole thing exists) are written to fail closed — if in doubt, a request is
denied.

## Reporting a problem

If you find a security issue, please do not open a public issue. Open a
private security advisory on the repository, or email the author directly
(see the repository owner's profile). I'd rather hear about it than not.

Useful things to include:

- the request (path, method, caller SPIFFE ID) and what you expected,
- the actual `data.envoy.authz` decision output,
- whether the cluster is running with the full mesh (Istio + SPIRE) or the
  plain Docker stack, since the two behave slightly differently.

## What is in scope

- The authorization logic in `k8s/opa/policy.rego` and `authz/AuthzCore.java`
  (these two are supposed to agree).
- The risk scoring / fail-closed behaviour in the engine.
- Anything that lets a caller bypass the risk gate while keeping a valid
  identity.

## What is not

- The demo images and the attack fixtures — those exist on purpose to be
  "compromised".
- The absence of HA / persistence tuning; this is a prototype.

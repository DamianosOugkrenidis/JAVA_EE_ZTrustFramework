# =============================================================================
# ZTrust Risk-Adaptive Authorization Policy (OPA / Rego v1)
#
# Loaded by opa-envoy-plugin as the Envoy external-authorization decision.
# Decision document: data.envoy.authz.allow  (see plugins.envoy_ext_authz_grpc.path)
#
# It combines:
#   1. the STATIC zero-trust baseline  -> caller SPIFFE identity + allow-list
#   2. the DYNAMIC risk gate           -> per-workload score from ZTrustRisk
#
# The whole point of the thesis: mTLS + SPIFFE prove *who* the caller is, but a
# valid identity can still be compromised. The risk score decides whether that
# identity is *authorized right now*.
# =============================================================================
package envoy.authz

import rego.v1

# -----------------------------------------------------------------------------
# Configuration
# -----------------------------------------------------------------------------

risk_engine_url := "http://ztrust-risk.risk.svc.cluster.local:8080/v1/risk"

# Static allow-list: caller SPIFFE ID -> reachable surface on the protected
# workload. It is loaded from data (data.ztrust.allowlist, mounted from a
# ConfigMap/bundle) so it can evolve without editing the policy; a built-in
# default is used when no data is provided (e.g. in unit tests).
default_allowlist := {
	"cluster.local/ns/default/sa/ztrust-api-sa": {"methods": ["GET", "POST"], "prefixes": ["/api/"]},
	"cluster.local/ns/default/sa/telecom-client": {"methods": ["GET", "POST"], "prefixes": ["/api/"]},
	"cluster.local/ns/default/sa/frontend-sa": {"methods": ["GET", "POST"], "prefixes": ["/api/"]},
}

static_allow := data.ztrust.allowlist if {
	is_object(data.ztrust.allowlist)
	count(data.ztrust.allowlist) > 0
} else := default_allowlist

# -----------------------------------------------------------------------------
# Default decision (deny)
# -----------------------------------------------------------------------------

default allow := {"allowed": false, "allow": false, "status_code": 403}

# -----------------------------------------------------------------------------
# Caller identity: the SPIFFE ID from the mTLS peer certificate.
# Envoy/Istio populate attributes.source.principal with the peer URI SAN.
# XFCC is used as a fallback.
# -----------------------------------------------------------------------------

caller := principal if {
	principal := input.attributes.source.principal
	principal != ""
} else := principal if {
	xfcc := input.attributes.request.http.headers["x-forwarded-client-cert"]
	principal := parse_xfcc(xfcc)
	principal != ""
} else := ""

parse_xfcc(xfcc) := id if {
	some part in split(xfcc, ";")
	trimmed := trim_space(part)
	startswith(trimmed, "By=")
	id := substring(trimmed, 3, -1)
}

# -----------------------------------------------------------------------------
# Dynamic risk: query the risk engine for the caller's current score.
# An explicit override (data.ztrust.risk_state) takes precedence: it is the seam
# used by `opa test` and for offline what-if analysis, and avoids a live call.
# Fail-closed: if the engine is unreachable or slow, treat the caller as HIGH.
# -----------------------------------------------------------------------------

risk := r if {
	r := data.ztrust.risk_state[caller]
	is_object(r)
} else := body if {
	resp := http.send({
		"method": "GET",
		"url": sprintf("%s?spiffe_id=%s", [risk_engine_url, urlquery.encode(caller)]),
		"timeout": "150ms",
		"cache": true,
		"force_cache": false,
	})
	resp.status_code == 200
	body := resp.body
} else := {"score": 100, "level": "HIGH", "fail_closed": true}

# -----------------------------------------------------------------------------
# Decision logic
# -----------------------------------------------------------------------------

# permit := a request is permitted when it is an ops probe, or it passes BOTH
# the static identity allow-list AND the dynamic risk gate.
permit if {
	is_ops
}

permit if {
	not is_ops
	static_ok
	not blocked_by_risk
}

static_ok if {
	rule := static_allow[caller]
	method := input.attributes.request.http.method
	path := input.attributes.request.http.path
	method in rule.methods
	some prefix in rule.prefixes
	startswith(path, prefix)
}

# HIGH risk -> deny everything. MEDIUM risk -> deny state-changing methods.
blocked_by_risk if {
	risk.level == "HIGH"
}

blocked_by_risk if {
	risk.level == "MEDIUM"
	is_write
}

is_write if {
	input.attributes.request.http.method in ["POST", "PUT", "PATCH", "DELETE"]
}

# kubelet probes / metrics carry no mesh identity and must not be gated.
is_ops if { startswith(input.attributes.request.http.path, "/healthz") }
is_ops if { startswith(input.attributes.request.http.path, "/ready") }
is_ops if { startswith(input.attributes.request.http.path, "/metrics") }

# -----------------------------------------------------------------------------
# Response: enrich the allow decision with the risk context so the decision is
# observable in Envoy access logs / metrics.
# -----------------------------------------------------------------------------

allow := {
	"allowed": true,
	"allow": true,
	"headers": risk_headers,
} if {
	permit
}

risk_headers := headers if {
	not is_ops
	headers := {
		"x-ztrust-risk-score": sprintf("%v", [risk.score]),
		"x-ztrust-risk-level": risk.level,
		"x-ztrust-identity": caller,
	}
} else := {} if {
	is_ops
}

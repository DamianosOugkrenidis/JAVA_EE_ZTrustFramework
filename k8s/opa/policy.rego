# =============================================================================
# ZTrust Risk-Adaptive Authorization Policy (OPA / Rego v1)
#
# Loaded by opa-envoy-plugin as the Envoy external-authorization decision.
# Decision document: data.envoy.authz.allow  (see plugins.envoy_ext_authz_grpc.path)
#
# It combines:
#   1. the STATIC zero-trust baseline  -> caller SPIFFE identity + allow-list
#   2. the DYNAMIC risk gate           -> per-workload score from the risk engine
#
# mTLS + SPIFFE prove *who* the caller is, but a valid identity can still be
# compromised. The risk score decides whether that identity is authorized now.
# =============================================================================
package envoy.authz

import rego.v1

# -----------------------------------------------------------------------------
# Configuration
# -----------------------------------------------------------------------------

# Where to fetch live risk when data.ztrust.risk_state has no entry.
# Overridable via data (Docker sets http://ztrust-risk-java:8080/v1/risk).
risk_engine_url := url if {
	url := data.ztrust.risk_engine_url
	is_string(url)
}

risk_engine_url := "http://ztrust-risk.risk.svc.cluster.local:8080/v1/risk" if {
	not data.ztrust.risk_engine_url
}

# Static allow-list: caller SPIFFE ID -> reachable surface on the protected
# workload. Loaded from data so it evolves without editing the policy; a
# built-in default is used when no data is provided (e.g. in unit tests).
default_allowlist := {
	"cluster.local/ns/default/sa/ztrust-api-sa": {"methods": ["GET", "POST"], "prefixes": ["/api/"]},
	"cluster.local/ns/default/sa/telecom-client": {"methods": ["GET", "POST"], "prefixes": ["/api/"]},
	"cluster.local/ns/default/sa/frontend-sa": {"methods": ["GET", "POST"], "prefixes": ["/api/"]},
}

static_allow := a if {
	a := data.ztrust.allowlist
	is_object(a)
	count(a) > 0
}

static_allow := default_allowlist if {
	not valid_allowlist
}

valid_allowlist if {
	is_object(data.ztrust.allowlist)
	count(data.ztrust.allowlist) > 0
}

# -----------------------------------------------------------------------------
# Default decision (deny)
# -----------------------------------------------------------------------------

default allow := {"allowed": false, "allow": false, "status_code": 403}

# -----------------------------------------------------------------------------
# Caller identity: the SPIFFE ID from the mTLS peer certificate.
# Envoy/Istio populate attributes.source.principal with the peer URI SAN.
# XFCC is used as a fallback.
# -----------------------------------------------------------------------------

caller := p if {
	p := object.get(input, ["attributes", "source", "principal"], "")
	p != ""
}

caller := p if {
	object.get(input, ["attributes", "source", "principal"], "") == ""
	xfcc := object.get(input, ["attributes", "request", "http", "headers", "x-forwarded-client-cert"], "")
	xfcc != ""
	p := parse_xfcc(xfcc)
}

caller := "" if {
	object.get(input, ["attributes", "source", "principal"], "") == ""
	object.get(input, ["attributes", "request", "http", "headers", "x-forwarded-client-cert"], "") == ""
}

parse_xfcc(xfcc) := id if {
	some part in split(xfcc, ";")
	trimmed := trim_space(part)
	startswith(trimmed, "By=")
	id := substring(trimmed, 3, -1)
}

# -----------------------------------------------------------------------------
# Dynamic risk for the caller.
# Precedence: explicit override (data.ztrust.risk_state) -> live pull -> fail-closed.
# Fail-closed: if the caller is unknown or the engine is unreachable, HIGH.
# -----------------------------------------------------------------------------

risk := r if {
	r := data.ztrust.risk_state[caller]
	is_object(r)
}

risk := body if {
	not data.ztrust.risk_state[caller]
	caller != ""
	resp := http.send({
		"method": "GET",
		"url": sprintf("%s?spiffe_id=%s", [risk_engine_url, urlquery.encode(caller)]),
		"timeout": "300ms",
		"cache": true,
		"force_cache": false,
	})
	resp.status_code == 200
	body := resp.body
}

risk := {"score": 100, "level": "HIGH", "fail_closed": true} if {
	not data.ztrust.risk_state[caller]
	not live_risk_ok
}

live_risk_ok if {
	caller != ""
	resp := http.send({
		"method": "GET",
		"url": sprintf("%s?spiffe_id=%s", [risk_engine_url, urlquery.encode(caller)]),
		"timeout": "300ms",
		"cache": true,
		"force_cache": false,
	})
	resp.status_code == 200
}

# -----------------------------------------------------------------------------
# Decision logic
# -----------------------------------------------------------------------------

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

is_ops if { startswith(input.attributes.request.http.path, "/healthz") }
is_ops if { startswith(input.attributes.request.http.path, "/ready") }
is_ops if { startswith(input.attributes.request.http.path, "/metrics") }

# -----------------------------------------------------------------------------
# Response: enrich the allow decision with the risk context.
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
}

risk_headers := {} if {
	is_ops
}

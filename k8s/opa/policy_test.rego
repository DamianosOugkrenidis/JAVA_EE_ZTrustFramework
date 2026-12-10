# =============================================================================
# Unit tests for the risk-adaptive authorization policy.
#
#   opa test k8s/risk/opa -v
#
# The live risk lookup is stubbed through data.ztrust.risk_state (see the first
# branch of `risk` in policy.rego), so the decision logic is tested without a
# running ZTrustRisk instance or network access.
# =============================================================================
package envoy.authz

import rego.v1

frontend := "cluster.local/ns/default/sa/frontend-sa"
stranger := "cluster.local/ns/default/sa/evil-sa"

# Helper: build an Envoy ext_authz CheckRequest subset.
inp(principal, method, path) := {
	"attributes": {
		"source": {"principal": principal},
		"request": {"http": {"method": method, "path": path, "headers": {}}},
	},
}

# --- ops surface is never gated ----------------------------------------------

test_ops_health_allowed if {
	allow.allowed == true with input as inp(frontend, "GET", "/healthz")
}

test_ops_ready_allowed if {
	allow.allowed == true with input as inp(frontend, "GET", "/ready")
}

# --- LOW risk: allowed --------------------------------------------------------

test_low_risk_read_allowed if {
	allow.allowed == true with input as inp(frontend, "GET", "/api/nodes")
		with data.ztrust.risk_state as {frontend: {"score": 12, "level": "LOW"}}
}

test_low_risk_write_allowed if {
	allow.allowed == true with input as inp(frontend, "POST", "/api/nodes")
		with data.ztrust.risk_state as {frontend: {"score": 12, "level": "LOW"}}
}

test_decision_exposes_risk_headers if {
	decision := allow with input as inp(frontend, "GET", "/api/nodes")
		with data.ztrust.risk_state as {frontend: {"score": 12, "level": "LOW"}}
	decision.headers["x-ztrust-risk-level"] == "LOW"
	decision.headers["x-ztrust-identity"] == frontend
}

# --- MEDIUM risk: reads allowed, writes denied --------------------------------

test_medium_risk_read_allowed if {
	allow.allowed == true with input as inp(frontend, "GET", "/api/nodes")
		with data.ztrust.risk_state as {frontend: {"score": 55, "level": "MEDIUM"}}
}

test_medium_risk_write_denied if {
	allow.allowed == false with input as inp(frontend, "POST", "/api/nodes")
		with data.ztrust.risk_state as {frontend: {"score": 55, "level": "MEDIUM"}}
}

# --- HIGH risk: everything denied (this is also the fail-closed result) -------

test_high_risk_read_denied if {
	allow.allowed == false with input as inp(frontend, "GET", "/api/nodes")
		with data.ztrust.risk_state as {frontend: {"score": 88, "level": "HIGH"}}
}

# --- identity (static) gate still applies -------------------------------------

test_unknown_caller_denied if {
	allow.allowed == false with input as inp(stranger, "GET", "/api/nodes")
}

test_static_path_not_allowed_denied if {
	allow.allowed == false with input as inp(frontend, "GET", "/admin")
		with data.ztrust.risk_state as {frontend: {"score": 1, "level": "LOW"}}
}

# --- data-driven allow-list (data.ztrust.allowlist) ---------------------------

test_data_allowlist_is_used if {
	allow.allowed == true with input as inp(frontend, "GET", "/api/nodes")
		with data.ztrust.allowlist as {frontend: {"methods": ["GET"], "prefixes": ["/api/"]}}
		with data.ztrust.risk_state as {frontend: {"score": 5, "level": "LOW"}}
}

test_data_allowlist_denies_unknown if {
	allow.allowed == false with input as inp(frontend, "GET", "/api/nodes")
		with data.ztrust.allowlist as {"cluster.local/ns/default/sa/other": {"methods": ["GET"], "prefixes": ["/api/"]}}
		with data.ztrust.risk_state as {frontend: {"score": 5, "level": "LOW"}}
}

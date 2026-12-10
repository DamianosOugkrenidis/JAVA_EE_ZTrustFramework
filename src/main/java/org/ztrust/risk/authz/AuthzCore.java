package org.ztrust.risk.authz;

import java.util.Map;

import org.ztrust.risk.policy.PolicyService;

/**
 * Pure authorization logic (identity + static allow-list + dynamic risk gate).
 * Mirrors the logic used by the Envoy ext_authz adapter.
 */
public final class AuthzCore {

    private AuthzCore() {
    }

    public static String principalFromXfcc(String xfcc) {
        if (xfcc == null || xfcc.isBlank()) {
            return null;
        }
        for (String part : xfcc.split(";")) {
            String t = part.trim();
            if (t.regionMatches(true, 0, "By=", 0, 3)) {
                String id = t.substring(3).trim();
                if (id.regionMatches(true, 0, "spiffe://", 0, 9)) {
                    id = id.substring(9);
                }
                return id.isBlank() ? null : id;
            }
        }
        return null;
    }

    public static boolean isWrite(String method) {
        return "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method);
    }

    public static String sensitivity(String method, String path, Map<String, String> map) {
        for (var e : map.entrySet()) {
            if (path.startsWith(e.getKey())) {
                return e.getValue();
            }
        }
        return isWrite(method) ? "write" : "normal";
    }

    public static AuthzDecision decide(String principal, String method, String path, String level,
                                       double score, String sensitivity, PolicyService policy) {
        if (principal == null || principal.isBlank()) {
            return AuthzDecision.deny("no workload identity", sensitivity, level, score);
        }
        if (!policy.allows(principal, method, path)) {
            return AuthzDecision.deny("principal/method/path not allowed", sensitivity, level, score);
        }
        if ("HIGH".equalsIgnoreCase(level)) {
            return AuthzDecision.deny("risk HIGH", sensitivity, level, score);
        }
        if ("MEDIUM".equalsIgnoreCase(level) && isWrite(method)) {
            return AuthzDecision.deny("risk MEDIUM: writes denied", sensitivity, level, score);
        }
        return AuthzDecision.allow(sensitivity, level, score);
    }
}

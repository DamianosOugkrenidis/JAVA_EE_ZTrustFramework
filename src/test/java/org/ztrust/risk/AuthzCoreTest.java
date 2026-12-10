package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.authz.AuthzCore;
import org.ztrust.risk.authz.AuthzOptions;
import org.ztrust.risk.policy.PolicyService;

class AuthzCoreTest {

    private static final String FRONTEND = "cluster.local/ns/default/sa/frontend-sa";
    private final PolicyService policy = new PolicyService();
    private final AuthzOptions options = new AuthzOptions();

    @Test
    void principalFromXfcc() {
        assertEquals(FRONTEND, AuthzCore.principalFromXfcc("By=spiffe://" + FRONTEND + ";Hash=abc"));
        assertNull(AuthzCore.principalFromXfcc(""));
        assertNull(AuthzCore.principalFromXfcc("By="));
    }

    @Test
    void sensitivityMapping() {
        assertEquals("normal", AuthzCore.sensitivity("GET", "/api/nodes", options.sensitivity));
        assertEquals("write", AuthzCore.sensitivity("POST", "/api/nodes", options.sensitivity));
        assertEquals("sensitive", AuthzCore.sensitivity("GET", "/admin/users", options.sensitivity));
    }

    @Test
    void lowRiskAllowed() {
        var d = AuthzCore.decide(FRONTEND, "GET", "/api/nodes", "LOW", 10, "normal", policy);
        assertTrue(d.isAllowed());
    }

    @Test
    void mediumRiskWriteDenied() {
        var read = AuthzCore.decide(FRONTEND, "GET", "/api/nodes", "MEDIUM", 55, "normal", policy);
        var write = AuthzCore.decide(FRONTEND, "POST", "/api/nodes", "MEDIUM", 55, "write", policy);
        assertTrue(read.isAllowed());
        assertFalse(write.isAllowed());
    }

    @Test
    void highRiskDenied() {
        var d = AuthzCore.decide(FRONTEND, "GET", "/api/nodes", "HIGH", 90, "normal", policy);
        assertFalse(d.isAllowed());
    }

    @Test
    void unknownPrincipalDenied() {
        var d = AuthzCore.decide("evil", "GET", "/api/nodes", "LOW", 0, "normal", policy);
        assertFalse(d.isAllowed());
    }

    @Test
    void missingIdentityDenied() {
        var d = AuthzCore.decide(null, "GET", "/api/nodes", "LOW", 0, "normal", policy);
        assertFalse(d.isAllowed());
    }
}

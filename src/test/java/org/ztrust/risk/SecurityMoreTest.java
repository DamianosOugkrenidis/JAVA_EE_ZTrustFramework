package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.authz.AuthzCore;
import org.ztrust.risk.authz.AuthzOptions;
import org.ztrust.risk.authz.CircuitBreaker;
import org.ztrust.risk.authz.RiskLookup;
import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.eval.MutableClock;
import org.ztrust.risk.model.RiskOptions;
import org.ztrust.risk.model.RiskSignal;
import org.ztrust.risk.policy.PolicyService;

class SecurityMoreTest {

    private static final String FRONTEND = "cluster.local/ns/default/sa/frontend-sa";
    private final PolicyService policy = new PolicyService();
    private final AuthzOptions options = new AuthzOptions();

    @Test
    void isWriteDetection() {
        assertTrue(AuthzCore.isWrite("POST"));
        assertTrue(AuthzCore.isWrite("DELETE"));
        assertFalse(AuthzCore.isWrite("GET"));
    }

    @Test
    void xfccWithoutByIsNull() {
        assertNull(AuthzCore.principalFromXfcc("Hash=abc"));
        assertNull(AuthzCore.principalFromXfcc("junk"));
        assertEquals("a/b", AuthzCore.principalFromXfcc("By=spiffe://a/b;Hash=x"));
    }

    @Test
    void sensitivityMapping() {
        assertEquals("normal", AuthzCore.sensitivity("GET", "/api/nodes", options.sensitivity));
        assertEquals("write", AuthzCore.sensitivity("POST", "/api/nodes", options.sensitivity));
        assertEquals("sensitive", AuthzCore.sensitivity("GET", "/admin/users", options.sensitivity));
    }

    @Test
    void lowRiskReadAllowed() {
        assertTrue(AuthzCore.decide(FRONTEND, "GET", "/api/nodes", "LOW", 10, "normal", policy).isAllowed());
    }

    @Test
    void mediumRiskReadAllowedWriteDenied() {
        assertTrue(AuthzCore.decide(FRONTEND, "GET", "/api/nodes", "MEDIUM", 55, "normal", policy).isAllowed());
        assertFalse(AuthzCore.decide(FRONTEND, "POST", "/api/nodes", "MEDIUM", 55, "write", policy).isAllowed());
    }

    @Test
    void highRiskDenied() {
        assertFalse(AuthzCore.decide(FRONTEND, "GET", "/api/nodes", "HIGH", 90, "normal", policy).isAllowed());
    }

    @Test
    void unknownPrincipalDenied() {
        assertFalse(AuthzCore.decide("evil", "GET", "/api/nodes", "LOW", 0, "normal", policy).isAllowed());
    }

    @Test
    void missingIdentityDenied() {
        assertFalse(AuthzCore.decide(null, "GET", "/api/nodes", "LOW", 0, "normal", policy).isAllowed());
    }

    @Test
    void breakerOpensAfterThreshold() {
        var cb = new CircuitBreaker(3, 30_000);
        assertTrue(cb.allow());
        cb.failure();
        cb.failure();
        cb.failure();
        assertTrue(cb.isOpen());
        assertFalse(cb.allow());
    }

    @Test
    void breakerSuccessResets() {
        var cb = new CircuitBreaker(2, 30_000);
        cb.failure();
        cb.success();
        assertEquals(0, cb.failures());
        assertFalse(cb.isOpen());
    }

    @Test
    void breakerHalfOpensAfterCooldown() throws Exception {
        var cb = new CircuitBreaker(1, 40);
        cb.failure();
        assertTrue(cb.isOpen());
        Thread.sleep(70);
        assertFalse(cb.isOpen());
        assertTrue(cb.allow());
    }

    @Test
    void riskLookupReturnsLevelAndCaches() {
        var engine = new RiskEngine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        engine.addSignal(new RiskSignal(FRONTEND, "privilege_escalation", 8, 10, "falco", 0));
        var lookup = new RiskLookup(engine, 1000, 5, 10_000);

        assertEquals("HIGH", lookup.get(FRONTEND, "normal").getLevel());
        assertEquals("HIGH", lookup.get(FRONTEND, "normal").getLevel());
        assertFalse(lookup.breaker().isOpen());
    }
}

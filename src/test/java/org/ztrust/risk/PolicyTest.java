package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.ztrust.risk.policy.PolicyService;
import org.ztrust.risk.policy.Rule;

class PolicyTest {

    @Test
    void seededAllowListWorks() {
        var p = new PolicyService();
        assertTrue(p.allows("cluster.local/ns/default/sa/ztrust-api-sa", "GET", "/api/nodes"));
        assertFalse(p.allows("cluster.local/ns/default/sa/ztrust-api-sa", "DELETE", "/api/nodes"));
        assertFalse(p.allows("unknown", "GET", "/api/nodes"));
    }

    @Test
    void upsertAndDelete() {
        var p = new PolicyService();
        p.upsert("x", new Rule(List.of("GET"), List.of("/api/")));
        assertTrue(p.allows("x", "GET", "/api/1"));
        assertTrue(p.delete("x"));
        assertFalse(p.allows("x", "GET", "/api/1"));
    }
}

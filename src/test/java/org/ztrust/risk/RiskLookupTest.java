package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.authz.RiskLookup;
import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.eval.MutableClock;
import org.ztrust.risk.model.RiskOptions;
import org.ztrust.risk.model.RiskSignal;

class RiskLookupTest {

    private static final String ID = "cluster.local/ns/default/sa/telecom-sa";

    @Test
    void returnsLevelAndCaches() {
        var engine = new RiskEngine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        engine.addSignal(new RiskSignal(ID, "privilege_escalation", 8, 10, "falco", 0));

        var lookup = new RiskLookup(engine, 1000, 5, 10_000);

        var first = lookup.get(ID, "normal");
        assertEquals("HIGH", first.getLevel());

        var second = lookup.get(ID, "normal");
        assertEquals("HIGH", second.getLevel());
        assertFalse(lookup.breaker().isOpen());
    }
}

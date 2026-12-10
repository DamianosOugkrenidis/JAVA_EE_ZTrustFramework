package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.eval.MutableClock;
import org.ztrust.risk.model.*;

class RiskEngineMoreTest {

    private static final String ID = "cluster.local/ns/default/sa/telecom-sa";

    private static RiskEngine engine(RiskOptions o, MutableClock c) {
        return new RiskEngine(o, c);
    }

    private static RiskSignal sig(String id, String type, int sev, double weight) {
        return new RiskSignal(id, type, sev, weight, "test", 0);
    }

    @Test
    void upsertFindingSetsBaseRiskAndIsIdempotentMax() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        e.upsertFinding(new VulnerabilityFinding(ID, "CVE-1", "CRITICAL", 55));
        assertEquals(55, e.assess(ID).getBaseRisk(), 0.01);

        e.upsertFinding(new VulnerabilityFinding(ID, "CVE-2", "LOW", 5));
        assertEquals(55, e.assess(ID).getBaseRisk(), 0.01);
    }

    @Test
    void mitigationSignalReducesRisk() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        e.addSignal(sig(ID, "privilege_escalation", 8, 10)); // 80
        RiskSignal m = new RiskSignal(ID, "mitigation", 1, 15, "mitigation", 0);
        e.addSignal(m);                                      // -15
        assertEquals(65, e.assess(ID).getScore(), 0.01);
    }

    @Test
    void saturatingAggregationHasDiminishingReturns() {
        RiskOptions o = new RiskOptions();
        o.aggregation = AggregationMode.SATURATING;
        o.saturationK = 40;
        var e = engine(o, new MutableClock(Instant.EPOCH));
        e.addSignal(sig(ID, "lateral_movement", 4, 10)); // 40 -> 63.21
        assertEquals(63.21, e.assess(ID).getScore(), 0.1);
    }

    @Test
    void perTypeHalfLifeIsApplied() {
        var clock = new MutableClock(Instant.EPOCH);
        var e = engine(new RiskOptions(), clock);
        e.addSignal(sig(ID, "credential_theft", 9, 10)); // 90, half-life 180
        clock.set(Instant.EPOCH.plusSeconds(180));
        assertEquals(45, e.assess(ID).getScore(), 0.1);
    }

    @Test
    void quarantineKeepsHighDuringCooldown() {
        var clock = new MutableClock(Instant.EPOCH);
        RiskOptions o = new RiskOptions();
        o.quarantineSeconds = 300;
        var e = engine(o, clock);
        e.addSignal(sig(ID, "privilege_escalation", 8, 10));
        assertTrue(e.assess(ID).isQuarantined());

        clock.set(Instant.EPOCH.plusSeconds(130));
        assertTrue(e.assess(ID).isQuarantined());

        clock.set(Instant.EPOCH.plusSeconds(430));
        assertFalse(e.assess(ID).isQuarantined());
    }

    @Test
    void clearQuarantineLiftsQuarantine() {
        var clock = new MutableClock(Instant.EPOCH);
        RiskOptions o = new RiskOptions();
        o.quarantineSeconds = 300;
        var e = engine(o, clock);
        e.addSignal(sig(ID, "privilege_escalation", 8, 10));
        assertTrue(e.clearQuarantine(ID));
        assertFalse(e.assess(ID).isQuarantined());
        assertFalse(e.clearQuarantine("nope"));
    }

    @Test
    void snapshotRestoreRoundTrips() {
        var clock = new MutableClock(Instant.EPOCH);
        var e1 = engine(new RiskOptions(), clock);
        e1.upsertFinding(new VulnerabilityFinding(ID, "CVE", "CRITICAL", 55));
        e1.addSignal(sig(ID, "privilege_escalation", 8, 10));

        var e2 = engine(new RiskOptions(), clock);
        e2.restore(e1.snapshot());

        assertEquals(e1.assess(ID).getScore(), e2.assess(ID).getScore(), 0.01);
        assertEquals(55, e2.assess(ID).getBaseRisk(), 0.01);
    }

    @Test
    void auditTrailRecordsEvents() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        e.addSignal(sig(ID, "lateral_movement", 5, 8));
        e.note("assess", e.assess(ID), "query");
        var audit = e.getAudit(10);
        assertTrue(audit.stream().anyMatch(a -> "signal".equals(a.getKind())));
        assertTrue(audit.stream().anyMatch(a -> "assess".equals(a.getKind())));
    }

    @Test
    void historyIsRecordedAndBounded() {
        var clock = new MutableClock(Instant.EPOCH);
        var e = engine(new RiskOptions(), clock);
        e.addSignal(sig(ID, "lateral_movement", 5, 8));
        e.assess(ID);
        assertTrue(e.history(ID, 100).size() >= 2);
        assertTrue(e.history(ID, 1).size() == 1);
    }

    @Test
    void assessManyReturnsOnePerIdentity() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        e.addSignal(sig("a", "lateral_movement", 5, 8));
        var results = e.assessMany(List.of("a", "b"));
        assertEquals(2, results.size());
        assertEquals(RiskLevel.LOW, results.get(1).getLevel());
    }

    @Test
    void summarizeCountsLevels() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        e.addSignal(sig("high", "privilege_escalation", 9, 10));
        e.addSignal(sig("med", "lateral_movement", 5, 9));
        e.addSignal(sig("low", "runtime_anomaly", 1, 1));
        var s = e.summarize(2);
        assertEquals(3, s.getTotal());
        assertEquals(1, s.getHigh());
        assertEquals(1, s.getMedium());
        assertEquals(1, s.getLow());
        assertEquals(2, s.getTopRisk().size());
    }

    @Test
    void resetClearsState() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        e.addSignal(sig(ID, "lateral_movement", 5, 8));
        assertEquals(1, e.workloadCount());
        e.reset();
        assertEquals(0, e.workloadCount());
    }

    @Test
    void profileChangesClassification() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        e.addSignal(sig(ID, "lateral_movement", 5, 11)); // 55
        assertEquals(RiskLevel.MEDIUM, e.assess(ID, "normal").getLevel());
        assertEquals(RiskLevel.HIGH, e.assess(ID, "sensitive").getLevel());
    }

    @Test
    void classifyUsesThresholds() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        assertEquals(RiskLevel.LOW, e.classify(10));
        assertEquals(RiskLevel.MEDIUM, e.classify(50));
        assertEquals(RiskLevel.HIGH, e.classify(80));
    }

    @Test
    void missingSpiffeIdThrows() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        assertThrows(IllegalArgumentException.class, () -> e.addSignal(new RiskSignal()));
    }

    @Test
    void workloadCountTracksIdentities() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        e.addSignal(sig("a", "runtime_anomaly", 3, 5));
        e.addSignal(sig("b", "runtime_anomaly", 3, 5));
        assertEquals(2, e.workloadCount());
    }
}


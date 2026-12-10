package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.ztrust.risk.engine.AnomalyDetector;
import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.engine.SignalCorrelator;
import org.ztrust.risk.model.*;

class RiskEngineTest {

    private static final String ID = "cluster.local/ns/default/sa/telecom-sa";

    static final class MutableClock extends Clock {
        private Instant now;
        MutableClock(Instant i) { this.now = i; }
        void set(Instant i) { this.now = i; }
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }

    private static RiskEngine engine(RiskOptions o, MutableClock c) {
        return new RiskEngine(o, c);
    }

    private static RiskSignal signal(String type, int sev, double weight) {
        RiskSignal s = new RiskSignal();
        s.setSpiffeId(ID);
        s.setType(type);
        s.setSeverity(sev);
        s.setWeight(weight);
        return s;
    }

    @Test
    void unknownWorkloadIsLow() {
        var e = engine(new RiskOptions(), new MutableClock(Instant.EPOCH));
        var a = e.assess(ID);
        assertEquals(0, a.getScore(), 1e-6);
        assertEquals(RiskLevel.LOW, a.getLevel());
    }

    @Test
    void signalDecaysWithHalfLife() {
        var clock = new MutableClock(Instant.EPOCH);
        var e = engine(new RiskOptions(), clock);

        e.addSignal(signal("privilege_escalation", 8, 10));
        assertEquals(80, e.assess(ID).getScore(), 0.01);

        clock.set(Instant.EPOCH.plusSeconds(120));
        assertEquals(40, e.assess(ID).getScore(), 0.01);
        assertEquals(RiskLevel.MEDIUM, e.assess(ID).getLevel());

        clock.set(Instant.EPOCH.plusSeconds(240));
        assertEquals(20, e.assess(ID).getScore(), 0.01);
        assertEquals(RiskLevel.LOW, e.assess(ID).getLevel());
    }

    @Test
    void catalogFillsMissingSeverityAndWeight() {
        var clock = new MutableClock(Instant.EPOCH);
        var e = engine(new RiskOptions(), clock);
        e.addSignal(signal("privilege_escalation", 0, 0));
        assertEquals(80, e.assess(ID).getScore(), 0.01);
    }

    @Test
    void mitigationReducesScore() {
        var clock = new MutableClock(Instant.EPOCH);
        var e = engine(new RiskOptions(), clock);
        e.addSignal(signal("privilege_escalation", 8, 10)); // 80
        RiskSignal m = signal("mitigation", 1, 15);
        m.setSource("mitigation");
        e.addSignal(m);                                     // -15
        assertEquals(65, e.assess(ID).getScore(), 0.01);
    }

    @Test
    void saturatingAggregation() {
        var clock = new MutableClock(Instant.EPOCH);
        RiskOptions o = new RiskOptions();
        o.aggregation = AggregationMode.SATURATING;
        o.saturationK = 40;
        var e = engine(o, clock);

        e.addSignal(signal("lateral_movement", 4, 10)); // value 40 -> 63.21
        assertEquals(63.21, e.assess(ID).getScore(), 0.1);
    }

    @Test
    void quarantineKeepsHighDuringCooldown() {
        var clock = new MutableClock(Instant.EPOCH);
        RiskOptions o = new RiskOptions();
        o.quarantineSeconds = 300;
        var e = engine(o, clock);

        e.addSignal(signal("privilege_escalation", 8, 10)); // 80 -> HIGH
        assertTrue(e.assess(ID).isQuarantined());

        clock.set(Instant.EPOCH.plusSeconds(130));
        var mid = e.assess(ID);
        assertTrue(mid.getScore() < 70);
        assertEquals(RiskLevel.HIGH, mid.getLevel()); // quarantine holds
        assertTrue(mid.isQuarantined());

        clock.set(Instant.EPOCH.plusSeconds(430));
        assertFalse(e.assess(ID).isQuarantined());
    }

    @Test
    void historyIsRecorded() {
        var clock = new MutableClock(Instant.EPOCH);
        var e = engine(new RiskOptions(), clock);
        e.addSignal(signal("lateral_movement", 5, 8));
        e.assess(ID);
        assertTrue(e.history(ID, 100).size() >= 2);
    }

    @Test
    void snapshotRestoreRoundTripsState() {
        var clock = new MutableClock(Instant.EPOCH);
        var src = engine(new RiskOptions(), clock);
        src.upsertFinding(new VulnerabilityFinding(ID, "CVE-X", "CRITICAL", 55));
        src.addSignal(signal("privilege_escalation", 8, 10));

        var snap = src.snapshot();

        var dst = engine(new RiskOptions(), clock);
        dst.restore(snap);

        assertEquals(src.assess(ID).getScore(), dst.assess(ID).getScore(), 0.01);
        assertEquals(55, dst.assess(ID).getBaseRisk(), 0.01);
    }

    @Test
    void profileChangesClassification() {
        var clock = new MutableClock(Instant.EPOCH);
        var e = engine(new RiskOptions(), clock);
        e.addSignal(signal("lateral_movement", 5, 11)); // 55
        assertEquals(RiskLevel.MEDIUM, e.assess(ID, "normal").getLevel());
        assertEquals(RiskLevel.HIGH, e.assess(ID, "sensitive").getLevel());
    }

    @Test
    void anomalyDetectorFlagsOutlier() {
        var d = new AnomalyDetector(0.3, 3.0, 5);
        for (int i = 0; i < 10; i++) d.observe("k", 1.0);
        var r = d.observe("k", 10.0);
        assertTrue(r.anomaly);
        assertTrue(r.zScore > 3);
    }

    @Test
    void correlatorDetectsBurst() {
        var c = new SignalCorrelator(10, 3);
        Instant t = Instant.EPOCH;
        assertFalse(c.isBurst("k", t));
        assertFalse(c.isBurst("k", t.plusSeconds(1)));
        assertTrue(c.isBurst("k", t.plusSeconds(2)));
    }
}

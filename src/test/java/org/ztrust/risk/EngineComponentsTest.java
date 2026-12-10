package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.engine.AnomalyDetector;
import org.ztrust.risk.engine.RiskExplainer;
import org.ztrust.risk.engine.RiskProfiles;
import org.ztrust.risk.engine.SignalCorrelator;
import org.ztrust.risk.model.RiskAssessment;
import org.ztrust.risk.model.RiskLevel;
import org.ztrust.risk.model.RiskProfile;
import org.ztrust.risk.model.SignalContribution;

class EngineComponentsTest {

    @Test
    void anomalyFlagsOutlier() {
        var d = new AnomalyDetector(0.3, 3.0, 5);
        for (int i = 0; i < 10; i++) {
            d.observe("k", 1.0);
        }
        var r = d.observe("k", 10.0);
        assertTrue(r.anomaly);
        assertTrue(r.zScore > 3);
    }

    @Test
    void anomalyFirstSampleIsNotAnomaly() {
        var d = new AnomalyDetector(0.3, 3.0, 5);
        var r = d.observe("x", 5.0);
        assertFalse(r.anomaly);
        assertEquals(1, r.samples);
    }

    @Test
    void correlatorDetectsBurst() {
        var c = new SignalCorrelator(10, 3);
        Instant t = Instant.EPOCH;
        assertFalse(c.isBurst("k", t));
        assertFalse(c.isBurst("k", t.plusSeconds(1)));
        assertTrue(c.isBurst("k", t.plusSeconds(2)));
    }

    @Test
    void correlatorExpiresOutsideWindow() {
        var c = new SignalCorrelator(5, 3);
        Instant t = Instant.EPOCH;
        c.register("k", t);
        c.register("k", t.plusSeconds(1));
        assertFalse(c.isBurst("k", t.plusSeconds(30)));
    }

    @Test
    void riskProfilesClassify() {
        assertEquals(RiskLevel.LOW, RiskProfiles.classify(10, new RiskProfile(40, 70)));
        assertEquals(RiskLevel.MEDIUM, RiskProfiles.classify(55, new RiskProfile(40, 70)));
        assertEquals(RiskLevel.HIGH, RiskProfiles.classify(55, new RiskProfile(20, 50)));
        assertEquals(RiskLevel.HIGH, RiskProfiles.classify(90, new RiskProfile(40, 70)));
    }

    @Test
    void explainerReportsDominantAndDynamic() {
        var a = new RiskAssessment("id", 62, RiskLevel.MEDIUM, 10, 2, Instant.EPOCH.toString(),
                List.of(
                        new SignalContribution("lateral_movement", "falco", 30, Instant.EPOCH.toString()),
                        new SignalContribution("recon_scan", "falco", 12, Instant.EPOCH.toString())),
                false, null);
        var ex = RiskExplainer.explain(a, 3);
        assertEquals("lateral_movement", ex.getDominantType());
        assertEquals(42, ex.getDynamicRisk(), 0.01);
        assertEquals(10, ex.getBaseRisk(), 0.01);
        assertEquals(2, ex.getTopContributions().size());
    }
}

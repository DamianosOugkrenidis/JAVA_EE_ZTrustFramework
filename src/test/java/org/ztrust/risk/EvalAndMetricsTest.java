package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.api.MetricsRegistry;
import org.ztrust.risk.api.ProfileRegistry;
import org.ztrust.risk.eval.EvalParams;
import org.ztrust.risk.eval.EvalResult;
import org.ztrust.risk.eval.EvalService;
import org.ztrust.risk.model.RiskLevel;
import org.ztrust.risk.model.RiskProfile;

class EvalAndMetricsTest {

    private static EvalParams small(long seed) {
        EvalParams p = new EvalParams();
        p.setBenign(20);
        p.setAttack(10);
        p.setDuration(30);
        p.setStep(1);
        p.setSeed(seed);
        return p;
    }

    @Test
    void evaluationIsDeterministic() {
        var service = new EvalService();
        EvalResult a = service.run(small(42));
        EvalResult b = service.run(small(42));
        assertEquals(a.getContainment(), b.getContainment(), 0.0001);
        assertEquals(a.getFpr(), b.getFpr(), 0.0001);
        assertEquals(a.getSweep().size(), b.getSweep().size());
    }

    @Test
    void evaluationSweepHasNinePoints() {
        EvalResult r = new EvalService().run(small(7));
        assertEquals(9, r.getSweep().size());
        assertEquals(10, r.getTotalAttack());
        assertEquals(20, r.getTotalBenign());
        assertTrue(r.getContainment() >= 0 && r.getContainment() <= 1);
    }

    @Test
    void metricsCounters() {
        var metrics = new MetricsRegistry();
        metrics.signal();
        metrics.decision(true);
        metrics.decision(false);
        assertEquals(1, metrics.signals());
        assertEquals(2, metrics.decisions());
        assertEquals(1, metrics.denied());
    }

    @Test
    void profileRegistryClassifyAndPut() {
        var registry = new ProfileRegistry();
        assertEquals(RiskLevel.MEDIUM, registry.classify("normal", 55));
        assertEquals(RiskLevel.HIGH, registry.classify("sensitive", 55));
        registry.put("custom", new RiskProfile(10, 20));
        assertEquals(RiskLevel.HIGH, registry.classify("custom", 25));
        assertNull(registry.classify("missing", 50));
    }
}

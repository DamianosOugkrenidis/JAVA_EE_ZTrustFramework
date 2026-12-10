package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.eval.EvalParams;
import org.ztrust.risk.eval.EvalResult;
import org.ztrust.risk.eval.EvalService;

class EvalTest {

    @Test
    void simulationProducesMetricsAndSweep() {
        EvalParams p = new EvalParams();
        p.setBenign(20);
        p.setAttack(10);
        p.setDuration(30);
        p.setStep(1);
        p.setSeed(7);

        EvalResult r = new EvalService().run(p);

        assertNotNull(r);
        assertTrue(r.getContainment() >= 0 && r.getContainment() <= 1);
        assertTrue(r.getFpr() >= 0 && r.getFpr() <= 1);
        assertEquals(9, r.getSweep().size());
        assertEquals(10, r.getTotalAttack());
        assertEquals(20, r.getTotalBenign());
    }
}

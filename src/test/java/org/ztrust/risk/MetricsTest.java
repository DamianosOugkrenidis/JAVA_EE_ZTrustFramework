package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.api.MetricsRegistry;

class MetricsTest {

    @Test
    void countersIncrement() {
        var metrics = new MetricsRegistry();
        metrics.signal();
        metrics.signal();
        metrics.decision(true);
        metrics.decision(false);

        assertEquals(2, metrics.signals());
        assertEquals(2, metrics.decisions());
        assertEquals(1, metrics.denied());
        assertEquals(2L, metrics.snapshot().get("signals_total"));
    }
}

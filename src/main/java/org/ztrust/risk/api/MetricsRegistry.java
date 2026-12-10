package org.ztrust.risk.api;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import jakarta.enterprise.context.ApplicationScoped;

/** Lightweight in-process counters (no extra dependency). */
@ApplicationScoped
public class MetricsRegistry {

    private final AtomicLong signals = new AtomicLong();
    private final AtomicLong decisions = new AtomicLong();
    private final AtomicLong denied = new AtomicLong();

    public void signal() {
        signals.incrementAndGet();
    }

    public void decision(boolean allowed) {
        decisions.incrementAndGet();
        if (!allowed) {
            denied.incrementAndGet();
        }
    }

    public long signals() { return signals.get(); }
    public long decisions() { return decisions.get(); }
    public long denied() { return denied.get(); }

    public Map<String, Long> snapshot() {
        return Map.of(
                "signals_total", signals.get(),
                "decisions_total", decisions.get(),
                "denied_total", denied.get());
    }
}

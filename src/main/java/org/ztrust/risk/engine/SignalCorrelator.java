package org.ztrust.risk.engine;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Sliding-window signal correlator. Counts signals per key inside a window; a
 * count at/above the threshold is a burst used to escalate the signal weight.
 */
public final class SignalCorrelator {

    private final long windowSeconds;
    private final int threshold;
    private final Map<String, Deque<Instant>> events = new HashMap<>();

    public SignalCorrelator(long windowSeconds, int threshold) {
        this.windowSeconds = Math.max(1, windowSeconds);
        this.threshold = Math.max(2, threshold);
    }

    public synchronized int register(String key, Instant at) {
        Deque<Instant> q = events.computeIfAbsent(key, k -> new ArrayDeque<>());
        q.addLast(at);
        Instant cutoff = at.minusSeconds(windowSeconds);
        while (!q.isEmpty() && q.peekFirst().isBefore(cutoff)) {
            q.removeFirst();
        }
        return q.size();
    }

    public synchronized boolean isBurst(String key, Instant at) {
        return register(key, at) >= threshold;
    }

    public int threshold() {
        return threshold;
    }
}

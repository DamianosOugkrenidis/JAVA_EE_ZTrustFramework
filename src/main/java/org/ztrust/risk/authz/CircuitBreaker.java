package org.ztrust.risk.authz;

/** Simple circuit breaker for the risk-engine dependency (fail-fast, fail-closed). */
public final class CircuitBreaker {

    private final int threshold;
    private final long cooldownMs;
    private int failures;
    private long openUntil;

    public CircuitBreaker(int threshold, long cooldownMs) {
        this.threshold = Math.max(1, threshold);
        this.cooldownMs = Math.max(0, cooldownMs);
    }

    public synchronized boolean allow() {
        return System.currentTimeMillis() >= openUntil;
    }

    public synchronized void success() {
        failures = 0;
        openUntil = 0;
    }

    public synchronized void failure() {
        failures++;
        if (failures >= threshold) {
            openUntil = System.currentTimeMillis() + cooldownMs;
        }
    }

    public synchronized boolean isOpen() {
        return System.currentTimeMillis() < openUntil;
    }

    public synchronized int failures() {
        return failures;
    }
}

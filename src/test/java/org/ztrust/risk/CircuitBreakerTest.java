package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.authz.CircuitBreaker;

class CircuitBreakerTest {

    @Test
    void opensAfterThreshold() {
        var cb = new CircuitBreaker(3, 30_000);
        assertTrue(cb.allow());
        cb.failure();
        cb.failure();
        assertTrue(cb.allow());
        cb.failure();
        assertTrue(cb.isOpen());
        assertFalse(cb.allow());
    }

    @Test
    void successResetsFailures() {
        var cb = new CircuitBreaker(2, 30_000);
        cb.failure();
        cb.success();
        assertEquals(0, cb.failures());
        assertFalse(cb.isOpen());
    }
}

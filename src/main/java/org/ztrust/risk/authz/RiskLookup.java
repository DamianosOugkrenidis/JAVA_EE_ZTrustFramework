package org.ztrust.risk.authz;

import java.util.concurrent.ConcurrentHashMap;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.RiskAssessment;

/**
 * Cached, circuit-broken risk lookup used by the PDP. Short TTL bounds staleness;
 * when the engine is unhealthy the breaker opens and we fail closed (HIGH).
 */
@ApplicationScoped
public class RiskLookup {

    public static final class Entry {
        private final String level;
        private final double score;
        private final long expiry;

        Entry(String level, double score, long expiry) {
            this.level = level;
            this.score = score;
            this.expiry = expiry;
        }

        public String getLevel() { return level; }
        public double getScore() { return score; }
    }

    @Inject
    RiskEngine engine;

    private long ttlMs = 1000;
    private CircuitBreaker breaker = new CircuitBreaker(5, 10_000);
    private final ConcurrentHashMap<String, Entry> cache = new ConcurrentHashMap<>();

    public RiskLookup() {
    }

    public RiskLookup(RiskEngine engine, long ttlMs, int threshold, long cooldownMs) {
        this.engine = engine;
        this.ttlMs = ttlMs;
        this.breaker = new CircuitBreaker(threshold, cooldownMs);
    }

    @PostConstruct
    void init() {
        Config cfg = ConfigProvider.getConfig();
        ttlMs = cfg.getOptionalValue("ztrust.lookup.ttl-ms", Long.class).orElse(1000L);
    }

    public Entry get(String principal, String profile) {
        String key = principal + "|" + profile;
        long now = System.currentTimeMillis();
        Entry cached = cache.get(key);
        if (cached != null && cached.expiry > now) {
            return cached;
        }
        if (!breaker.allow()) {
            return failClosed(now);
        }
        try {
            RiskAssessment a = engine.assess(principal, profile);
            Entry fresh = new Entry(a.getLevel().name(), a.getScore(), now + ttlMs);
            cache.put(key, fresh);
            breaker.success();
            return fresh;
        } catch (Exception e) {
            breaker.failure();
            return failClosed(now);
        }
    }

    public CircuitBreaker breaker() {
        return breaker;
    }

    private Entry failClosed(long now) {
        return new Entry("HIGH", 100, now + ttlMs);
    }
}

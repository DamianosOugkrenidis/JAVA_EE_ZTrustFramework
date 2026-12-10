package org.ztrust.risk.engine;

import java.util.HashMap;
import java.util.Map;

/**
 * Streaming anomaly detector (EWMA mean/variance). Flags values that deviate by
 * more than {@code zThreshold} standard deviations from the workload baseline.
 */
public final class AnomalyDetector {

    public static final class Result {
        public final double zScore;
        public final boolean anomaly;
        public final double mean;
        public final long samples;

        public Result(double zScore, boolean anomaly, double mean, long samples) {
            this.zScore = zScore;
            this.anomaly = anomaly;
            this.mean = mean;
            this.samples = samples;
        }
    }

    private static final class State {
        double mean;
        double variance;
        long samples;
    }

    private final double alpha;
    private final double zThreshold;
    private final long minSamples;
    private final Map<String, State> state = new HashMap<>();

    public AnomalyDetector(double alpha, double zThreshold, long minSamples) {
        this.alpha = Math.min(Math.max(alpha, 0.01), 1.0);
        this.zThreshold = Math.max(0.5, zThreshold);
        this.minSamples = Math.max(1, minSamples);
    }

    public synchronized Result observe(String key, double value) {
        State s = state.get(key);
        if (s == null) {
            s = new State();
            s.mean = value;
            state.put(key, s);
            return new Result(0, false, value, 1);
        }

        double priorMean = s.mean;
        double delta = value - priorMean;
        double sd = Math.max(Math.sqrt(Math.max(s.variance, 0)), 0.1);
        double z = delta / sd;
        boolean anomaly = s.samples >= minSamples && z >= zThreshold;

        s.mean += alpha * delta;
        s.variance = (1 - alpha) * (s.variance + alpha * delta * delta);
        s.samples++;

        return new Result(z, anomaly, priorMean, s.samples);
    }
}

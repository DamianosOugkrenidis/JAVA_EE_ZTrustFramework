package org.ztrust.risk.eval;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.AggregationMode;
import org.ztrust.risk.model.RiskLevel;
import org.ztrust.risk.model.RiskOptions;
import org.ztrust.risk.model.RiskSignal;

/**
 * Monte-Carlo evaluation of the risk-adaptive model (port of ZTrust.Eval):
 * benign noise vs attack bursts, containment / MTTD / FPR and a threshold sweep.
 */
@ApplicationScoped
public class EvalService {

    public EvalResult run(EvalParams p) {
        MutableClock clock = new MutableClock(Instant.EPOCH);
        RiskOptions o = new RiskOptions();
        o.halfLifeSeconds = p.getHalfLife();
        o.quarantineSeconds = p.getQuarantine();
        if ("saturating".equalsIgnoreCase(p.getAggregation())) {
            o.aggregation = AggregationMode.SATURATING;
        }

        RiskEngine engine = new RiskEngine(o, clock);
        Random rng = new Random(p.getSeed());

        int attackStart = p.getDuration() / 3;
        List<String> benign = new ArrayList<>();
        List<String> attacks = new ArrayList<>();
        for (int i = 0; i < p.getBenign(); i++) {
            benign.add("benign-" + i);
        }
        for (int i = 0; i < p.getAttack(); i++) {
            attacks.add("attack-" + i);
        }

        Map<String, Double> maxScore = new HashMap<>();
        Set<String> everHigh = new HashSet<>();
        Map<String, Integer> containedAt = new HashMap<>();
        Set<String> sawQuarantine = new HashSet<>();

        for (int t = 0; t <= p.getDuration(); t += p.getStep()) {
            Instant now = Instant.EPOCH.plusSeconds(t);
            clock.set(now);
            long millis = now.toEpochMilli();

            for (String id : benign) {
                double r = rng.nextDouble();
                if (r < 0.02) {
                    engine.addSignal(new RiskSignal(id, "runtime_anomaly", 3, 5, "benign", millis));
                } else if (r < 0.022) {
                    engine.addSignal(new RiskSignal(id, "lateral_movement", 5, 8, "benign", millis));
                }
            }
            if (t >= attackStart && t < attackStart + 2) {
                for (String id : attacks) {
                    engine.addSignal(new RiskSignal(id, "privilege_escalation", 8, 10, "falco", millis));
                }
            }

            for (String id : benign) {
                var a = engine.assess(id);
                maxScore.merge(id, a.getScore(), Math::max);
                if (a.getLevel() == RiskLevel.HIGH) {
                    everHigh.add(id);
                }
            }
            for (String id : attacks) {
                var a = engine.assess(id);
                maxScore.merge(id, a.getScore(), Math::max);
                if (a.getLevel() == RiskLevel.HIGH) {
                    everHigh.add(id);
                    containedAt.putIfAbsent(id, t - attackStart);
                }
                if (a.isQuarantined()) {
                    sawQuarantine.add(id);
                }
            }
        }

        double containment = attacks.isEmpty() ? 0 : countHigh(attacks, everHigh) / (double) attacks.size();
        double fpr = benign.isEmpty() ? 0 : countHigh(benign, everHigh) / (double) benign.size();
        double mttd = containedAt.values().stream().mapToInt(Integer::intValue).average().orElse(0);
        double quarantineShare = attacks.isEmpty() ? 0 : sawQuarantine.size() / (double) attacks.size();

        List<SweepPoint> sweep = new ArrayList<>();
        for (int thr = 50; thr <= 90; thr += 5) {
            double c = ratioAtLeast(attacks, maxScore, thr);
            double f = ratioAtLeast(benign, maxScore, thr);
            sweep.add(new SweepPoint(thr, round(c), round(f), round(1 - c)));
        }

        return new EvalResult(round(containment), round(mttd), round(fpr), round(quarantineShare),
                benign.size(), attacks.size(), sweep);
    }

    private static int countHigh(List<String> ids, Set<String> everHigh) {
        int n = 0;
        for (String id : ids) {
            if (everHigh.contains(id)) {
                n++;
            }
        }
        return n;
    }

    private static double ratioAtLeast(List<String> ids, Map<String, Double> maxScore, int threshold) {
        if (ids.isEmpty()) {
            return 0;
        }
        int n = 0;
        for (String id : ids) {
            if (maxScore.getOrDefault(id, 0.0) >= threshold) {
                n++;
            }
        }
        return n / (double) ids.size();
    }

    private static double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}

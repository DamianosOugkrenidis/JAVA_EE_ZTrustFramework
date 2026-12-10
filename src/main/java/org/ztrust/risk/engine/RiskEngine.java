package org.ztrust.risk.engine;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import org.ztrust.risk.model.*;

/**
 * Risk-scoring engine (Java EE port of the .NET ZTrustRisk.Core).
 *
 * <p>score(t) = clamp( baseRisk + Σ w·s·2^(-(t-ti)/halfLife), 0, 100 )
 *
 * <p>Supports per-type half-life, additive/saturating aggregation, quarantine with
 * cooldown, mitigation signals, anomaly (EWMA) and burst amplification, sensitivity
 * profiles, explainability and per-workload history.
 */
public final class RiskEngine {

    private static final class Signal {
        final double value;
        final Instant at;
        final String type;
        final String source;
        final double halfLife;

        Signal(double value, Instant at, String type, String source, double halfLife) {
            this.value = value;
            this.at = at;
            this.type = type;
            this.source = source;
            this.halfLife = halfLife;
        }
    }

    private static final class Workload {
        double baseRisk;
        Instant quarantinedUntil;
        boolean quarantineReleased;
        List<Signal> signals = new ArrayList<>();
    }

    private final RiskOptions options;
    private final Clock clock;
    private final Map<String, Workload> workloads = new LinkedHashMap<>();
    private final LinkedList<AuditEntry> audit = new LinkedList<>();
    private final Map<String, Deque<RiskAssessment>> history = new LinkedHashMap<>();
    private final AnomalyDetector anomaly;
    private final SignalCorrelator correlator;
    private boolean dirty;

    public RiskEngine(RiskOptions options) {
        this(options, Clock.systemUTC());
    }

    public RiskEngine(RiskOptions options, Clock clock) {
        this.options = options;
        this.clock = clock;
        this.anomaly = new AnomalyDetector(options.anomalyAlpha, options.anomalyZThreshold, 5);
        this.correlator = new SignalCorrelator(options.burstWindowSeconds, options.burstThreshold);
    }

    public synchronized int workloadCount() {
        return workloads.size();
    }

    public synchronized boolean isDirty() {
        return dirty;
    }

    private double[] resolve(RiskSignal s) {
        SignalDefaults def = options.signalCatalog.get(s.getType());
        int severity = s.getSeverity() > 0 ? s.getSeverity() : (def != null ? def.severity : 1);
        double weight = s.getWeight() > 0 ? s.getWeight() : (def != null ? def.weight : 1.0);
        double halfLife = def != null ? def.halfLifeSeconds : options.halfLifeSeconds;

        boolean mitigation = "mitigation".equalsIgnoreCase(s.getSource())
                || "mitigation".equalsIgnoreCase(s.getType());
        if (mitigation) {
            weight = -Math.abs(weight);
        }

        severity = Math.min(Math.max(severity, 1), 10);
        return new double[] { severity, weight, Math.max(halfLife, 1) };
    }

    public synchronized RiskAssessment addSignal(RiskSignal signal) {
        if (signal == null || signal.getSpiffeId() == null || signal.getSpiffeId().isBlank()) {
            throw new IllegalArgumentException("RiskSignal.spiffeId is required");
        }

        double[] r = resolve(signal);
        int severity = (int) r[0];
        double weight = r[1];
        double halfLife = r[2];

        Instant at = signal.getTimestampMillis() > 0
                ? Instant.ofEpochMilli(signal.getTimestampMillis())
                : clock.instant();

        String key = signal.getSpiffeId() + "|" + signal.getType();
        AnomalyDetector.Result an = options.anomalyEnabled
                ? anomaly.observe(key, severity)
                : new AnomalyDetector.Result(0, false, 0, 0);
        int burst = correlator.register(key, at);

        double factor = 1.0;
        if (an.anomaly) {
            factor *= options.anomalyWeightMultiplier;
        }
        if (burst >= options.burstThreshold) {
            factor *= options.burstWeightMultiplier;
        }
        double effective = weight * factor;

        Workload w = getOrCreate(signal.getSpiffeId());
        w.signals.add(new Signal(effective * severity, at, signal.getType(), signal.getSource(), halfLife));
        if (w.signals.size() > options.maxSignals) {
            w.signals.subList(0, w.signals.size() - options.maxSignals).clear();
        }

        dirty = true;
        RiskAssessment assessment = evaluate(signal.getSpiffeId(), w, clock.instant(), false, null);
        recordHistory(signal.getSpiffeId(), assessment);
        recordAudit("signal", signal.getSpiffeId(),
                signal.getType() + " sev=" + severity + " w=" + round3(effective), assessment);
        return assessment;
    }

    public synchronized RiskAssessment upsertFinding(VulnerabilityFinding finding) {
        if (finding == null || finding.getSpiffeId() == null || finding.getSpiffeId().isBlank()) {
            throw new IllegalArgumentException("VulnerabilityFinding.spiffeId is required");
        }
        Workload w = getOrCreate(finding.getSpiffeId());
        w.baseRisk = clamp(Math.max(w.baseRisk, finding.getBaseRisk()), 0, options.maxScore);
        dirty = true;
        RiskAssessment assessment = evaluate(finding.getSpiffeId(), w, clock.instant(), false, null);
        recordAudit("finding", finding.getSpiffeId(),
                finding.getId() + " (" + finding.getSeverity() + ")", assessment);
        return assessment;
    }

    public synchronized RiskAssessment assess(String spiffeId) {
        return assess(spiffeId, null);
    }

    public synchronized RiskAssessment assess(String spiffeId, String profile) {
        Workload w = workloads.get(spiffeId);
        if (w == null) {
            return emptyAssessment(spiffeId);
        }
        RiskAssessment assessment = evaluate(spiffeId, w, clock.instant(), false, profile);
        recordHistory(spiffeId, assessment);
        return assessment;
    }

    public synchronized List<RiskAssessment> assessMany(List<String> ids) {
        List<RiskAssessment> out = new ArrayList<>();
        Instant now = clock.instant();
        for (String id : ids) {
            Workload w = workloads.get(id);
            out.add(w == null ? emptyAssessment(id) : evaluate(id, w, now, false, null));
        }
        return out;
    }

    public synchronized List<RiskAssessment> assessAll() {
        List<RiskAssessment> out = new ArrayList<>();
        Instant now = clock.instant();
        for (Map.Entry<String, Workload> e : workloads.entrySet()) {
            out.add(evaluate(e.getKey(), e.getValue(), now, true, null));
        }
        return out;
    }

    public synchronized RiskSummary summarize(int top) {
        List<RiskAssessment> all = assessAll();
        int low = 0, medium = 0, high = 0;
        for (RiskAssessment a : all) {
            switch (a.getLevel()) {
                case HIGH -> high++;
                case MEDIUM -> medium++;
                default -> low++;
            }
        }
        List<RiskAssessment> sorted = new ArrayList<>(all);
        sorted.sort(Comparator.comparingDouble(RiskAssessment::getScore).reversed());
        int n = Math.min(Math.max(0, top), sorted.size());
        return new RiskSummary(all.size(), low, medium, high, new ArrayList<>(sorted.subList(0, n)));
    }

    public synchronized List<RiskAssessment> quarantined(int limit) {
        List<RiskAssessment> out = new ArrayList<>();
        Instant now = clock.instant();
        for (Map.Entry<String, Workload> e : workloads.entrySet()) {
            Workload w = e.getValue();
            if (w.quarantinedUntil != null && w.quarantinedUntil.isAfter(now)) {
                out.add(evaluate(e.getKey(), w, now, false, null));
            }
            if (out.size() >= limit) {
                break;
            }
        }
        return out;
    }

    public synchronized boolean clearQuarantine(String spiffeId) {
        Workload w = workloads.get(spiffeId);
        if (w == null) {
            return false;
        }
        boolean had = w.quarantinedUntil != null && w.quarantinedUntil.isAfter(clock.instant());
        w.quarantinedUntil = null;
        w.quarantineReleased = true;
        dirty = true;
        return had;
    }

    public synchronized void note(String kind, RiskAssessment assessment, String detail) {
        recordAudit(kind, assessment.getSpiffeId(), detail, assessment);
    }

    public synchronized List<AuditEntry> getAudit(int limit) {
        List<AuditEntry> out = new ArrayList<>();
        int i = 0;
        for (AuditEntry e : audit) {
            if (i++ >= Math.max(1, limit)) {
                break;
            }
            out.add(e);
        }
        return out;
    }

    public synchronized List<RiskAssessment> history(String spiffeId, int limit) {
        Deque<RiskAssessment> q = history.get(spiffeId);
        if (q == null) {
            return new ArrayList<>();
        }
        List<RiskAssessment> all = new ArrayList<>(q);
        int from = Math.max(0, all.size() - Math.max(1, limit));
        return new ArrayList<>(all.subList(from, all.size()));
    }

    public synchronized RiskSnapshot snapshot() {
        List<RiskSnapshot.WorkloadSnapshot> list = new ArrayList<>();
        for (Map.Entry<String, Workload> e : workloads.entrySet()) {
            Workload w = e.getValue();
            if (w.signals.isEmpty() && w.baseRisk <= 0 && w.quarantinedUntil == null) {
                continue;
            }
            List<RiskSnapshot.SignalSnapshot> signals = new ArrayList<>();
            for (Signal s : w.signals) {
                signals.add(new RiskSnapshot.SignalSnapshot(s.value, s.at.toString(), s.type, s.source, s.halfLife));
            }
            list.add(new RiskSnapshot.WorkloadSnapshot(
                    e.getKey(), w.baseRisk,
                    w.quarantinedUntil == null ? null : w.quarantinedUntil.toString(), signals));
        }
        dirty = false;
        return new RiskSnapshot(clock.instant().toString(), list);
    }

    public synchronized void restore(RiskSnapshot snapshot) {
        workloads.clear();
        if (snapshot != null && snapshot.getWorkloads() != null) {
            for (RiskSnapshot.WorkloadSnapshot ws : snapshot.getWorkloads()) {
                Workload w = new Workload();
                w.baseRisk = ws.getBaseRisk();
                w.quarantinedUntil = ws.getQuarantinedUntil() == null ? null : Instant.parse(ws.getQuarantinedUntil());
                for (RiskSnapshot.SignalSnapshot ss : ws.getSignals()) {
                    w.signals.add(new Signal(ss.getValue(), Instant.parse(ss.getAt()), ss.getType(), ss.getSource(), ss.getHalfLife()));
                }
                workloads.put(ws.getSpiffeId(), w);
            }
        }
        dirty = false;
    }

    public synchronized void reset() {
        workloads.clear();
        audit.clear();
        history.clear();
        dirty = true;
    }

    public RiskLevel classify(double score) {
        if (score >= options.mediumThreshold) {
            return RiskLevel.HIGH;
        }
        if (score >= options.lowThreshold) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }

    private RiskAssessment evaluate(String spiffeId, Workload w, Instant now, boolean prune, String profile) {
        double sum = 0, pos = 0, neg = 0;
        List<SignalContribution> active = new ArrayList<>();
        List<Signal> kept = new ArrayList<>();

        for (Signal s : w.signals) {
            double age = Duration.between(s.at, now).toMillis() / 1000.0;
            if (age < 0) {
                age = 0;
            }
            double decayed = s.value * Math.pow(0.5, age / Math.max(s.halfLife, 0.001));
            if (Math.abs(decayed) >= options.epsilon) {
                sum += decayed;
                if (decayed >= 0) {
                    pos += decayed;
                } else {
                    neg += -decayed;
                }
                active.add(new SignalContribution(s.type, s.source, round3(decayed), s.at.toString()));
                kept.add(s);
            } else if (!prune) {
                kept.add(s);
            }
        }

        if (prune) {
            w.signals = kept;
        }

        double combined = options.aggregation == AggregationMode.SATURATING
                ? options.maxScore * (1 - Math.exp(-pos / Math.max(options.saturationK, 0.001))) - neg
                : sum;

        double score = clamp(w.baseRisk + combined, 0, options.maxScore);
        RiskLevel raw = RiskProfiles.classify(score, resolveProfile(profile));

        if (raw == RiskLevel.HIGH) {
            if (!w.quarantineReleased) {
                w.quarantinedUntil = now.plusSeconds(options.quarantineSeconds);
            }
        } else if (raw == RiskLevel.LOW) {
            w.quarantineReleased = false;
        }

        boolean quarantined = w.quarantinedUntil != null && w.quarantinedUntil.isAfter(now);
        RiskLevel level = quarantined ? RiskLevel.HIGH : raw;

        return new RiskAssessment(spiffeId, round3(score), level, w.baseRisk, active.size(),
                now.toString(), active, quarantined,
                quarantined ? w.quarantinedUntil.toString() : null);
    }

    private RiskProfile resolveProfile(String name) {
        String key = (name == null || name.isBlank()) ? options.defaultProfile : name;
        RiskProfile p = options.profiles.get(key);
        return p != null ? p : new RiskProfile(options.lowThreshold, options.mediumThreshold);
    }

    private RiskAssessment emptyAssessment(String spiffeId) {
        return new RiskAssessment(spiffeId, 0, RiskLevel.LOW, 0, 0,
                clock.instant().toString(), new ArrayList<>(), false, null);
    }

    private void recordHistory(String id, RiskAssessment a) {
        Deque<RiskAssessment> q = history.computeIfAbsent(id, k -> new ArrayDeque<>());
        q.addLast(a);
        while (q.size() > Math.max(1, options.historyCapacity)) {
            q.removeFirst();
        }
    }

    private void recordAudit(String kind, String id, String detail, RiskAssessment a) {
        audit.addFirst(new AuditEntry(kind, id, detail, a.getLevel(), a.getScore(), a.getEvaluatedAt()));
        while (audit.size() > options.auditCapacity) {
            audit.removeLast();
        }
    }

    private Workload getOrCreate(String id) {
        return workloads.computeIfAbsent(id, k -> new Workload());
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static double clamp(double v, double min, double max) {
        return Math.min(Math.max(v, min), max);
    }
}

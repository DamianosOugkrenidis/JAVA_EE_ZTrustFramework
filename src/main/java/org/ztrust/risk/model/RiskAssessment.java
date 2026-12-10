package org.ztrust.risk.model;

import java.util.ArrayList;
import java.util.List;

/** Immutable snapshot of a workload's risk at a point in time. */
public class RiskAssessment {

    private String spiffeId;
    private double score;
    private RiskLevel level;
    private double baseRisk;
    private int signalCount;
    private String evaluatedAt;
    private List<SignalContribution> activeSignals = new ArrayList<>();
    private boolean quarantined;
    private String quarantinedUntil;

    public RiskAssessment() {
    }

    public RiskAssessment(String spiffeId, double score, RiskLevel level, double baseRisk,
                          int signalCount, String evaluatedAt, List<SignalContribution> activeSignals,
                          boolean quarantined, String quarantinedUntil) {
        this.spiffeId = spiffeId;
        this.score = score;
        this.level = level;
        this.baseRisk = baseRisk;
        this.signalCount = signalCount;
        this.evaluatedAt = evaluatedAt;
        this.activeSignals = activeSignals;
        this.quarantined = quarantined;
        this.quarantinedUntil = quarantinedUntil;
    }

    public String getSpiffeId() { return spiffeId; }
    public double getScore() { return score; }
    public RiskLevel getLevel() { return level; }
    public double getBaseRisk() { return baseRisk; }
    public int getSignalCount() { return signalCount; }
    public String getEvaluatedAt() { return evaluatedAt; }
    public List<SignalContribution> getActiveSignals() { return activeSignals; }
    public boolean isQuarantined() { return quarantined; }
    public String getQuarantinedUntil() { return quarantinedUntil; }
}

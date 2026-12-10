package org.ztrust.risk.model;

import java.util.ArrayList;
import java.util.List;

/** Human/audit-friendly explanation of a risk assessment. */
public class RiskExplanation {

    private String spiffeId;
    private double score;
    private RiskLevel level;
    private double baseRisk;
    private double dynamicRisk;
    private String dominantType;
    private List<SignalContribution> topContributions = new ArrayList<>();

    public RiskExplanation() {
    }

    public RiskExplanation(String spiffeId, double score, RiskLevel level, double baseRisk,
                           double dynamicRisk, String dominantType, List<SignalContribution> topContributions) {
        this.spiffeId = spiffeId;
        this.score = score;
        this.level = level;
        this.baseRisk = baseRisk;
        this.dynamicRisk = dynamicRisk;
        this.dominantType = dominantType;
        this.topContributions = topContributions;
    }

    public String getSpiffeId() { return spiffeId; }
    public double getScore() { return score; }
    public RiskLevel getLevel() { return level; }
    public double getBaseRisk() { return baseRisk; }
    public double getDynamicRisk() { return dynamicRisk; }
    public String getDominantType() { return dominantType; }
    public List<SignalContribution> getTopContributions() { return topContributions; }
}

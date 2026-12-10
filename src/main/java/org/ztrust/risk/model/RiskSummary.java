package org.ztrust.risk.model;

import java.util.ArrayList;
import java.util.List;

/** Aggregate view used by dashboards / the evaluation harness. */
public class RiskSummary {

    private int total;
    private int low;
    private int medium;
    private int high;
    private List<RiskAssessment> topRisk = new ArrayList<>();

    public RiskSummary() {
    }

    public RiskSummary(int total, int low, int medium, int high, List<RiskAssessment> topRisk) {
        this.total = total;
        this.low = low;
        this.medium = medium;
        this.high = high;
        this.topRisk = topRisk;
    }

    public int getTotal() { return total; }
    public int getLow() { return low; }
    public int getMedium() { return medium; }
    public int getHigh() { return high; }
    public List<RiskAssessment> getTopRisk() { return topRisk; }
}

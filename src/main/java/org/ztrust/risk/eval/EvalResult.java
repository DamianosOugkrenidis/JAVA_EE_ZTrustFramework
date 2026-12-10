package org.ztrust.risk.eval;

import java.util.ArrayList;
import java.util.List;

/** Result of an evaluation run. */
public class EvalResult {

    private double containment;
    private double mttdMean;
    private double fpr;
    private double quarantinedAttackShare;
    private int totalBenign;
    private int totalAttack;
    private List<SweepPoint> sweep = new ArrayList<>();

    public EvalResult() {
    }

    public EvalResult(double containment, double mttdMean, double fpr, double quarantinedAttackShare,
                      int totalBenign, int totalAttack, List<SweepPoint> sweep) {
        this.containment = containment;
        this.mttdMean = mttdMean;
        this.fpr = fpr;
        this.quarantinedAttackShare = quarantinedAttackShare;
        this.totalBenign = totalBenign;
        this.totalAttack = totalAttack;
        this.sweep = sweep;
    }

    public double getContainment() { return containment; }
    public double getMttdMean() { return mttdMean; }
    public double getFpr() { return fpr; }
    public double getQuarantinedAttackShare() { return quarantinedAttackShare; }
    public int getTotalBenign() { return totalBenign; }
    public int getTotalAttack() { return totalAttack; }
    public List<SweepPoint> getSweep() { return sweep; }
}

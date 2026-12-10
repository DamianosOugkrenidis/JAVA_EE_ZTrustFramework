package org.ztrust.risk.eval;

/** One point of the threshold sweep (containment vs false positives). */
public class SweepPoint {

    private int threshold;
    private double containment;
    private double fpr;
    private double fnr;

    public SweepPoint() {
    }

    public SweepPoint(int threshold, double containment, double fpr, double fnr) {
        this.threshold = threshold;
        this.containment = containment;
        this.fpr = fpr;
        this.fnr = fnr;
    }

    public int getThreshold() { return threshold; }
    public double getContainment() { return containment; }
    public double getFpr() { return fpr; }
    public double getFnr() { return fnr; }
}

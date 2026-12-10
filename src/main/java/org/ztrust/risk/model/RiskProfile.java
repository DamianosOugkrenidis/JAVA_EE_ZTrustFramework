package org.ztrust.risk.model;

/** Threshold profile for a resource class (sensitivity). */
public class RiskProfile {

    public double lowThreshold;
    public double mediumThreshold;

    public RiskProfile() {
    }

    public RiskProfile(double lowThreshold, double mediumThreshold) {
        this.lowThreshold = lowThreshold;
        this.mediumThreshold = mediumThreshold;
    }

    public double getLowThreshold() { return lowThreshold; }
    public void setLowThreshold(double lowThreshold) { this.lowThreshold = lowThreshold; }

    public double getMediumThreshold() { return mediumThreshold; }
    public void setMediumThreshold(double mediumThreshold) { this.mediumThreshold = mediumThreshold; }
}

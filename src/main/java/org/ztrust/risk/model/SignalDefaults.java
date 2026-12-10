package org.ztrust.risk.model;

/** Default severity/weight/half-life for a signal type. */
public class SignalDefaults {

    public int severity;
    public double weight;
    public double halfLifeSeconds;

    public SignalDefaults() {
    }

    public SignalDefaults(int severity, double weight, double halfLifeSeconds) {
        this.severity = severity;
        this.weight = weight;
        this.halfLifeSeconds = halfLifeSeconds;
    }
}

package org.ztrust.risk.model;

/** Decayed contribution of a single signal at evaluation time. */
public class SignalContribution {

    private String type;
    private String source;
    private double value;
    private String at;

    public SignalContribution() {
    }

    public SignalContribution(String type, String source, double value, String at) {
        this.type = type;
        this.source = source;
        this.value = value;
        this.at = at;
    }

    public String getType() { return type; }
    public String getSource() { return source; }
    public double getValue() { return value; }
    public String getAt() { return at; }
}

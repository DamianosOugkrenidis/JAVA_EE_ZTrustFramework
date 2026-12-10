package org.ztrust.risk.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * A runtime security signal (Falco/Tetragon event, evaluation input, ...).
 * severity/weight = 0 means "take from the signal catalog".
 * A signal whose source or type is {@code mitigation} subtracts risk.
 */
public class RiskSignal {

    @NotBlank
    private String spiffeId;
    private String type = "unknown";
    @Min(0) @Max(10)
    private int severity;
    @Min(0)
    private double weight;
    private String source = "manual";
    private String message;

    /** Epoch millis; 0 means "now". */
    private long timestampMillis;

    public RiskSignal() {
    }

    public RiskSignal(String spiffeId, String type, int severity, double weight, String source, long timestampMillis) {
        this.spiffeId = spiffeId;
        this.type = type;
        this.severity = severity;
        this.weight = weight;
        this.source = source;
        this.timestampMillis = timestampMillis;
    }

    public String getSpiffeId() { return spiffeId; }
    public void setSpiffeId(String spiffeId) { this.spiffeId = spiffeId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public int getSeverity() { return severity; }
    public void setSeverity(int severity) { this.severity = severity; }

    public double getWeight() { return weight; }
    public void setWeight(double weight) { this.weight = weight; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public long getTimestampMillis() { return timestampMillis; }
    public void setTimestampMillis(long timestampMillis) { this.timestampMillis = timestampMillis; }
}

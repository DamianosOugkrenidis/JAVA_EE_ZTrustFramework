package org.ztrust.risk.model;

import java.util.ArrayList;
import java.util.List;

/** Serializable state of the engine (persistence). */
public class RiskSnapshot {

    private String at;
    private List<WorkloadSnapshot> workloads = new ArrayList<>();

    public RiskSnapshot() {
    }

    public RiskSnapshot(String at, List<WorkloadSnapshot> workloads) {
        this.at = at;
        this.workloads = workloads;
    }

    public String getAt() { return at; }
    public List<WorkloadSnapshot> getWorkloads() { return workloads; }

    public static class WorkloadSnapshot {
        private String spiffeId;
        private double baseRisk;
        private String quarantinedUntil;
        private List<SignalSnapshot> signals = new ArrayList<>();

        public WorkloadSnapshot() {
        }

        public WorkloadSnapshot(String spiffeId, double baseRisk, String quarantinedUntil, List<SignalSnapshot> signals) {
            this.spiffeId = spiffeId;
            this.baseRisk = baseRisk;
            this.quarantinedUntil = quarantinedUntil;
            this.signals = signals;
        }

        public String getSpiffeId() { return spiffeId; }
        public double getBaseRisk() { return baseRisk; }
        public String getQuarantinedUntil() { return quarantinedUntil; }
        public List<SignalSnapshot> getSignals() { return signals; }
    }

    public static class SignalSnapshot {
        private double value;
        private String at;
        private String type;
        private String source;
        private double halfLife;

        public SignalSnapshot() {
        }

        public SignalSnapshot(double value, String at, String type, String source, double halfLife) {
            this.value = value;
            this.at = at;
            this.type = type;
            this.source = source;
            this.halfLife = halfLife;
        }

        public double getValue() { return value; }
        public String getAt() { return at; }
        public String getType() { return type; }
        public String getSource() { return source; }
        public double getHalfLife() { return halfLife; }
    }
}

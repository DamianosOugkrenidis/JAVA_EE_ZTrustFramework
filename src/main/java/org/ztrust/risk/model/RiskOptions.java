package org.ztrust.risk.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Tunable parameters of the risk model. */
public class RiskOptions {

    public double halfLifeSeconds = 120;
    public double lowThreshold = 40;
    public double mediumThreshold = 70;
    public double maxScore = 100;
    public double epsilon = 0.25;
    public int maxSignals = 256;
    public int auditCapacity = 500;

    public AggregationMode aggregation = AggregationMode.SUM;
    public double saturationK = 40;

    public int quarantineSeconds = 0;

    public int historyCapacity = 200;

    public boolean anomalyEnabled = false;
    public double anomalyAlpha = 0.3;
    public double anomalyZThreshold = 3.0;
    public double anomalyWeightMultiplier = 2.0;

    public int burstWindowSeconds = 10;
    public int burstThreshold = 5;
    public double burstWeightMultiplier = 1.5;

    public String defaultProfile = "normal";

    public Map<String, SignalDefaults> signalCatalog = defaultCatalog();
    public Map<String, RiskProfile> profiles = defaultProfiles();

    private static Map<String, SignalDefaults> defaultCatalog() {
        Map<String, SignalDefaults> m = new LinkedHashMap<>();
        m.put("privilege_escalation", new SignalDefaults(8, 10, 120));
        m.put("credential_theft", new SignalDefaults(9, 10, 180));
        m.put("lateral_movement", new SignalDefaults(5, 8, 120));
        m.put("recon_scan", new SignalDefaults(4, 6, 60));
        m.put("runtime_anomaly", new SignalDefaults(3, 5, 120));
        m.put("mitigation", new SignalDefaults(1, 15, 60));
        return m;
    }

    private static Map<String, RiskProfile> defaultProfiles() {
        Map<String, RiskProfile> m = new LinkedHashMap<>();
        m.put("normal", new RiskProfile(40, 70));
        m.put("write", new RiskProfile(30, 60));
        m.put("sensitive", new RiskProfile(20, 50));
        return m;
    }
}

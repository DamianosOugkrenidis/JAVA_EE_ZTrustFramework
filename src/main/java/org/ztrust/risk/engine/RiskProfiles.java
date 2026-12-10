package org.ztrust.risk.engine;

import org.ztrust.risk.model.RiskLevel;
import org.ztrust.risk.model.RiskProfile;

/** Classification helper for sensitivity profiles. */
public final class RiskProfiles {

    private RiskProfiles() {
    }

    public static RiskLevel classify(double score, RiskProfile profile) {
        if (score >= profile.mediumThreshold) {
            return RiskLevel.HIGH;
        }
        if (score >= profile.lowThreshold) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }
}

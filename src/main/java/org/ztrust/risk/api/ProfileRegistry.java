package org.ztrust.risk.api;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.enterprise.context.ApplicationScoped;

import org.ztrust.risk.engine.RiskProfiles;
import org.ztrust.risk.model.RiskLevel;
import org.ztrust.risk.model.RiskProfile;

/** Registry of sensitivity profiles (thresholds) usable by policy tooling. */
@ApplicationScoped
public class ProfileRegistry {

    private final Map<String, RiskProfile> profiles = new ConcurrentHashMap<>();

    public ProfileRegistry() {
        profiles.put("normal", new RiskProfile(40, 70));
        profiles.put("write", new RiskProfile(30, 60));
        profiles.put("sensitive", new RiskProfile(20, 50));
    }

    public Map<String, RiskProfile> all() {
        return new TreeMap<>(profiles);
    }

    public RiskProfile get(String name) {
        return profiles.get(name);
    }

    public void put(String name, RiskProfile profile) {
        if (name != null && !name.isBlank() && profile != null) {
            profiles.put(name, profile);
        }
    }

    public RiskLevel classify(String name, double score) {
        RiskProfile p = profiles.get(name);
        return p == null ? null : RiskProfiles.classify(score, p);
    }
}

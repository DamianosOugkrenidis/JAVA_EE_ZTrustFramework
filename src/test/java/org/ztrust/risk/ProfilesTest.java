package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.api.ProfileRegistry;
import org.ztrust.risk.model.RiskLevel;
import org.ztrust.risk.model.RiskProfile;

class ProfilesTest {

    @Test
    void classifiesByProfile() {
        var registry = new ProfileRegistry();
        assertEquals(RiskLevel.MEDIUM, registry.classify("normal", 55));
        assertEquals(RiskLevel.HIGH, registry.classify("sensitive", 55));
        assertEquals(RiskLevel.LOW, registry.classify("normal", 10));
    }

    @Test
    void customProfile() {
        var registry = new ProfileRegistry();
        registry.put("custom", new RiskProfile(10, 20));
        assertEquals(RiskLevel.HIGH, registry.classify("custom", 25));
        assertEquals(RiskLevel.MEDIUM, registry.classify("custom", 15));
    }

    @Test
    void unknownProfileReturnsNull() {
        assertNull(new ProfileRegistry().classify("nope", 50));
    }
}

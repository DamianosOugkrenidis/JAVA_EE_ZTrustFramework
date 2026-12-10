package org.ztrust.risk.api;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.AggregationMode;
import org.ztrust.risk.model.RiskOptions;

/** Produces the shared (application-scoped) risk engine, configured via MicroProfile Config. */
@ApplicationScoped
public class RiskEngineProducer {

    @Produces
    @Singleton
    public RiskEngine riskEngine() {
        Config cfg = ConfigProvider.getConfig();
        RiskOptions o = new RiskOptions();
        o.halfLifeSeconds = cfg.getOptionalValue("ztrust.half-life.seconds", Double.class).orElse(120.0);
        o.quarantineSeconds = cfg.getOptionalValue("ztrust.quarantine.seconds", Integer.class).orElse(0);
        o.anomalyEnabled = cfg.getOptionalValue("ztrust.anomaly.enabled", Boolean.class).orElse(false);
        cfg.getOptionalValue("ztrust.aggregation", String.class).ifPresent(s ->
                o.aggregation = "saturating".equalsIgnoreCase(s)
                        ? AggregationMode.SATURATING : AggregationMode.SUM);
        return new RiskEngine(o);
    }
}

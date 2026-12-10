package org.ztrust.risk.api;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Liveness;
import org.eclipse.microprofile.health.Readiness;

import org.ztrust.risk.engine.RiskEngine;

/** MicroProfile Health: /health/live and /health/ready. */
@ApplicationScoped
@Liveness
@Readiness
public class RiskHealthCheck implements HealthCheck {

    @Inject
    RiskEngine engine;

    @Override
    public HealthCheckResponse call() {
        return HealthCheckResponse.named("ztrust-risk")
                .up()
                .withData("workloads", engine.workloadCount())
                .build();
    }
}

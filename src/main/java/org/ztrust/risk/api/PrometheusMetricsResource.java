package org.ztrust.risk.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.RiskAssessment;

/** Prometheus text-format metrics (parity with the .NET /metrics). */
@Path("/metrics")
@Produces(MediaType.TEXT_PLAIN)
public class PrometheusMetricsResource {

    @Inject
    RiskEngine engine;

    @Inject
    MetricsRegistry metrics;

    @GET
    public Response metrics() {
        StringBuilder sb = new StringBuilder();
        sb.append("# HELP ztrust_risk_workloads Tracked workload identities\n");
        sb.append("# TYPE ztrust_risk_workloads gauge\n");
        sb.append("ztrust_risk_workloads ").append(engine.workloadCount()).append('\n');

        sb.append("# HELP ztrust_signals_total Runtime signals ingested\n");
        sb.append("# TYPE ztrust_signals_total counter\n");
        sb.append("ztrust_signals_total ").append(metrics.signals()).append('\n');

        sb.append("# HELP ztrust_decisions_total Authorization decisions\n");
        sb.append("# TYPE ztrust_decisions_total counter\n");
        sb.append("ztrust_decisions_total ").append(metrics.decisions()).append('\n');

        sb.append("# HELP ztrust_denied_total Denied decisions\n");
        sb.append("# TYPE ztrust_denied_total counter\n");
        sb.append("ztrust_denied_total ").append(metrics.denied()).append('\n');

        sb.append("# HELP ztrust_risk_score Current risk score per workload\n");
        sb.append("# TYPE ztrust_risk_score gauge\n");
        for (RiskAssessment a : engine.assessAll()) {
            sb.append("ztrust_risk_score{spiffe_id=\"").append(a.getSpiffeId())
              .append("\",level=\"").append(a.getLevel()).append("\"} ")
              .append(a.getScore()).append('\n');
        }
        return Response.ok(sb.toString()).build();
    }
}

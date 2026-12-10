package org.ztrust.risk.api;

import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;

/** Aggregated report for dashboards / operators. */
@Path("/v1/report")
@Produces(MediaType.APPLICATION_JSON)
public class ReportResource {

    @Inject
    RiskEngine engine;

    @GET
    public Response report() {
        return Response.ok(Map.of(
                "summary", engine.summarize(10),
                "quarantine", engine.quarantined(20),
                "recent", engine.getAudit(10))).build();
    }
}

package org.ztrust.risk.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Minimal metrics endpoint (counters). */
@Path("/v1/metrics")
@Produces(MediaType.APPLICATION_JSON)
public class MetricsResource {

    @Inject
    MetricsRegistry metrics;

    @GET
    public Response metrics() {
        return Response.ok(metrics.snapshot()).build();
    }
}

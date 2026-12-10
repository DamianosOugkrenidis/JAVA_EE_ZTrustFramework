package org.ztrust.risk.api;

import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;

/** Liveness / readiness. */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class HealthResource {

    @Inject
    RiskEngine engine;

    @GET
    @Path("healthz")
    public Response health() {
        return Response.ok(Map.of("status", "ok")).build();
    }

    @GET
    @Path("ready")
    public Response ready() {
        return Response.ok(Map.of("status", "ready", "workloads", engine.workloadCount())).build();
    }

    @GET
    @Path("healthz/detail")
    public Response detail() {
        return Response.ok(Map.of(
                "status", "Healthy",
                "checks", java.util.List.of(
                        Map.of("name", "self", "status", "Healthy"),
                        Map.of("name", "risk-engine", "status", "Healthy", "workloads", engine.workloadCount())))).build();
    }
}

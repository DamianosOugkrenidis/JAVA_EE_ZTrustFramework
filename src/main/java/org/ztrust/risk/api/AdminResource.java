package org.ztrust.risk.api;

import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;

/** Experiment control / evidence endpoints: /v1/admin. */
@Path("/v1/admin")
@Produces(MediaType.APPLICATION_JSON)
public class AdminResource {

    @Inject
    RiskEngine engine;

    @POST
    @Path("/reset")
    public Response reset() {
        engine.reset();
        return Response.ok(Map.of("status", "reset")).build();
    }

    @GET
    @Path("/snapshot")
    public Response snapshot() {
        return Response.ok(engine.snapshot()).build();
    }
}

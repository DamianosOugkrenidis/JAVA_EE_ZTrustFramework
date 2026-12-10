package org.ztrust.risk.api;

import java.util.List;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.engine.RiskExplainer;
import org.ztrust.risk.model.RiskAssessment;

/** Decision-support API consumed by OPA / Envoy / operators. */
@Path("/v1")
@Produces(MediaType.APPLICATION_JSON)
public class RiskResource {

    @Inject
    RiskEngine engine;

    @GET
    @Path("/risk")
    public Response risk(@QueryParam("spiffe_id") String spiffeId, @QueryParam("profile") String profile) {
        if (spiffeId == null || spiffeId.isBlank()) {
            return Response.ok(engine.assessAll()).build();
        }
        RiskAssessment a = engine.assess(spiffeId, profile);
        engine.note("assess", a, "query");
        return Response.ok(a).build();
    }

    @GET
    @Path("/risk/evaluate/{spiffeId: .+}")
    public Response evaluate(@PathParam("spiffeId") String spiffeId) {
        RiskAssessment a = engine.assess(spiffeId);
        engine.note("assess", a, "query");
        return Response.ok(a).build();
    }

    @GET
    @Path("/risk/explain")
    public Response explain(@QueryParam("spiffe_id") String spiffeId, @QueryParam("profile") String profile) {
        return Response.ok(RiskExplainer.explain(engine.assess(spiffeId, profile), 3)).build();
    }

    @GET
    @Path("/risk/history")
    public Response history(@QueryParam("spiffe_id") String spiffeId, @QueryParam("limit") Integer limit) {
        return Response.ok(engine.history(spiffeId, limit == null ? 100 : limit)).build();
    }

    @POST
    @Path("/risk/batch")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response batch(List<String> ids) {
        return Response.ok(engine.assessMany(ids)).build();
    }

    @GET
    @Path("/risk/summary")
    public Response summary(@QueryParam("top") Integer top) {
        return Response.ok(engine.summarize(top == null ? 10 : top)).build();
    }
}

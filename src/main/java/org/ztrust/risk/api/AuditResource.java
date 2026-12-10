package org.ztrust.risk.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;

/** Audit trail and recent decision queries. */
@Path("/v1")
@Produces(MediaType.APPLICATION_JSON)
public class AuditResource {

    @Inject
    RiskEngine engine;

    @GET
    @Path("/audit")
    public Response audit(@QueryParam("limit") Integer limit) {
        return Response.ok(engine.getAudit(limit == null ? 50 : limit)).build();
    }

    @GET
    @Path("/decisions")
    public Response decisions(@QueryParam("limit") Integer limit) {
        int n = limit == null ? 50 : limit;
        var items = engine.getAudit(n).stream().filter(e -> "assess".equals(e.getKind())).toList();
        return Response.ok(items).build();
    }
}

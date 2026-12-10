package org.ztrust.risk.api;

import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;

/** Quarantine inspection and manual release: /v1/quarantine. */
@Path("/v1/quarantine")
@Produces(MediaType.APPLICATION_JSON)
public class QuarantineResource {

    @Inject
    RiskEngine engine;

    @GET
    public Response list(@QueryParam("limit") Integer limit) {
        return Response.ok(engine.quarantined(limit == null ? 100 : limit)).build();
    }

    @DELETE
    public Response clear(@QueryParam("spiffe_id") String spiffeId) {
        if (spiffeId == null || spiffeId.isBlank() || !engine.clearQuarantine(spiffeId)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("spiffeId", spiffeId == null ? "" : spiffeId, "cleared", false)).build();
        }
        return Response.ok(Map.of("spiffeId", spiffeId, "cleared", true)).build();
    }
}

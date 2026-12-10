package org.ztrust.risk.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.persistence.DecisionRepository;

/** Persisted authorization decision log (JPA). */
@Path("/v1/decision-log")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class DecisionLogResource {

    @Inject
    DecisionRepository repository;

    @POST
    public Response record(DecisionDto decision) {
        repository.record(decision.getPrincipal(), decision.isAllowed(), decision.getLevel(),
                decision.getReason(), decision.getAt());
        return Response.ok(decision).build();
    }

    @GET
    public Response recent(@QueryParam("limit") Integer limit) {
        return Response.ok(repository.recent(limit == null ? 50 : limit)).build();
    }
}

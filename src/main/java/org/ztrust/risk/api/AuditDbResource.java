package org.ztrust.risk.api;

import jakarta.ejb.EJB;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Query the JPA-persisted audit trail (demonstrates the EJB/JPA layer). */
@Path("/v1/admin/db-audit")
@Produces(MediaType.APPLICATION_JSON)
public class AuditDbResource {

    @EJB
    AuditService audit;

    @GET
    public Response recent(@QueryParam("limit") Integer limit) {
        return Response.ok(audit.recent(limit == null ? 50 : limit)).build();
    }
}

package org.ztrust.risk.api;

import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.policy.PolicyService;

/** CRUD for the static allow-list + OPA data export. */
@Path("/v1/policy")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PolicyResource {

    @Inject
    PolicyService policy;

    @GET
    public Response all() {
        return Response.ok(policy.all()).build();
    }

    @GET
    @Path("/opa-data")
    public Response opaData() {
        return Response.ok(Map.of("ztrust", Map.of("allowlist", policy.all()))).build();
    }

    @GET
    @Path("/{principal: .+}")
    public Response get(@PathParam("principal") String principal) {
        var rule = policy.get(principal);
        return rule == null ? Response.status(Response.Status.NOT_FOUND).build() : Response.ok(rule).build();
    }

    @PUT
    @Path("/{principal: .+}")
    public Response put(@PathParam("principal") String principal, org.ztrust.risk.policy.Rule rule) {
        policy.upsert(principal, rule);
        return Response.ok(policy.get(principal)).build();
    }

    @DELETE
    @Path("/{principal: .+}")
    public Response delete(@PathParam("principal") String principal) {
        return policy.delete(principal)
                ? Response.noContent().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }
}
